"""
FastAPI ML Microservice — Mawalni
Endpoints:
  POST /credit-score        → Credit scoring prediction
  POST /recommend-plan       → BO3 XGBoost repayment plan recommendation
  POST /insurance-pricing    → BO4 Gradient Boosting premium rate prediction
  POST /recommend-services   → BO2 KMeans + Collaborative Filtering marketplace recommendations
  GET  /health
"""

import os
import json
import logging
import joblib
import pickle
import numpy as np
import pandas as pd

from pathlib import Path
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from typing import Optional, List
from contextlib import asynccontextmanager

logger = logging.getLogger("mawalni-ml")

# ── Paths ─────────────────────────────────────────────────────────────────────
BASE_DIR = Path(__file__).resolve().parent
ML_DIR   = BASE_DIR / "models"

# Credit scoring model paths
CREDIT_MODEL_PATH_1 = BASE_DIR / "models" / "mawalni_scoring_model.pkl"
CREDIT_MODEL_PATH_2 = BASE_DIR.parent / "ml" / "mawalni_scoring_model.pkl"

# ── BO3 / BO4 / BO2 model state ───────────────────────────────────────────────
bo3_model            = None
bo3_encoder          = None
bo3_meta             = {}
bo4_reg              = None
bo4_cls              = None
bo4_meta             = {}

bo2_kmeans           = None
bo2_scaler           = None
bo2_user_item_matrix = None
bo2_user_similarity  = None
bo2_service_catalog  = []
bo2_user_profiles    = []
bo2_meta             = {}

_models_loaded = False
_load_error    = None

# ── Credit scoring model state ────────────────────────────────────────────────
credit_artifacts = None
credit_model     = None
credit_imputer   = None
credit_scaler    = None
CREDIT_FEATURES  = None
_credit_loaded   = False
_credit_error    = None


# ── Model loaders ─────────────────────────────────────────────────────────────
def _load_models():
    global bo3_model, bo3_encoder, bo3_meta
    global bo4_reg, bo4_cls, bo4_meta
    global bo2_kmeans, bo2_scaler, bo2_user_item_matrix, bo2_user_similarity
    global bo2_service_catalog, bo2_user_profiles, bo2_meta
    global _models_loaded, _load_error

    try:
        # ── BO3 ──────────────────────────────────────────────────────────────
        bo3_model   = joblib.load(ML_DIR / "bo3_model.joblib")
        bo3_encoder = joblib.load(ML_DIR / "bo3_label_encoder.joblib")

        with open(ML_DIR / "bo3_metadata.json") as f:
            bo3_meta = json.load(f)

        # ── BO4 ──────────────────────────────────────────────────────────────
        bo4_reg = joblib.load(ML_DIR / "bo4_regression_model.joblib")
        bo4_cls = joblib.load(ML_DIR / "bo4_classification_model.joblib")

        with open(ML_DIR / "bo4_metadata.json") as f:
            bo4_meta = json.load(f)

        # ── BO2 ──────────────────────────────────────────────────────────────
        bo2_kmeans           = joblib.load(ML_DIR / "bo2_kmeans.joblib")
        bo2_scaler           = joblib.load(ML_DIR / "bo2_scaler.joblib")
        bo2_user_item_matrix = joblib.load(ML_DIR / "bo2_user_item_matrix.joblib")
        bo2_user_similarity  = joblib.load(ML_DIR / "bo2_user_similarity.joblib")

        with open(ML_DIR / "bo2_metadata.json") as f:
            bo2_meta = json.load(f)
        with open(ML_DIR / "bo2_service_catalog.json") as f:
            bo2_service_catalog = json.load(f)
        with open(ML_DIR / "bo2_user_profiles.json") as f:
            bo2_user_profiles = json.load(f)

        _models_loaded = True
        _load_error    = None
        logger.info("[MawalniML] All BO2/BO3/BO4 models loaded from %s", ML_DIR)

    except FileNotFoundError as e:
        _models_loaded = False
        _load_error    = f"Model file not found: {e.filename}"
        logger.error("[MawalniML] %s", _load_error)

    except Exception as e:
        _models_loaded = False
        _load_error    = str(e)
        logger.error("[MawalniML] Failed to load models: %s", _load_error)


