"""
FastAPI ML Microservice — Mawalni
Endpoints:
  POST /recommend-plan       → BO3 XGBoost repayment plan recommendation
  POST /insurance-pricing    → BO4 Gradient Boosting premium rate prediction
  POST /recommend-services   → BO2 KMeans + Collaborative Filtering marketplace recommendations
  GET  /health
"""

import os
import json
import logging
import joblib
import numpy as np
from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
from typing import Optional, List
from contextlib import asynccontextmanager

logger = logging.getLogger("mawalni-ml")

# ── Paths ─────────────────────────────────────────────────────────────────────
BASE_DIR = os.path.dirname(os.path.abspath(__file__))
ML_DIR   = os.path.join(BASE_DIR, "models")

# ── Model state ───────────────────────────────────────────────────────────────
bo3_model   = None
bo3_encoder = None
bo3_meta    = {}
bo4_reg     = None
bo4_cls     = None
bo4_meta    = {}

# BO2 — Marketplace Recommendation
bo2_kmeans          = None
bo2_scaler          = None
bo2_user_item_matrix = None
bo2_user_similarity  = None
bo2_service_catalog  = []
bo2_user_profiles    = []
bo2_meta             = {}

_models_loaded = False
_load_error    = None


def _load_models():
    global bo3_model, bo3_encoder, bo3_meta
    global bo4_reg, bo4_cls, bo4_meta
    global bo2_kmeans, bo2_scaler, bo2_user_item_matrix, bo2_user_similarity
    global bo2_service_catalog, bo2_user_profiles, bo2_meta
    global _models_loaded, _load_error

    try:
        # ── BO3 ──────────────────────────────────────────────────────────────
        bo3_model   = joblib.load(os.path.join(ML_DIR, "bo3_model.joblib"))
        bo3_encoder = joblib.load(os.path.join(ML_DIR, "bo3_label_encoder.joblib"))
        with open(os.path.join(ML_DIR, "bo3_metadata.json")) as f:
            bo3_meta = json.load(f)

        # ── BO4 ──────────────────────────────────────────────────────────────
        bo4_reg = joblib.load(os.path.join(ML_DIR, "bo4_regression_model.joblib"))
        bo4_cls = joblib.load(os.path.join(ML_DIR, "bo4_classification_model.joblib"))
        with open(os.path.join(ML_DIR, "bo4_metadata.json")) as f:
            bo4_meta = json.load(f)

        # ── BO2 ──────────────────────────────────────────────────────────────
        bo2_kmeans           = joblib.load(os.path.join(ML_DIR, "bo2_kmeans.joblib"))
        bo2_scaler           = joblib.load(os.path.join(ML_DIR, "bo2_scaler.joblib"))
        bo2_user_item_matrix = joblib.load(os.path.join(ML_DIR, "bo2_user_item_matrix.joblib"))
        bo2_user_similarity  = joblib.load(os.path.join(ML_DIR, "bo2_user_similarity.joblib"))
        with open(os.path.join(ML_DIR, "bo2_metadata.json")) as f:
            bo2_meta = json.load(f)
        with open(os.path.join(ML_DIR, "bo2_service_catalog.json")) as f:
            bo2_service_catalog = json.load(f)
        with open(os.path.join(ML_DIR, "bo2_user_profiles.json")) as f:
            bo2_user_profiles = json.load(f)

        _models_loaded = True
        logger.info("[MawalniML] All models loaded from %s", ML_DIR)

    except FileNotFoundError as e:
        _load_error = f"Model file not found: {e.filename}"
        logger.error("[MawalniML] %s", _load_error)
    except Exception as e:
        _load_error = str(e)
        logger.error("[MawalniML] Failed to load models: %s", _load_error)


