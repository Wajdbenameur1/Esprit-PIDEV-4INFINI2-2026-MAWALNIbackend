"""
FastAPI ML Microservice — Mawalni
Exposes two endpoints:
  POST /recommend-plan     → BO3 XGBoost repayment plan recommendation
  POST /insurance-pricing  → BO4 Gradient Boosting premium rate prediction
"""

import os
import json
import logging
import joblib
import numpy as np
from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from typing import Optional

logger = logging.getLogger("mawalni-ml")

# ── Paths ─────────────────────────────────────────────────────────────────────
ML_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), "models")

# ── Load models at startup (safe) ─────────────────────────────────────────────
bo3_model   = None
bo3_encoder = None
bo3_meta    = {}
bo4_reg     = None
bo4_cls     = None
bo4_meta    = {}

_models_loaded = False
_load_error    = None

def _load_models():
    global bo3_model, bo3_encoder, bo3_meta
    global bo4_reg, bo4_cls, bo4_meta
    global _models_loaded, _load_error

    try:
        bo3_model   = joblib.load(os.path.join(ML_DIR, "bo3_model.joblib"))
        bo3_encoder = joblib.load(os.path.join(ML_DIR, "bo3_label_encoder.joblib"))
        with open(os.path.join(ML_DIR, "bo3_metadata.json")) as f:
            bo3_meta = json.load(f)

        bo4_reg = joblib.load(os.path.join(ML_DIR, "bo4_regression_model.joblib"))
        bo4_cls = joblib.load(os.path.join(ML_DIR, "bo4_classification_model.joblib"))
        with open(os.path.join(ML_DIR, "bo4_metadata.json")) as f:
            bo4_meta = json.load(f)

        _models_loaded = True
        logger.info("[MawalniML] All models loaded successfully from %s", ML_DIR)

    except FileNotFoundError as e:
        _load_error = f"Model file not found: {e.filename}"
        logger.error("[MawalniML] %s", _load_error)
    except Exception as e:
        _load_error = str(e)
        logger.error("[MawalniML] Failed to load models: %s", _load_error)


# ── Plan labels & advantages ──────────────────────────────────────────────────
PLAN_LABELS = {
    "CONSTANT_ANNUITY":   "Constant Annuities",
    "CONSTANT_PRINCIPAL": "Constant Principal",
    "DEFERRED":           "Deferred Repayment",
    "IN_FINE":            "In Fine (Bullet)",
    "EARLY_REPAYMENT":    "Early Repayment",
}
CLASS_TO_METHOD = [
    "CONSTANT_ANNUITY",
    "CONSTANT_PRINCIPAL",
    "DEFERRED",
    "IN_FINE",
    "EARLY_REPAYMENT",
]
PLAN_ADVANTAGES = {
    "CONSTANT_ANNUITY":   ["Fixed monthly payment", "Easy to budget", "Most common choice"],
    "CONSTANT_PRINCIPAL": ["Lower total interest", "Payments decrease over time", "Good if income may grow"],
    "DEFERRED":           ["3-month grace period", "Time to stabilize finances", "Slightly higher total cost"],
    "IN_FINE":            ["Very low monthly payments", "Ideal if you expect a lump sum", "Higher total interest"],
    "EARLY_REPAYMENT":    ["Flexibility to repay early", "No early repayment penalty", "Save on interest"],
}
RANK_LABELS = ["Recommended", "Good choice", "Alternative", "Possible", "Less suitable"]

# ── Risk quartile → premium rate mapping ─────────────────────────────────────
QUARTILE_RATE = {"Q1": 0.15, "Q2": 0.30, "Q3": 0.50, "Q4": 0.75, "Q5": 1.20}
QUARTILE_RISK = {"Q1": "LOW", "Q2": "LOW", "Q3": "MEDIUM", "Q4": "HIGH", "Q5": "HIGH"}
QUARTILE_EXPLANATION = {
    "Q1": "Very low-risk profile — best premium rate",
    "Q2": "Low-risk profile — favorable premium rate",
    "Q3": "Moderate risk profile — standard premium rate",
    "Q4": "Higher-risk profile — elevated premium rate",
    "Q5": "High-risk profile — maximum premium rate",
}

