# ============================================================
#  MAWALNI – DSO1 Risk Prediction  |  FastAPI  (v3 - HYBRID)
#  Fichier : mawalni_dso1_api/main.py
#
#  Score hybride = 50% règles métier + 50% LDA
#  Garantit :
#    cash_flow négatif   → score TOUJOURS élevé
#    expenses > revenue  → score TOUJOURS élevé
#    revenue augmente    → score TOUJOURS diminue
# ============================================================

from fastapi import FastAPI, HTTPException
from fastapi.middleware.cors import CORSMiddleware
from pydantic import BaseModel
import numpy as np
import pickle
from pathlib import Path
import uvicorn


app = FastAPI(title="MAWALNI DSO1 – Risk Prediction API", version="3.0.0")
app.add_middleware(CORSMiddleware, allow_origins=["*"],
                   allow_methods=["*"], allow_headers=["*"])

MODEL_DIR = Path(__file__).parent / "models"

# Modèles chargés au démarrage
scaler_lda          = None
lda_model           = None
scaler_sup          = None
clf_model           = None
LD1_MIN             = 0.0
LD1_MAX             = 1.0
CORR_SIGN           = 1.0
HYBRID_S_MIN        = 0.0
HYBRID_S_MAX        = 100.0
RULE_WEIGHT         = 0.50
LDA_WEIGHT          = 0.50
PROTECTIVE_FEATURES = []
FEATURES_SUP        = []

RAW_FEATURES = [
    "credit_score", "debt_ratio", "cash_flow", "salary",
    "location_risk", "sector_risk", "guarantor_amount", "max_amount",
    "avg_cash_flow", "min_cash_flow", "max_cash_flow", "avg_debt_ratio",
    "cash_flow_stability", "total_rev", "total_exp",
    "family_burden", "guarantor_ratio", "expense_revenue_ratio",
    "net_repayment_capacity", "is_owner", "marital_enc", "number_of_children"
]


@app.on_event("startup")
def load_models():
    global scaler_lda, lda_model, scaler_sup, clf_model
    global LD1_MIN, LD1_MAX, CORR_SIGN, HYBRID_S_MIN, HYBRID_S_MAX
    global RULE_WEIGHT, LDA_WEIGHT, PROTECTIVE_FEATURES, FEATURES_SUP
    try:
        with open(MODEL_DIR / "scaler_lda.pkl", "rb") as f: scaler_lda = pickle.load(f)
        with open(MODEL_DIR / "lda_model.pkl",  "rb") as f: lda_model  = pickle.load(f)
        with open(MODEL_DIR / "scaler_sup.pkl", "rb") as f: scaler_sup = pickle.load(f)
        with open(MODEL_DIR / "clf_model.pkl",  "rb") as f: clf_model  = pickle.load(f)
        with open(MODEL_DIR / "ld1_minmax.pkl", "rb") as f:
            meta = pickle.load(f)
            LD1_MIN             = meta["ld1_min"]
            LD1_MAX             = meta["ld1_max"]
            CORR_SIGN           = meta["corr_sign"]
            HYBRID_S_MIN        = meta.get("hybrid_s_min", 0.0)
            HYBRID_S_MAX        = meta.get("hybrid_s_max", 100.0)
            RULE_WEIGHT         = meta.get("rule_weight",  0.50)
            LDA_WEIGHT          = meta.get("lda_weight",   0.50)
            PROTECTIVE_FEATURES = meta.get("protective_features", [])
            FEATURES_SUP        = meta.get("features_sup", [])
        print("✅ Modèles DSO1 v3 chargés")
        print(f"   Hybrid : {int(RULE_WEIGHT*100)}% règles + {int(LDA_WEIGHT*100)}% LDA")
    except FileNotFoundError as e:
        print(f"⚠️  Modèles introuvables : {e}")
        print("   → python train_and_save.py")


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


class RiskPrediction(BaseModel):
    risk_level:          str
    computed_risk_score: float
    rule_score:          float   # score règles métier (debug)
    lda_score:           float   # score LDA (debug)
    probability_high:    float
    probability_low_med: float
    is_high_risk:        bool


@app.get("/health")
def health():
    loaded = all(m is not None for m in [scaler_lda, lda_model, scaler_sup, clf_model])
    return {"status": "ok" if loaded else "models_not_loaded",
            "models_loaded": loaded,
            "version": "3.0.0-hybrid"}


