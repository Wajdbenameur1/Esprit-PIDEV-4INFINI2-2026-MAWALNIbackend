"""
FastAPI ML Microservice — Mawalni
Exposes endpoints:
  POST /recommend-plan     → BO3 XGBoost repayment plan recommendation
  POST /insurance-pricing  → BO4 Gradient Boosting premium rate prediction
"""

import os
import json
import joblib
import numpy as np
from fastapi import FastAPI, HTTPException
from fastapi.responses import JSONResponse
from pydantic import BaseModel
from typing import Optional

def to_python(obj):
    """Recursively convert numpy types to native Python types."""
    if isinstance(obj, dict):
        return {k: to_python(v) for k, v in obj.items()}
    if isinstance(obj, list):
        return [to_python(v) for v in obj]
    if isinstance(obj, (np.integer,)):
        return int(obj)
    if isinstance(obj, (np.floating,)):
        return float(obj)
    if isinstance(obj, np.ndarray):
        return obj.tolist()
    return obj

# ── Paths ─────────────────────────────────────────────────────────────────────
ML_DIR = os.path.join(os.path.dirname(__file__), "models")

# ── Load models at startup (graceful fallback if missing) ─────────────────────
try:
    bo3_model   = joblib.load(os.path.join(ML_DIR, "bo3_model.joblib"))
    bo3_encoder = joblib.load(os.path.join(ML_DIR, "bo3_label_encoder.joblib"))
    with open(os.path.join(ML_DIR, "bo3_metadata.json")) as f:
        bo3_meta = json.load(f)
    bo4_reg = joblib.load(os.path.join(ML_DIR, "bo4_regression_model.joblib"))
    bo4_cls = joblib.load(os.path.join(ML_DIR, "bo4_classification_model.joblib"))
    with open(os.path.join(ML_DIR, "bo4_metadata.json")) as f:
        bo4_meta = json.load(f)
    MODELS_LOADED = True
    print("[ML] Models loaded successfully from", ML_DIR)
except Exception as e:
    print(f"[ML] WARNING: Could not load models ({e}) — /recommend-plan and /insurance-pricing will return 503")
    bo3_model = bo3_encoder = bo3_meta = bo4_reg = bo4_cls = bo4_meta = None
    MODELS_LOADED = False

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

app = FastAPI(title="Mawalni ML Service", version="1.0.0")


# ── BO3: Plan Recommendation ──────────────────────────────────────────────────