# ── Plan labels ───────────────────────────────────────────────────────────────
PLAN_LABELS = {
    "CONSTANT_ANNUITY":   "Constant Annuities",
    "CONSTANT_PRINCIPAL": "Constant Principal",
    "DEFERRED":           "Deferred Repayment",
    "IN_FINE":            "In Fine (Bullet)",
    "EARLY_REPAYMENT":    "Early Repayment",
}
CLASS_TO_METHOD = [
    "CONSTANT_ANNUITY", "CONSTANT_PRINCIPAL", "DEFERRED", "IN_FINE", "EARLY_REPAYMENT",
]
PLAN_ADVANTAGES = {
    "CONSTANT_ANNUITY":   ["Fixed monthly payment", "Easy to budget", "Most common choice"],
    "CONSTANT_PRINCIPAL": ["Lower total interest", "Payments decrease over time", "Good if income may grow"],
    "DEFERRED":           ["3-month grace period", "Time to stabilize finances", "Slightly higher total cost"],
    "IN_FINE":            ["Very low monthly payments", "Ideal if you expect a lump sum", "Higher total interest"],
    "EARLY_REPAYMENT":    ["Flexibility to repay early", "No early repayment penalty", "Save on interest"],
}
RANK_LABELS = ["Recommended", "Good choice", "Alternative", "Possible", "Less suitable"]

QUARTILE_RATE = {"Q1": 0.15, "Q2": 0.30, "Q3": 0.50, "Q4": 0.75, "Q5": 1.20}
QUARTILE_RISK = {"Q1": "LOW", "Q2": "LOW", "Q3": "MEDIUM", "Q4": "HIGH", "Q5": "HIGH"}
QUARTILE_EXPLANATION = {
    "Q1": "Very low-risk profile — best premium rate",
    "Q2": "Low-risk profile — favorable premium rate",
    "Q3": "Moderate risk profile — standard premium rate",
    "Q4": "Higher-risk profile — elevated premium rate",
    "Q5": "High-risk profile — maximum premium rate",
}


# ── App ───────────────────────────────────────────────────────────────────────
@asynccontextmanager
async def lifespan(app: FastAPI):
    _load_models()
    yield

app = FastAPI(title="Mawalni ML Service", version="2.0.0", lifespan=lifespan)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)


# ══════════════════════════════════════════════════════════════════════════════
# BO2 — Marketplace Recommendation
# ══════════════════════════════════════════════════════════════════════════════

class RecommendRequest(BaseModel):
    user_id: Optional[int] = None          # known user → collaborative filtering
    salary: float = 3000.0
    n_commands: float = 0.0
    total_spent: float = 0.0
    top_n: int = 5
    exclude_service_ids: Optional[List[int]] = None  # already purchased


def _get_cluster_for_new_user(salary: float, n_commands: float, total_spent: float) -> int:
    """Assign a new user to a cluster using the scaler + kmeans."""
    # Use median values for missing features
    features = np.array([[
        salary,          # salary
        0.0,             # avg_cash_flow
        0.0,             # min_cash_flow
        0.0,             # max_cash_flow
        1.5,             # cash_flow_stability
        0.35,            # avg_debt_ratio
        total_spent / max(1, n_commands),  # loan_amount proxy
        (total_spent / max(1, n_commands)) / max(1, salary),  # loan_to_salary
        2.0,             # dscr_approx
        0.0,             # family_burden
        0.5,             # guarantor_ratio
        24.0,            # duration_months
    ]])
    try:
        scaled = bo2_scaler.transform(features)
        cluster = int(bo2_kmeans.predict(scaled)[0])
        return cluster
    except Exception:
        return 0


