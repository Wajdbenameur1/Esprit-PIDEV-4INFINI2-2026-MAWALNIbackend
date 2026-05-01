from fastapi import FastAPI, HTTPException
from pydantic import BaseModel
from pathlib import Path
import pickle
import numpy as np
import pandas as pd

app = FastAPI(title="MAWALNI Credit Scoring Service")

# src/main/resources/ml-service/credit_scoring_api.py
# src/main/resources/ml/mawalni_scoring_model.pkl
BASE_DIR = Path(__file__).resolve().parents[1]
MODEL_PATH = BASE_DIR / "ml" / "mawalni_scoring_model.pkl"

try:
    with open(MODEL_PATH, "rb") as f:
        artifacts = pickle.load(f)

    model = artifacts.get("lr_best") or artifacts.get("model")
    imputer = artifacts.get("imputer")
    scaler = artifacts.get("scaler")
    FEATURES = (
        artifacts.get("FEATURES")
        or artifacts.get("features")
        or artifacts.get("feature_names")
    )

    if model is None:
        raise ValueError(
            f"model not found inside pkl. Available keys: {list(artifacts.keys())}"
        )

    if FEATURES is None:
        raise ValueError(
            f"FEATURES not found inside pkl. Available keys: {list(artifacts.keys())}"
        )

except Exception as e:
    artifacts = None
    model = None
    imputer = None
    scaler = None
    FEATURES = None
    LOAD_ERROR = str(e)
else:
    LOAD_ERROR = None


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


@app.get("/")
def home():
    return {
        "service": "MAWALNI Credit Scoring Service",
        "status": "running" if LOAD_ERROR is None else "error",
        "model_path": str(MODEL_PATH),
        "model_loaded": LOAD_ERROR is None,
        "error": LOAD_ERROR,
        "features_count": len(FEATURES) if FEATURES else 0,
    }


@app.post("/credit-score")
def credit_score(req: CreditScoringRequest):
    if LOAD_ERROR is not None:
        raise HTTPException(
            status_code=500,
            detail=f"Model not loaded: {LOAD_ERROR}"
        )

    row = req.dict()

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

    for feature in FEATURES:
        if feature not in df.columns:
            df[feature] = 0

    X = df[FEATURES].copy()

    # Convert all values to numeric and replace NaN with 0
    X = X.apply(pd.to_numeric, errors="coerce")
    X = X.fillna(0)

    try:
        # Skip imputer because it causes sklearn version error
        if scaler is not None:
            X = scaler.transform(X)

        if hasattr(model, "predict_proba"):
            probability = float(model.predict_proba(X)[0][1])
        else:
            prediction = float(model.predict(X)[0])
            probability = float(np.clip(prediction, 0.001, 0.999))

        if is_new_client:
            score = float(
                np.clip(
                    500
                    + row["verification_score"] * 35
                    + min(row.get("salary", 0) / 100, 80)
                    + (30 if row.get("is_owner", 0) == 1 else 0)
                    + (20 if row.get("is_active", 1) == 1 else -50),
                    300,
                    850,
                )
            )
            note = "Nouveau client — score basé sur profil sans historique"
        else:
            score = probability_to_score(probability)
            note = "Score basé sur historique client"

        return {
            "probabilitySolvency": round(probability, 4),
            "bankingScore": round(score, 1),
            "category": score_category(score),
            "decision": decision_from_score(score),
            "note": note,
        }

    except Exception as e:
        raise HTTPException(
            status_code=500,
            detail=f"Prediction error: {e}"
        )