def _load_credit_model():
    global credit_artifacts, credit_model, credit_imputer, credit_scaler
    global CREDIT_FEATURES, _credit_loaded, _credit_error

    try:
        model_path = CREDIT_MODEL_PATH_1 if CREDIT_MODEL_PATH_1.exists() else CREDIT_MODEL_PATH_2

        with open(model_path, "rb") as f:
            credit_artifacts = pickle.load(f)

        credit_model   = credit_artifacts.get("lr_best") or credit_artifacts.get("model")
        credit_imputer = credit_artifacts.get("imputer")
        credit_scaler  = credit_artifacts.get("scaler")

        CREDIT_FEATURES = (
            credit_artifacts.get("FEATURES")
            or credit_artifacts.get("features")
            or credit_artifacts.get("feature_names")
        )

        if credit_model is None:
            raise ValueError(
                f"credit model not found inside pkl. Available keys: {list(credit_artifacts.keys())}"
            )
        if CREDIT_FEATURES is None:
            raise ValueError(
                f"CREDIT_FEATURES not found inside pkl. Available keys: {list(credit_artifacts.keys())}"
            )

        _credit_loaded = True
        _credit_error  = None
        logger.info("[MawalniML] Credit scoring model loaded from %s", model_path)

    except Exception as e:
        _credit_loaded = False
        _credit_error  = str(e)
        logger.error("[MawalniML] Failed to load credit scoring model: %s", _credit_error)


# ── App lifespan ──────────────────────────────────────────────────────────────
@asynccontextmanager
async def lifespan(app: FastAPI):
    _load_models()
    _load_credit_model()
    yield