# ── App & lifespan ────────────────────────────────────────────────────────────
from contextlib import asynccontextmanager

@asynccontextmanager
async def lifespan(app: FastAPI):
    _load_models()
    yield

app = FastAPI(title="Mawalni ML Service", version="1.0.0", lifespan=lifespan)


# ── BO3: Plan Recommendation ──────────────────────────────────────────────────

class PlanRequest(BaseModel):
    salary: float = 0.0
    avg_cash_flow: float = 0.0
    min_cash_flow: float = 0.0
    max_cash_flow: float = 0.0
    cash_flow_stability: float = 1.5
    avg_debt_ratio: float = 0.35
    loan_amount: float
    loan_to_salary_ratio: Optional[float] = None
    loan_to_annual_salary: Optional[float] = None
    dscr_approx: Optional[float] = None
    family_burden: float = 0.0
    guarantor_ratio: float = 0.5
    duration_months: int = 24
    is_owner: bool = False
    is_married: bool = False


@app.post("/recommend-plan")
def recommend_plan(req: PlanRequest):
    if not _models_loaded:
        raise HTTPException(
            status_code=503,
            detail=f"BO3 model unavailable: {_load_error or 'not loaded'}"
        )

    # Derived features
    loan_to_salary = req.loan_to_salary_ratio if req.loan_to_salary_ratio is not None \
        else (req.loan_amount / req.salary if req.salary > 0 else 99.0)
    loan_to_annual = req.loan_to_annual_salary if req.loan_to_annual_salary is not None \
        else (req.loan_amount / (req.salary * 12 + 1) if req.salary > 0 else 99.0)
    monthly_payment = req.loan_amount / max(1, req.duration_months)
    income = req.salary + max(0, req.avg_cash_flow)
    dscr = req.dscr_approx if req.dscr_approx is not None \
        else (round(income / monthly_payment, 2) if monthly_payment > 0 else 10.0)

    features = np.array([[
        req.salary, req.avg_cash_flow, req.min_cash_flow, req.max_cash_flow,
        req.cash_flow_stability, req.avg_debt_ratio, req.loan_amount,
        loan_to_salary, loan_to_annual, dscr,
        req.family_burden, req.guarantor_ratio, float(req.duration_months),
        1.0 if req.is_owner else 0.0,
        1.0 if req.is_married else 0.0,
    ]])

    try:
        proba = bo3_model.predict_proba(features)[0]
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Prediction error: {e}")

    # Build sorted plan list
    indexed = sorted(enumerate(proba), key=lambda x: x[1], reverse=True)
    plans = []
    for rank, (cls_idx, prob) in enumerate(indexed):
        method = CLASS_TO_METHOD[cls_idx]
        pct = round(max(1.0, prob * 100), 1)
        plans.append({
            "method":             method,
            "label":              PLAN_LABELS.get(method, method),
            "score":              pct,
            "successProbability": pct,
            "rank":               rank + 1,
            "rankLabel":          RANK_LABELS[rank] if rank < len(RANK_LABELS) else "",
            "advantages":         PLAN_ADVANTAGES.get(method, []),
        })

    best_method = plans[0]["method"] if plans else "CONSTANT_ANNUITY"

    # Profile summary
    if req.avg_cash_flow < 0 or dscr < 1.5:
        summary = "Profile under financial pressure — deferred repayment recommended"
    elif dscr > 4 or req.is_owner:
        summary = "Strong profile — constant principal or early repayment advisable"
    elif req.max_cash_flow - req.min_cash_flow > 5000:
        summary = "Irregular income — In Fine plan may be suitable"
    else:
        summary = "Balanced profile — constant annuities recommended"

    return {"plans": plans, "bestMethod": best_method, "profileSummary": summary}