@app.post("/api/dso1/predict", response_model=RiskPrediction)
def predict_risk(features: ProjectFeatures):
    if any(m is None for m in [scaler_lda, lda_model, scaler_sup, clf_model]):
        raise HTTPException(status_code=503, detail="Modèles non chargés.")

    # ── 1. Dict des features brutes ───────────────────────────
    feat = {f: getattr(features, f) for f in RAW_FEATURES}

    # avg_cash_flow remplace cash_flow si disponible
    if features.avg_cash_flow != 0.0:
        feat["cash_flow"] = features.avg_cash_flow

    # ── 2. RULE-BASED SCORE ───────────────────────────────────
    effective_cf = feat["cash_flow"]
    total_rev    = feat["total_rev"]
    total_exp    = feat["total_exp"]
    debt_ratio   = feat["debt_ratio"]
    credit_score = feat["credit_score"]
    net_repay    = feat["net_repayment_capacity"]
    exp_ratio    = feat["expense_revenue_ratio"]

    rule_score = 0.0

    # Règle 1 : Cash flow négatif → max +25
    if effective_cf < 0:
        severity = min(abs(effective_cf) / (abs(total_rev) + 1), 1.0)
        rule_score += 25 * (0.5 + 0.5 * severity)

    # Règle 2 : Dépenses > Revenus → max +20
    if total_exp > total_rev and total_rev > 0:
        overspend = min((total_exp - total_rev) / (total_rev + 1), 2.0)
        rule_score += 20 * min(overspend / 2.0, 1.0)

    # Règle 3 : Debt ratio élevé → max +15
    if debt_ratio > 0.3:
        rule_score += 15 * min((debt_ratio - 0.3) / 0.7, 1.0)

    # Règle 4 : Mauvais credit score → max +15
    if credit_score < 500:
        rule_score += 15 * (1 - credit_score / 500)

    # Règle 5 : Capacité de remboursement négative → +15
    if net_repay < 0:
        rule_score += 15

    # Règle 6 : Ratio dépenses/revenus critique → max +10
    if exp_ratio > 0.8:
        rule_score += 10 * min((exp_ratio - 0.8) / 1.2, 1.0)

    rule_score = float(np.clip(rule_score, 0, 100))

    # ── 3. LDA SCORE ──────────────────────────────────────────
    # Inverser les features protectrices (même logique qu'entraînement)
    feat_lda = {}
    for f in RAW_FEATURES:
        v = feat[f]
        if f in PROTECTIVE_FEATURES:
            v = -v
        feat_lda[f] = v

    x_lda_raw    = np.array([[feat_lda[f] for f in RAW_FEATURES]])
    x_lda_scaled = scaler_lda.transform(x_lda_raw)
    x_lda_proj   = lda_model.transform(x_lda_scaled)

    ld1_raw = x_lda_proj[0, 0]
    if CORR_SIGN < 0:
        ld1_raw = -ld1_raw

    lda_score_raw = float(
        np.clip(100 * (ld1_raw - LD1_MIN) / (LD1_MAX - LD1_MIN + 1e-9), 0, 100)
    )
    ld2_score = float(x_lda_proj[0, 1])

    # ── 4. SCORE HYBRIDE ──────────────────────────────────────
    raw_hybrid = RULE_WEIGHT * rule_score + LDA_WEIGHT * lda_score_raw
    computed_risk_score = float(
        np.clip(
            100 * (raw_hybrid - HYBRID_S_MIN) / (HYBRID_S_MAX - HYBRID_S_MIN + 1e-9),
            0, 100
        )
    )

    # ── 5. Logistic Regression ────────────────────────────────
    # Construire le vecteur SUP dans le même ordre que l'entraînement
    raw_vals = [feat[f] for f in RAW_FEATURES]
    x_sup_vals = [computed_risk_score, rule_score, lda_score_raw, ld2_score] + raw_vals
    x_sup    = np.array([x_sup_vals])
    x_sup_sc = scaler_sup.transform(x_sup)

    proba        = clf_model.predict_proba(x_sup_sc)[0]
    is_high_risk = bool(clf_model.predict(x_sup_sc)[0])
    prob_high    = float(proba[1])
    prob_low_med = float(proba[0])

    # ── 6. Mapping 3 classes ──────────────────────────────────
    if computed_risk_score >= 65:
        risk_level = "HIGH"
    elif computed_risk_score >= 35:
        risk_level = "MEDIUM"
    else:
        risk_level = "LOW"

    return RiskPrediction(
        risk_level          = risk_level,
        computed_risk_score = round(computed_risk_score, 2),
        rule_score          = round(rule_score, 2),
        lda_score           = round(lda_score_raw, 2),
        probability_high    = round(prob_high, 4),
        probability_low_med = round(prob_low_med, 4),
        is_high_risk        = is_high_risk,
    )


if __name__ == "__main__":
    uvicorn.run("main:app", host="0.0.0.0", port=8001, reload=True)