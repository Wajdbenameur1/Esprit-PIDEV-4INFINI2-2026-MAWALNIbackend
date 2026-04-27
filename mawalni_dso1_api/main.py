# ============================================================
#  MAWALNI – DSO1 Risk Prediction  |  FastAPI Microservice
#  Fichier : mawalni_dso1_api/main.py
#  Port    : 8000
# ============================================================
#
#  Ce fichier charge les modèles ML entraînés (.pkl)
#  et expose un endpoint REST consommé par Spring Boot.
#
#  Endpoint principal :
#    POST /api/dso1/predict   → retourne risk_level + score + probabilités
#    GET  /health             → vérifie que les modèles sont bien chargés
#
# ============================================================

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
import numpy as np
import pickle
from pathlib import Path
import uvicorn



# ─── Application ─────────────────────────────────────────────
app = FastAPI(
    title="MAWALNI DSO1 – Risk Prediction API",
    description="Prédit le risque de défaut d'un projet : LOW / MEDIUM / HIGH",
    version="1.0.0"
)

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],   # En production, mettre l'URL de Spring/Angular
    allow_methods=["*"],
    allow_headers=["*"],
)

# ─── Chargement des modèles au démarrage ─────────────────────
MODEL_DIR = Path(__file__).parent / "models"

scaler_lda  = None
lda_model   = None
scaler_sup  = None
clf_model   = None
LD1_MIN     = 0.0
LD1_MAX     = 1.0
CORR_SIGN   = 1.0

@app.on_event("startup")
def load_models():
    global scaler_lda, lda_model, scaler_sup, clf_model, LD1_MIN, LD1_MAX, CORR_SIGN
    try:
        with open(MODEL_DIR / "scaler_lda.pkl",  "rb") as f: scaler_lda = pickle.load(f)
        with open(MODEL_DIR / "lda_model.pkl",   "rb") as f: lda_model  = pickle.load(f)
        with open(MODEL_DIR / "scaler_sup.pkl",  "rb") as f: scaler_sup = pickle.load(f)
        with open(MODEL_DIR / "clf_model.pkl",   "rb") as f: clf_model  = pickle.load(f)
        with open(MODEL_DIR / "ld1_minmax.pkl",  "rb") as f:
            meta      = pickle.load(f)
            LD1_MIN   = meta["ld1_min"]
            LD1_MAX   = meta["ld1_max"]
            CORR_SIGN = meta["corr_sign"]
        print("✅ Tous les modèles DSO1 sont chargés avec succès")
    except FileNotFoundError as e:
        print(f"⚠️  Modèles introuvables : {e}")
        print("   → Lance d'abord : python train_and_save.py")


# ─── Ordre EXACT des features (identique au notebook) ────────
RAW_FEATURES = [
    "credit_score", "debt_ratio", "cash_flow", "salary",
    "location_risk", "sector_risk", "guarantor_amount", "max_amount",
    "avg_cash_flow", "min_cash_flow", "max_cash_flow", "avg_debt_ratio",
    "cash_flow_stability", "total_rev", "total_exp",
    "family_burden", "guarantor_ratio", "expense_revenue_ratio",
    "net_repayment_capacity", "is_owner", "marital_enc", "number_of_children"
]


# ─── Schéma de la requête (envoyé par Spring Boot) ───────────
class ProjectFeatures(BaseModel):
    credit_score:            float
    debt_ratio:              float
    cash_flow:               float
    salary:                  float
    location_risk:           float
    sector_risk:             float
    guarantor_amount:        float
    max_amount:              float
    avg_cash_flow:           float
    min_cash_flow:           float
    max_cash_flow:           float
    avg_debt_ratio:          float
    cash_flow_stability:     float
    total_rev:               float
    total_exp:               float
    family_burden:           float
    guarantor_ratio:         float
    expense_revenue_ratio:   float
    net_repayment_capacity:  float
    is_owner:                float
    marital_enc:             float
    number_of_children:      float


# ─── Schéma de la réponse (reçu par Angular) ─────────────────
class RiskPrediction(BaseModel):
    risk_level:          str    # "LOW" | "MEDIUM" | "HIGH"
    computed_risk_score: float  # 0 – 100  (sortie LDA normalisée)
    probability_high:    float  # 0 – 1
    probability_low_med: float  # 0 – 1
    is_high_risk:        bool


# ─── Endpoint santé ─────────────────────────────────────────
@app.get("/health")
def health():
    loaded = all(m is not None for m in [scaler_lda, lda_model, scaler_sup, clf_model])
    return {"status": "ok" if loaded else "models_not_loaded", "models_loaded": loaded}


# ─── Endpoint principal de prédiction ───────────────────────
@app.post("/api/dso1/predict", response_model=RiskPrediction)
def predict_risk(features: ProjectFeatures):
    """
    Reçoit les variables financières d'un projet
    et retourne le niveau de risque prédit par le pipeline DSO1 :
      1. Calcul du Credit Risk Score via LDA  (Step 0 du notebook)
      2. Prédiction HIGH / LOW-MEDIUM via Logistic Regression
    """
    if any(m is None for m in [scaler_lda, lda_model, scaler_sup, clf_model]):
        raise HTTPException(
            status_code=503,
            detail="Modèles non chargés. Lance d'abord train_and_save.py"
        )

    # ── 1. Vecteur de features brutes (même ordre que RAW_FEATURES) ──
    x_raw = np.array([[getattr(features, f) for f in RAW_FEATURES]])

    # ── 2. Credit Risk Score via LDA (Step 0 du notebook) ────────────
    x_lda_scaled = scaler_lda.transform(x_raw)
    x_lda_proj   = lda_model.transform(x_lda_scaled)

    ld1_raw = x_lda_proj[0, 0]
    if CORR_SIGN < 0:
        ld1_raw = -ld1_raw

    computed_risk_score = float(
        np.clip(100 * (ld1_raw - LD1_MIN) / (LD1_MAX - LD1_MIN + 1e-9), 0, 100)
    )
    ld2_score = float(x_lda_proj[0, 1])

    # ── 3. Prédiction supervisée (Logistic Regression) ────────────────
    x_sup    = np.array([[computed_risk_score, ld2_score] + [getattr(features, f) for f in RAW_FEATURES]])
    x_sup_sc = scaler_sup.transform(x_sup)

    proba        = clf_model.predict_proba(x_sup_sc)[0]   # [P(0=low/med), P(1=high)]
    is_high_risk = bool(clf_model.predict(x_sup_sc)[0])
    prob_high    = float(proba[1])
    prob_low_med = float(proba[0])

    # ── 4. Mapping vers 3 classes via le score ────────────────────────
    if computed_risk_score >= 65:
        risk_level = "HIGH"
    elif computed_risk_score >= 35:
        risk_level = "MEDIUM"
    else:
        risk_level = "LOW"

    return RiskPrediction(
        risk_level          = risk_level,
        computed_risk_score = round(computed_risk_score, 2),
        probability_high    = round(prob_high, 4),
        probability_low_med = round(prob_low_med, 4),
        is_high_risk        = is_high_risk,
    )
# (garde tout ton code EXACTEMENT comme il est au-dessus)

import uvicorn

if __name__ == "__main__":
    uvicorn.run("main:app", host="127.0.0.1", port=8001, reload=True)