class PlanRequest(BaseModel):
    salary: float = 0.0
    avg_cash_flow: float = 0.0
    min_cash_flow: float = 0.0
    max_cash_flow: float = 0.0
    cash_flow_stability: float = 1.5
    avg_debt_ratio: float = 0.35
    loan_amount: float = 0.0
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
    if not MODELS_LOADED:
        raise HTTPException(status_code=503, detail="Models not loaded")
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

    # Get class probabilities
    proba = bo3_model.predict_proba(features)[0]  # shape: (5,)

    # Build sorted plan list
    indexed = sorted(enumerate(proba), key=lambda x: x[1], reverse=True)
    plans = []
    for rank, (cls_idx, prob) in enumerate(indexed):
        method = CLASS_TO_METHOD[cls_idx]
        pct = float(round(max(1.0, float(prob) * 100), 1))  # convert numpy.float32 → Python float
        plans.append({
            "method":             method,
            "label":              PLAN_LABELS.get(method, method),
            "score":              pct,
            "successProbability": pct,
            "rank":               int(rank + 1),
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

    return JSONResponse(content=to_python({
        "plans": plans, "bestMethod": best_method, "profileSummary": summary
    }))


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
    if not MODELS_LOADED:
        raise HTTPException(status_code=503, detail="Models not loaded")
    loan_to_salary  = req.loan_to_salary  if req.loan_to_salary  is not None \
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

    # Regression: predicted premium rate (%)
    pred_rate = float(bo4_reg.predict(features)[0])
    pred_rate = float(round(max(0.10, min(2.0, pred_rate)), 2))

    # Classification: risk quartile
    quartile = str(bo4_cls.predict(features)[0])
    if quartile not in QUARTILE_RATE:
        quartile = "Q3"

    monthly_premium = float(round(req.coverage_amount * pred_rate / 100.0, 2))
    annual_premium  = float(round(monthly_premium * 12, 2))

    return JSONResponse(content=to_python({
        "premiumRate":       pred_rate,
        "monthlyPremium":    monthly_premium,
        "annualPremium":     annual_premium,
        "riskLevel":         QUARTILE_RISK.get(quartile, "MEDIUM"),
        "riskQuartile":      quartile,
        "riskExplanation":   QUARTILE_EXPLANATION.get(quartile, "Standard risk profile"),
        "source":            "bo4-gradient-boosting",
    }))


@app.get("/health")
def health():
    return {"status": "ok", "models": ["bo3_xgboost", "bo4_gradient_boosting"]}


# ── Comment Suggestion ────────────────────────────────────────────────────────

class SuggestionRequest(BaseModel):
    text: str
    top_k: int = 3


COMMENT_TEMPLATES = [
    "This article provides great insights on {topic}.",
    "Very informative! I learned a lot about {topic}.",
    "Thanks for sharing this perspective on {topic}.",
    "I agree with the points made about {topic}.",
    "Could you elaborate more on {topic}?",
    "This is a helpful overview of {topic}.",
    "Interesting take on {topic}, worth reading.",
    "I found the section on {topic} particularly useful.",
    "Great explanation of {topic} for beginners.",
    "This changed my understanding of {topic}.",
]


@app.post("/api/comments/suggest")
def suggest_comments(req: SuggestionRequest):
    text = req.text.strip()
    top_k = max(1, min(req.top_k, 5))

    # Extract a short topic hint from the input text (first 3 words)
    words = text.split()
    topic = " ".join(words[:3]) if words else "this topic"

    suggestions = []
    for template in COMMENT_TEMPLATES[:top_k]:
        suggestions.append(template.format(topic=topic))

    return {"suggestions": suggestions}


# ── Credit Scoring ────────────────────────────────────────────────────────────

class CreditScoringRequest(BaseModel):
    salary: float = 0.0
    email_verified: int = 0
    bank_verified: int = 0
    id_verified: int = 0
    payslip_verified: int = 0
    is_owner: int = 0
    is_married: int = 0
    number_of_children: int = 0
    is_active: int = 1
    total_loans: float = 0.0
    loan_approval_rate: float = 0.0
    loan_rejection_rate: float = 0.0
    avg_loan_amount: float = 0.0
    avg_interest_rate: float = 0.0
    avg_duration: float = 0.0
    has_insurance: int = 0
    total_repayments: float = 0.0
    late_payment_rate: float = 0.0
    payment_reliability: float = 1.0
    total_paid_amount: float = 0.0
    avg_payment_amount: float = 0.0
    total_penalties: float = 0.0
    months_with_penalty: float = 0.0
    avg_risk_score: float = 50.0
    avg_debt_ratio: float = 0.35
    avg_cash_flow: float = 0.0
    avg_location_risk: float = 0.5
    avg_sector_risk: float = 0.5
    high_risk_count: float = 0.0
    low_risk_count: float = 0.0
    approved_reco: int = 0
    nb_assessments: float = 0.0
    avg_revenue: float = 0.0
    avg_cash_flow_fin: float = 0.0
    avg_debt_ratio_fin: float = 0.35
    pct_positive_cf: float = 0.5


@app.post("/credit-score")
def credit_score(req: CreditScoringRequest):
    """
    Rule-based credit scoring — returns a banking score (0-850),
    solvency probability, category and decision.
    """
    score = 500.0  # base score

    # ── Verification bonuses ──────────────────────────────────────────────
    score += req.email_verified   * 20
    score += req.bank_verified    * 40
    score += req.id_verified      * 30
    score += req.payslip_verified * 30

    # ── Salary ───────────────────────────────────────────────────────────
    if req.salary > 5000:   score += 60
    elif req.salary > 3000: score += 40
    elif req.salary > 1500: score += 20
    elif req.salary > 0:    score += 5
    else:                   score -= 30

    # ── Loan history ─────────────────────────────────────────────────────
    score += req.loan_approval_rate  * 50
    score -= req.loan_rejection_rate * 30
    score -= req.late_payment_rate   * 80
    score += req.payment_reliability * 60
    score += req.has_insurance       * 20

    # ── Penalties ────────────────────────────────────────────────────────
    score -= min(req.total_penalties / 100, 50)
    score -= min(req.months_with_penalty * 5, 40)

    # ── Risk ─────────────────────────────────────────────────────────────
    score -= (req.avg_risk_score / 100) * 60
    score -= req.avg_debt_ratio * 80
    if req.avg_cash_flow < 0:
        score -= min(abs(req.avg_cash_flow) / 500, 50)
    else:
        score += min(req.avg_cash_flow / 1000, 30)

    # ── Financial snapshots ───────────────────────────────────────────────
    score += req.pct_positive_cf * 30
    score -= req.avg_debt_ratio_fin * 40

    # ── Ownership / family ────────────────────────────────────────────────
    score += req.is_owner * 15
    score -= req.number_of_children * 3

    # ── Clamp to 300-850 ─────────────────────────────────────────────────
    banking_score = float(round(max(300.0, min(850.0, score)), 1))

    # ── Solvency probability ──────────────────────────────────────────────
    prob = round((banking_score - 300) / 550, 4)

    # ── Category & decision ───────────────────────────────────────────────
    if banking_score >= 750:
        category, decision, note = "EXCELLENT", "APPROVED", "Excellent credit profile"
    elif banking_score >= 650:
        category, decision, note = "GOOD", "APPROVED", "Good credit profile"
    elif banking_score >= 550:
        category, decision, note = "FAIR", "REVIEW", "Acceptable profile — manual review recommended"
    elif banking_score >= 450:
        category, decision, note = "POOR", "REJECTED", "Weak profile — high risk"
    else:
        category, decision, note = "VERY_POOR", "REJECTED", "Very high risk — loan not recommended"

    return JSONResponse(content={
        "probabilitySolvency": prob,
        "bankingScore": banking_score,
        "category": category,
        "decision": decision,
        "note": note
    })


# ── Fraud Detection ───────────────────────────────────────────────────────────

class FraudRequest(BaseModel):
    amount: float = 0.0
    txn_hour: int = 12
    txn_day: int = 0
    card_status: str = "ACTIVE"
    avg_amount: float = 0.0
    is_high_risk: int = 0
    risk_score: float = 0.0


@app.post("/predict")
def predict_fraud(req: FraudRequest):
    """
    Rule-based fraud detection — returns fraud_score (0-100), fraud_probability and label.
    """
    score = 0.0

    # ── Amount anomaly ────────────────────────────────────────────
    if req.avg_amount > 0:
        ratio = req.amount / req.avg_amount
        if ratio > 5:    score += 35
        elif ratio > 3:  score += 20
        elif ratio > 2:  score += 10

    # ── Night transaction ─────────────────────────────────────────
    if req.txn_hour >= 23 or req.txn_hour < 6:
        score += 20

    # ── Card status ───────────────────────────────────────────────
    if req.card_status in ("BLOCKED", "SUSPENDED"):
        score += 30

    # ── High risk flag ────────────────────────────────────────────
    if req.is_high_risk == 1:
        score += 25

    # ── Risk score ────────────────────────────────────────────────
    if req.risk_score >= 70:   score += 20
    elif req.risk_score >= 50: score += 10

    # ── Large amount ──────────────────────────────────────────────
    if req.amount > 5000:   score += 15
    elif req.amount > 2000: score += 8
    elif req.amount > 1000: score += 4

    # ── Weekend ───────────────────────────────────────────────────
    if req.txn_day >= 5:  # Saturday=5, Sunday=6
        score += 5

    fraud_score = int(min(100, round(score)))
    fraud_probability = round(fraud_score / 100.0, 4)

    if fraud_score >= 70:
        label = "FRAUD"
    elif fraud_score >= 40:
        label = "SUSPICIOUS"
    else:
        label = "NORMAL"

    return JSONResponse(content={
        "fraud_score": fraud_score,
        "fraud_probability": fraud_probability,
        "label": label
    })