def _get_service_info(service_id: int) -> dict:
    """Look up service details from catalog."""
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

    # ── Strategy 1: Known user → collaborative filtering ─────────────────────
    if req.user_id is not None:
        # Find user in profiles
        user_profile = next((u for u in bo2_user_profiles if u["user_id"] == req.user_id), None)

        if user_profile is not None:
            cluster = int(user_profile.get("cluster_best", 0))

            # Try collaborative filtering via user-item matrix
            try:
                # Get user index in matrix
                user_ids_in_matrix = list(range(bo2_user_item_matrix.shape[0]))
                user_idx = req.user_id - 1  # 0-indexed

                if 0 <= user_idx < bo2_user_item_matrix.shape[0]:
                    # Get similarity scores for this user
                    sim_scores = bo2_user_similarity[user_idx]

                    # Weighted sum of other users' item scores
                    weighted_scores = np.dot(sim_scores, bo2_user_item_matrix.toarray()
                                             if hasattr(bo2_user_item_matrix, 'toarray')
                                             else bo2_user_item_matrix)

                    # Zero out already-purchased items
                    user_row = (bo2_user_item_matrix.toarray()[user_idx]
                                if hasattr(bo2_user_item_matrix, 'toarray')
                                else bo2_user_item_matrix[user_idx])
                    already_bought = set(np.where(user_row > 0)[0].tolist())

                    # Rank by score
                    ranked = sorted(enumerate(weighted_scores), key=lambda x: x[1], reverse=True)
                    recs = []
                    for item_idx, score in ranked:
                        service_id = item_idx + 1  # 1-indexed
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
                        return {
                            "user_id":  req.user_id,
                            "cluster":  cluster,
                            "strategy": "collaborative_filtering",
                            "recommendations": recs,
                        }
            except Exception as e:
                logger.warning("Collaborative filtering failed for user %s: %s", req.user_id, e)

            # Fallback: cluster-based recommendations
            cluster_str = str(cluster)
            top_items = bo2_meta.get("top_by_cluster", {}).get(cluster_str, bo2_meta.get("top_global_items", []))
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
                        "reason":       f"Popular in your profile cluster",
                        "strategy":     "cluster_based",
                    })
                if len(recs) >= top_n:
                    break

            return {
                "user_id":  req.user_id,
                "cluster":  cluster,
                "strategy": "cluster_based",
                "recommendations": recs,
            }

    # ── Strategy 2: New/anonymous user → cluster assignment ──────────────────
    cluster = _get_cluster_for_new_user(req.salary, req.n_commands, req.total_spent)
    cluster_str = str(cluster)
    top_items = bo2_meta.get("top_by_cluster", {}).get(cluster_str, bo2_meta.get("top_global_items", []))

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

    return {
        "user_id":  req.user_id,
        "cluster":  cluster,
        "strategy": "cluster_based",
        "recommendations": recs,
    }


# ══════════════════════════════════════════════════════════════════════════════
# BO3 — Repayment Plan Recommendation
# ══════════════════════════════════════════════════════════════════════════════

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

    indexed = sorted(enumerate(proba), key=lambda x: x[1], reverse=True)
    plans = []
    for rank, (cls_idx, prob) in enumerate(indexed):
        method = CLASS_TO_METHOD[cls_idx]
        pct = round(max(1.0, prob * 100), 1)
        plans.append({
            "method": method, "label": PLAN_LABELS.get(method, method),
            "score": pct, "successProbability": pct,
            "rank": rank + 1, "rankLabel": RANK_LABELS[rank] if rank < len(RANK_LABELS) else "",
            "advantages": PLAN_ADVANTAGES.get(method, []),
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


# ══════════════════════════════════════════════════════════════════════════════
# BO4 — Insurance Pricing
# ══════════════════════════════════════════════════════════════════════════════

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

    loan_to_salary   = req.loan_to_salary if req.loan_to_salary is not None \
        else (req.loan_amount / req.salary if req.salary > 0 else 99.0)
    loan_to_coverage = req.loan_to_coverage if req.loan_to_coverage is not None \
        else (req.loan_amount / req.coverage_amount if req.coverage_amount > 0 else 1.0)
    monthly = req.loan_amount / max(1, req.loan_duration)
    income  = req.salary + max(0, req.avg_cash_flow)
    dscr    = req.dscr if req.dscr is not None \
        else (round(income / monthly, 2) if monthly > 0 else 10.0)

    features = np.array([[
        req.coverage_amount, float(req.insurance_duration), req.salary,
        req.family_burden, 1.0 if req.is_owner else 0.0, 1.0 if req.is_married else 0.0,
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
        "premiumRate": pred_rate, "monthlyPremium": monthly_premium,
        "annualPremium": annual_premium,
        "riskLevel": QUARTILE_RISK.get(quartile, "MEDIUM"),
        "riskQuartile": quartile,
        "riskExplanation": QUARTILE_EXPLANATION.get(quartile, "Standard risk profile"),
        "source": "bo4-gradient-boosting",
    }


# ══════════════════════════════════════════════════════════════════════════════
# Health
# ══════════════════════════════════════════════════════════════════════════════

@app.get("/health")
def health():
    return {
        "status":        "ok" if _models_loaded else "degraded",
        "models_loaded": _models_loaded,
        "error":         _load_error,
        "models":        ["bo2_kmeans_collaborative", "bo3_xgboost", "bo4_gradient_boosting"],
    }
