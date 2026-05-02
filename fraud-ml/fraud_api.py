from fastapi import FastAPI
from pydantic import BaseModel
from fastapi.middleware.cors import CORSMiddleware
import joblib
import numpy as np

app = FastAPI(title="Mawalni Fraud Detection API")

app.add_middleware(
    CORSMiddleware,
    allow_origins=["*"],
    allow_methods=["*"],
    allow_headers=["*"],
)

scaler      = joblib.load('scaler.pkl')
pca         = joblib.load('pca.pkl')
fraud_model = joblib.load('fraud_model.pkl')

print("Modeles charges avec succes")

class TransactionInput(BaseModel):
    amount: float
    txn_hour: int
    txn_day: int
    card_status: str
    avg_amount: float
    is_high_risk: int
    risk_score: float

class FraudResponse(BaseModel):
    fraud_probability: float
    fraud_score: int
    label: str

@app.post("/predict", response_model=FraudResponse)
def predict(tx: TransactionInput):
    is_night     = 1 if (tx.txn_hour >= 23 or tx.txn_hour < 6) else 0
    is_blocked   = 1 if tx.card_status == 'BLOCKED' else 0
    is_expired   = 1 if tx.card_status == 'EXPIRED' else 0
    amount_ratio = tx.amount / tx.avg_amount if tx.avg_amount > 0 else 0

    row = [[
        tx.amount,
        tx.txn_hour,
        tx.txn_day,
        is_night,
        is_blocked,
        is_expired,
        tx.is_high_risk,
        amount_ratio,
        tx.risk_score
    ]]

    row_scaled = scaler.transform(row)
    row_pca    = pca.transform(row_scaled)
    proba      = fraud_model.predict_proba(row_pca)[0][1]

    fraud_score = int(proba * 100)

    if fraud_score >= 70:
        label = "FRAUD"
    elif fraud_score >= 40:
        label = "SUSPICIOUS"
    else:
        label = "NORMAL"

    return FraudResponse(
        fraud_probability=round(float(proba), 4),
        fraud_score=fraud_score,
        label=label
    )

@app.get("/health")
def health():
    return {"status": "ok", "model": "RandomForest DSO-C1"}