# ── BO4: Insurance Pricing ────────────────────────────────────────────────────

class InsuranceRequest(BaseModel):
    coverage_amount: float
    insurance_duration: int = 12
    salary: float = 0.0
    family_burden: float = 0.0
    is_owner: bool = False
    is_married: bool = False
    risk_map: float = 0.5
    risk_score: float = 50.0
    credit_score: float = 600.0
    debt_ratio: float = 0.35
    location_risk: float = 0.5
    sector_risk: float = 0.5
    avg_cash_flow: float = 0.0
    min_cash_flow: float = 0.0
    avg_debt_ratio: float = 0.35
    cash_flow_stability: float = 1.5
    avg_revenue: float = 0.0
    avg_expenses: float = 0.0
    avg_loan_amount: float = 0.0
    avg_interest: float = 10.0
    avg_duration: float = 24.0
    total_borrowed: float = 0.0
    loan_amount: float = 0.0
    loan_interest_rate: float = 10.0
    loan_duration: int = 24
    loan_to_salary: Optional[float] = None
    loan_to_coverage: Optional[float] = None
    dscr: Optional[float] = None


@app.post("/insurance-pricing")
def insurance_pricing(req: InsuranceRequest):
    if not _models_loaded:
        raise HTTPException(
            status_code=503,
            detail=f"BO4 model unavailable: {_load_error or 'not loaded'}"
        )

    loan_to_salary  = req.loan_to_salary if req.loan_to_salary is not None \
        else (req.loan_amount / req.salary if req.salary > 0 else 99.0)
    loan_to_coverage = req.loan_to_coverage if req.loan_to_coverage is not None \
        else (req.loan_amount / req.coverage_amount if req.coverage_amount > 0 else 1.0)
    monthly = req.loan_amount / max(1, req.loan_duration)
    income  = req.salary + max(0, req.avg_cash_flow)
    dscr    = req.dscr if req.dscr is not None \
        else (round(income / monthly, 2) if monthly > 0 else 10.0)

    features = np.array([[
        req.coverage_amount, float(req.insurance_duration), req.salary,
        req.family_burden,
        1.0 if req.is_owner else 0.0,
        1.0 if req.is_married else 0.0,
        req.risk_map, req.risk_score, req.credit_score, req.debt_ratio,
        req.location_risk, req.sector_risk,
        req.avg_cash_flow, req.min_cash_flow, req.avg_debt_ratio,
        req.cash_flow_stability, req.avg_revenue, req.avg_expenses,
        req.avg_loan_amount, req.avg_interest, req.avg_duration,
        req.total_borrowed, req.loan_amount, req.loan_interest_rate,
        float(req.loan_duration), loan_to_salary, loan_to_coverage, dscr,
    ]])

    try:
        pred_rate = float(bo4_reg.predict(features)[0])
        pred_rate = round(max(0.10, min(2.0, pred_rate)), 2)
        quartile  = str(bo4_cls.predict(features)[0])
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Prediction error: {e}")

    if quartile not in QUARTILE_RATE:
        quartile = "Q3"

    monthly_premium = round(req.coverage_amount * pred_rate / 100.0, 2)
    annual_premium  = round(monthly_premium * 12, 2)

    return {
        "premiumRate":     pred_rate,
        "monthlyPremium":  monthly_premium,
        "annualPremium":   annual_premium,
        "riskLevel":       QUARTILE_RISK.get(quartile, "MEDIUM"),
        "riskQuartile":    quartile,
        "riskExplanation": QUARTILE_EXPLANATION.get(quartile, "Standard risk profile"),
        "source":          "bo4-gradient-boosting",
    }


# ── Health ────────────────────────────────────────────────────────────────────

@app.get("/health")
def health():
    return {
        "status":        "ok" if _models_loaded else "degraded",
        "models_loaded": _models_loaded,
        "error":         _load_error,
        "models":        ["bo3_xgboost", "bo4_gradient_boosting"],
    }