app = FastAPI(title="Mawalni ML Service", version="2.0.0", lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


# =============================================================================
# CREDIT SCORING
# =============================================================================

class CreditScoringRequest(BaseModel):
    salary: float = 0
    email_verified: int = 0
    bank_verified: int = 0
    id_verified: int = 0
    payslip_verified: int = 0
    is_owner: int = 0
    is_married: int = 0
    number_of_children: int = 0
    is_active: int = 1

    total_loans: float = 0
    loan_approval_rate: float = 0
    loan_rejection_rate: float = 0
    avg_loan_amount: float = 0
    avg_interest_rate: float = 8
    avg_duration: float = 24
    has_insurance: int = 0

    total_repayments: float = 0
    late_payment_rate: float = 0
    payment_reliability: float = 0
    total_paid_amount: float = 0
    avg_payment_amount: float = 0

    total_penalties: float = 0
    months_with_penalty: float = 0

    avg_risk_score: float = 50
    avg_debt_ratio: float = 0.35
    avg_cash_flow: float = 0
    avg_location_risk: float = 0.3
    avg_sector_risk: float = 0.3
    high_risk_count: float = 0
    low_risk_count: float = 0
    approved_reco: int = 0
    nb_assessments: float = 0

    avg_revenue: float = 0
    avg_cash_flow_fin: float = 0
    avg_debt_ratio_fin: float = 0.35
    pct_positive_cf: float = 0.5


def score_category(score: float) -> str:
    if score >= 750:
        return "EXCELLENT"
    if score >= 650:
        return "GOOD"
    if score >= 550:
        return "MEDIUM"
    if score >= 450:
        return "RISKY"
    return "VERY_RISKY"


def decision_from_score(score: float) -> str:
    if score >= 650:
        return "APPROVED"
    if score >= 550:
        return "MANUAL_REVIEW"
    return "REJECTED"


def probability_to_score(probability: float) -> float:
    probability = float(np.clip(probability, 0.001, 0.999))
    return float(np.clip(300 + probability * 550, 300, 850))


def business_score_from_variables(row: dict) -> float:
    score = 500.0

    score += min(row.get("salary", 0) / 50, 80)
    score += row.get("verification_score", 0) * 15
    score += 20 if row.get("is_owner", 0) == 1 else 0
    score += 10 if row.get("is_married", 0) == 1 else 0
    score -= row.get("number_of_children", 0) * 5
    score += 15 if row.get("is_active", 1) == 1 else -50

    score += row.get("loan_approval_rate", 0) * 70
    score -= row.get("loan_rejection_rate", 0) * 80
    score += 15 if row.get("has_insurance", 0) == 1 else 0
    score -= max(row.get("avg_interest_rate", 8) - 8, 0) * 2
    score -= max(row.get("avg_duration", 24) - 24, 0) * 1

    score += row.get("payment_reliability", 0) * 120
    score -= row.get("late_payment_rate", 0) * 120
    score += min(row.get("total_paid_amount", 0) / 100, 50)
    score += min(row.get("avg_payment_amount", 0) / 100, 30)

    score -= row.get("total_penalties", 0) * 10
    score -= row.get("months_with_penalty", 0) * 8

    score -= max(row.get("avg_risk_score", 50) - 50, 0) * 2
    score += max(50 - row.get("avg_risk_score", 50), 0) * 1.5
    score -= max(row.get("avg_debt_ratio", 0.35) - 0.35, 0) * 200
    score += min(row.get("avg_cash_flow", 0) / 50, 60)
    score -= row.get("avg_location_risk", 0.3) * 35
    score -= row.get("avg_sector_risk", 0.3) * 35
    score -= row.get("high_risk_count", 0) * 40
    score += row.get("low_risk_count", 0) * 30
    score += row.get("approved_reco", 0) * 25

    score += min(row.get("avg_revenue", 0) / 100, 70)
    score += min(row.get("avg_cash_flow_fin", 0) / 50, 60)
    score -= max(row.get("avg_debt_ratio_fin", 0.35) - 0.35, 0) * 200
    score += row.get("pct_positive_cf", 0.5) * 50

    return float(np.clip(score, 300, 850))


def final_score(probability: float, row: dict) -> float:
    ml_score       = probability_to_score(probability)
    business_score = business_score_from_variables(row)
    return float(np.clip((ml_score * 0.60) + (business_score * 0.40), 300, 850))


def score_to_display_probability(score: float) -> float:
    score = float(np.clip(score, 300, 850))
    return float(np.clip((score - 300) / 550, 0.001, 0.999))


@app.post("/credit-score")
def credit_score(req: CreditScoringRequest):
    if not _credit_loaded:
        raise HTTPException(
            status_code=500,
            detail=f"Credit scoring model not loaded: {_credit_error}",
        )

    row = req.model_dump()
    row["verification_score"] = (
        row.get("email_verified", 0)
        + row.get("bank_verified", 0)
        + row.get("id_verified", 0)
        + row.get("payslip_verified", 0)
    )

    is_new_client = (
        row.get("total_loans", 0) == 0
        and row.get("total_repayments", 0) == 0
    )

    df = pd.DataFrame([row])
    for feature in CREDIT_FEATURES:
        if feature not in df.columns:
            df[feature] = 0

    X = df[CREDIT_FEATURES].copy()
    X = X.apply(pd.to_numeric, errors="coerce").fillna(0)

    try:
        if credit_imputer is not None:
            try:
                X = credit_imputer.transform(X)
            except Exception:
                pass

        if credit_scaler is not None:
            X = credit_scaler.transform(X)

        if hasattr(credit_model, "predict_proba"):
            probability = float(credit_model.predict_proba(X)[0][1])
        else:
            prediction  = float(credit_model.predict(X)[0])
            probability = float(np.clip(prediction, 0.001, 0.999))

        score               = final_score(probability, row)
        display_probability = score_to_display_probability(score)
        category            = score_category(score)
        decision            = decision_from_score(score)
        note = (
            "Nouveau client — score calculé avec modèle ML et variables disponibles"
            if is_new_client
            else "Score recalculé avec modèle ML et les 37 variables"
        )

        return {
            "probabilitySolvency": round(display_probability, 4),
            "bankingScore":        round(score, 1),
            "category":            category,
            "decision":            decision,
            "note":                note,
        }

    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Credit scoring prediction error: {e}")


# =============================================================================
# BO2 — Marketplace Recommendation
# =============================================================================

class RecommendRequest(BaseModel):
    user_id: Optional[int] = None
    salary: float = 3000.0
    n_commands: float = 0.0
    total_spent: float = 0.0
    top_n: int = 5
    exclude_service_ids: Optional[List[int]] = None


def _get_cluster_for_new_user(salary: float, n_commands: float, total_spent: float) -> int:
    features = np.array([[
        salary,
        0.0,
        0.0,
        0.0,
        1.5,
        0.35,
        total_spent / max(1, n_commands),
        (total_spent / max(1, n_commands)) / max(1, salary),
        2.0,
        0.0,
        0.5,
        24.0,
    ]])
    try:
        scaled  = bo2_scaler.transform(features)
        cluster = int(bo2_kmeans.predict(scaled)[0])
        return cluster
    except Exception:
        return 0


def _get_service_info(service_id: int) -> dict:
    for s in bo2_service_catalog:
        if s.get("service_id") == service_id:
            return s
    return {"service_id": service_id, "name_service": f"Service #{service_id}", "category": "Unknown", "price": 0}


@app.post("/recommend-services")
def recommend_services(req: RecommendRequest):
    if not _models_loaded:
        raise HTTPException(status_code=503, detail=f"BO2 model unavailable: {_load_error or 'not loaded'}")

    exclude = set(req.exclude_service_ids or [])
    top_n   = max(1, min(req.top_n, 20))

    # ── Known user → collaborative filtering ─────────────────────────────────
    if req.user_id is not None:
        user_profile = next((u for u in bo2_user_profiles if u["user_id"] == req.user_id), None)

        if user_profile is not None:
            cluster = int(user_profile.get("cluster_best", 0))

            try:
                user_idx = req.user_id - 1
                if 0 <= user_idx < bo2_user_item_matrix.shape[0]:
                    sim_scores     = bo2_user_similarity[user_idx]
                    matrix         = (bo2_user_item_matrix.toarray()
                                      if hasattr(bo2_user_item_matrix, "toarray")
                                      else bo2_user_item_matrix)
                    weighted_scores = np.dot(sim_scores, matrix)

                    user_row       = matrix[user_idx]
                    already_bought = set(np.where(user_row > 0)[0].tolist())

                    ranked = sorted(enumerate(weighted_scores), key=lambda x: x[1], reverse=True)
                    recs   = []
                    for item_idx, score in ranked:
                        service_id = item_idx + 1
                        if service_id not in exclude and item_idx not in already_bought:
                            info = _get_service_info(service_id)
                            recs.append({
                                "service_id":   service_id,
                                "name_service": info.get("name_service", f"Service #{service_id}"),
                                "category":     info.get("category", ""),
                                "price":        info.get("price", 0),
                                "score":        round(float(score), 4),
                                "reason":       "Recommended based on similar users",
                                "strategy":     "collaborative_filtering",
                            })
                        if len(recs) >= top_n:
                            break

                    if recs:
                        return {"user_id": req.user_id, "cluster": cluster,
                                "strategy": "collaborative_filtering", "recommendations": recs}
            except Exception as e:
                logger.warning("Collaborative filtering failed for user %s: %s", req.user_id, e)

            # Fallback: cluster-based
            cluster_str = str(cluster)
            top_items   = bo2_meta.get("top_by_cluster", {}).get(cluster_str, bo2_meta.get("top_global_items", []))
            recs = []
            for service_id in top_items:
                if service_id not in exclude:
                    info = _get_service_info(service_id)
                    recs.append({
                        "service_id":   service_id,
                        "name_service": info.get("name_service", f"Service #{service_id}"),
                        "category":     info.get("category", ""),
                        "price":        info.get("price", 0),
                        "score":        0.8,
                        "reason":       "Popular in your profile cluster",
                        "strategy":     "cluster_based",
                    })
                if len(recs) >= top_n:
                    break

            return {"user_id": req.user_id, "cluster": cluster,
                    "strategy": "cluster_based", "recommendations": recs}

    # ── New/anonymous user → cluster assignment ───────────────────────────────
    cluster     = _get_cluster_for_new_user(req.salary, req.n_commands, req.total_spent)
    cluster_str = str(cluster)
    top_items   = bo2_meta.get("top_by_cluster", {}).get(cluster_str, bo2_meta.get("top_global_items", []))

    recs = []
    for service_id in top_items:
        if service_id not in exclude:
            info = _get_service_info(service_id)
            recs.append({
                "service_id":   service_id,
                "name_service": info.get("name_service", f"Service #{service_id}"),
                "category":     info.get("category", ""),
                "price":        info.get("price", 0),
                "score":        0.75,
                "reason":       "Popular in your financial profile",
                "strategy":     "cluster_based",
            })
        if len(recs) >= top_n:
            break

    # Pad with global top items if needed
    if len(recs) < top_n:
        for service_id in bo2_meta.get("top_global_items", []):
            if service_id not in exclude and not any(r["service_id"] == service_id for r in recs):
                info = _get_service_info(service_id)
                recs.append({
                    "service_id":   service_id,
                    "name_service": info.get("name_service", f"Service #{service_id}"),
                    "category":     info.get("category", ""),
                    "price":        info.get("price", 0),
                    "score":        0.6,
                    "reason":       "Trending on Mawalni",
                    "strategy":     "global_popular",
                })
            if len(recs) >= top_n:
                break

    return {"user_id": req.user_id, "cluster": cluster,
            "strategy": "cluster_based", "recommendations": recs}


# =============================================================================
# BO3 — Repayment Plan Recommendation
# =============================================================================

PLAN_LABELS = {
    "CONSTANT_ANNUITY":  "Constant Annuities",
    "CONSTANT_PRINCIPAL": "Constant Principal",
    "DEFERRED":          "Deferred Repayment",
    "IN_FINE":           "In Fine (Bullet)",
    "EARLY_REPAYMENT":   "Early Repayment",
}

CLASS_TO_METHOD = [
    "CONSTANT_ANNUITY", "CONSTANT_PRINCIPAL", "DEFERRED", "IN_FINE", "EARLY_REPAYMENT",
]

PLAN_ADVANTAGES = {
    "CONSTANT_ANNUITY":  ["Fixed monthly payment", "Easy to budget", "Most common choice"],
    "CONSTANT_PRINCIPAL": ["Lower total interest", "Payments decrease over time", "Good if income may grow"],
    "DEFERRED":          ["3-month grace period", "Time to stabilize finances", "Slightly higher total cost"],
    "IN_FINE":           ["Very low monthly payments", "Ideal if you expect a lump sum", "Higher total interest"],
    "EARLY_REPAYMENT":   ["Flexibility to repay early", "No early repayment penalty", "Save on interest"],
}

RANK_LABELS = ["Recommended", "Good choice", "Alternative", "Possible", "Less suitable"]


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
        raise HTTPException(status_code=503, detail=f"BO3 model unavailable: {_load_error or 'not loaded'}")

    loan_to_salary = (
        req.loan_to_salary_ratio
        if req.loan_to_salary_ratio is not None
        else (req.loan_amount / req.salary if req.salary > 0 else 99.0)
    )

    loan_to_annual = (
        req.loan_to_annual_salary
        if req.loan_to_annual_salary is not None
        else (req.loan_amount / (req.salary * 12 + 1) if req.salary > 0 else 99.0)
    )

    monthly_payment = req.loan_amount / max(1, req.duration_months)
    income          = req.salary + max(0, req.avg_cash_flow)

    dscr = (
        req.dscr_approx
        if req.dscr_approx is not None
        else (round(income / monthly_payment, 2) if monthly_payment > 0 else 10.0)
    )

    features = np.array([[
        req.salary,
        req.avg_cash_flow,
        req.min_cash_flow,
        req.max_cash_flow,
        req.cash_flow_stability,
        req.avg_debt_ratio,
        req.loan_amount,
        loan_to_salary,
        loan_to_annual,
        dscr,
        req.family_burden,
        req.guarantor_ratio,
        float(req.duration_months),
        1.0 if req.is_owner else 0.0,
        1.0 if req.is_married else 0.0,
    ]])

    try:
        proba = bo3_model.predict_proba(features)[0]
    except Exception as e:
        raise HTTPException(status_code=500, detail=f"Prediction error: {e}")

    indexed = sorted(enumerate(proba), key=lambda x: x[1], reverse=True)

    plans = []
    for rank, (cls_idx, prob) in enumerate(indexed):
        method = CLASS_TO_METHOD[cls_idx]
        pct    = round(max(1.0, prob * 100), 1)
        plans.append({
            "method":            method,
            "label":             PLAN_LABELS.get(method, method),
            "score":             pct,
            "successProbability": pct,
            "rank":              rank + 1,
            "rankLabel":         RANK_LABELS[rank] if rank < len(RANK_LABELS) else "",
            "advantages":        PLAN_ADVANTAGES.get(method, []),
        })

    best_method = plans[0]["method"] if plans else "CONSTANT_ANNUITY"

    if req.avg_cash_flow < 0 or dscr < 1.5:
        summary = "Profile under financial pressure — deferred repayment recommended"
    elif dscr > 4 or req.is_owner:
        summary = "Strong profile — constant principal or early repayment advisable"
    elif req.max_cash_flow - req.min_cash_flow > 5000:
        summary = "Irregular income — In Fine plan may be suitable"
    else:
        summary = "Balanced profile — constant annuities recommended"

    return {"plans": plans, "bestMethod": best_method, "profileSummary": summary}


# =============================================================================
# BO4 — Insurance Pricing
# =============================================================================

QUARTILE_RATE = {"Q1": 0.15, "Q2": 0.30, "Q3": 0.50, "Q4": 0.75, "Q5": 1.20}
QUARTILE_RISK = {"Q1": "LOW", "Q2": "LOW", "Q3": "MEDIUM", "Q4": "HIGH", "Q5": "HIGH"}
QUARTILE_EXPLANATION = {
    "Q1": "Very low-risk profile — best premium rate",
    "Q2": "Low-risk profile — favorable premium rate",
    "Q3": "Moderate risk profile — standard premium rate",
    "Q4": "Higher-risk profile — elevated premium rate",
    "Q5": "High-risk profile — maximum premium rate",
}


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
        raise HTTPException(status_code=503, detail=f"BO4 model unavailable: {_load_error or 'not loaded'}")

    loan_to_salary = (
        req.loan_to_salary
        if req.loan_to_salary is not None
        else (req.loan_amount / req.salary if req.salary > 0 else 99.0)
    )

    loan_to_coverage = (
        req.loan_to_coverage
        if req.loan_to_coverage is not None
        else (req.loan_amount / req.coverage_amount if req.coverage_amount > 0 else 1.0)
    )

    monthly = req.loan_amount / max(1, req.loan_duration)
    income  = req.salary + max(0, req.avg_cash_flow)

    dscr = (
        req.dscr
        if req.dscr is not None
        else (round(income / monthly, 2) if monthly > 0 else 10.0)
    )

    features = np.array([[
        req.coverage_amount,
        float(req.insurance_duration),
        req.salary,
        req.family_burden,
        1.0 if req.is_owner else 0.0,
        1.0 if req.is_married else 0.0,
        req.risk_map,
        req.risk_score,
        req.credit_score,
        req.debt_ratio,
        req.location_risk,
        req.sector_risk,
        req.avg_cash_flow,
        req.min_cash_flow,
        req.avg_debt_ratio,
        req.cash_flow_stability,
        req.avg_revenue,
        req.avg_expenses,
        req.avg_loan_amount,
        req.avg_interest,
        req.avg_duration,
        req.total_borrowed,
        req.loan_amount,
        req.loan_interest_rate,
        float(req.loan_duration),
        loan_to_salary,
        loan_to_coverage,
        dscr,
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


# =============================================================================
# HEALTH
# =============================================================================

@app.get("/")
def root():
    return {
        "service":              "Mawalni ML Service",
        "bo3_bo4_loaded":       _models_loaded,
        "bo3_bo4_error":        _load_error,
        "credit_loaded":        _credit_loaded,
        "credit_error":         _credit_error,
        "credit_features_count": len(CREDIT_FEATURES) if CREDIT_FEATURES else 0,
    }


@app.get("/health")
def health():
    return {
        "status":          "ok" if (_models_loaded and _credit_loaded) else "degraded",
        "bo3_bo4_loaded":  _models_loaded,
        "bo3_bo4_error":   _load_error,
        "credit_loaded":   _credit_loaded,
        "credit_error":    _credit_error,
        "models":          ["credit_scoring", "bo2_kmeans_collaborative", "bo3_xgboost", "bo4_gradient_boosting"],
    }