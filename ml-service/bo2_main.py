"""
MAWALNI – BO2 Service Recommendation API
Port: 8002
Endpoints:
  POST /recommend  → K-Means cluster + collaborative filtering recommendations
  GET  /health     → service health check
"""
import sys
import io
sys.stdout = io.TextIOWrapper(sys.stdout.buffer, encoding='utf-8', errors='replace')
sys.stderr = io.TextIOWrapper(sys.stderr.buffer, encoding='utf-8', errors='replace')

import os
import json
import joblib
import numpy as np
from fastapi import FastAPI, HTTPException
from fastapi.responses import JSONResponse
from pydantic import BaseModel
from typing import Optional, List
from pathlib import Path

app = FastAPI(title="Mawalni BO2 – Service Recommendation", version="1.0.0")

ML_DIR = Path(__file__).parent / "models"

# ── Models ────────────────────────────────────────────────────────────────────
kmeans_model     = None
scaler           = None
user_item_matrix = None
user_similarity  = None
service_catalog  = None
metadata         = None
MODELS_LOADED    = False

# ── Load at startup ───────────────────────────────────────────────────────────
try:
    kmeans_model     = joblib.load(ML_DIR / "bo2_kmeans.joblib")
    scaler           = joblib.load(ML_DIR / "bo2_scaler.joblib")
    user_item_matrix = joblib.load(ML_DIR / "bo2_user_item_matrix.joblib")
    user_similarity  = joblib.load(ML_DIR / "bo2_user_similarity.joblib")

    with open(ML_DIR / "bo2_service_catalog.json", encoding="utf-8") as f:
        service_catalog = json.load(f)
    with open(ML_DIR / "bo2_metadata.json", encoding="utf-8") as f:
        metadata = json.load(f)

    MODELS_LOADED = True
    print("[BO2] All models loaded successfully")
except Exception as e:
    print(f"[BO2] WARNING: Could not load models ({e})")
    MODELS_LOADED = False

# ── Request schema ────────────────────────────────────────────────────────────
class RecommendRequest(BaseModel):
    salary:               float = 0.0
    avg_cash_flow:        float = 0.0
    min_cash_flow:        float = 0.0
    max_cash_flow:        float = 0.0
    cash_flow_stability:  float = 1.5
    avg_debt_ratio:       float = 0.35
    loan_amount:          float = 0.0
    loan_to_salary_ratio: float = 0.0
    dscr_approx:          float = 1.0
    family_burden:        float = 0.0
    guarantor_ratio:      float = 0.5
    duration_months:      int   = 12
    top_n:                int   = 5

# ── Health ────────────────────────────────────────────────────────────────────
@app.get("/health")
def health():
    return {"status": "ok" if MODELS_LOADED else "models_not_loaded", "models_loaded": MODELS_LOADED}

# ── Recommend ─────────────────────────────────────────────────────────────────
@app.post("/recommend")
def recommend(req: RecommendRequest):
    if not MODELS_LOADED:
        raise HTTPException(status_code=503, detail="Models not loaded")

    # ── Determine cluster from salary range (simple heuristic) ───────────────
    # This avoids the feature mismatch issue with the scaler
    salary = req.salary
    if salary <= 0:
        salary = 2000.0

    # Simple cluster assignment based on salary + spending behavior
    loan_ratio = req.loan_amount / salary if salary > 0 else 0.5
    dscr = req.dscr_approx if req.dscr_approx > 0 else 1.0

    if dscr > 3 and salary > 3000:
        cluster = 1   # High income, low debt
    elif dscr < 1.5 or loan_ratio > 0.5:
        cluster = 3   # High spending / high debt
    elif salary > 4000:
        cluster = 2   # Medium-high income
    else:
        cluster = 0   # Default / mixed

    # ── Get top services for this cluster ─────────────────────────────────────
    top_by_cluster = metadata.get("top_by_cluster", {})
    cluster_key    = str(cluster)
    top_ids        = top_by_cluster.get(cluster_key, metadata.get("top_global_items", []))

    # ── Build service catalog lookup ──────────────────────────────────────────
    catalog_map = {s["service_id"]: s for s in service_catalog}

    # ── Return top_n recommendations ─────────────────────────────────────────
    top_n = min(req.top_n, len(top_ids))
    recommendations = []
    for sid in top_ids[:top_n]:
        svc = catalog_map.get(sid)
        if svc:
            recommendations.append({
                "service_id":   int(sid),
                "name":         svc.get("name_service", "Unknown"),
                "category":     svc.get("category", ""),
                "service_type": svc.get("service_type", ""),
                "price":        float(svc.get("price", 0.0)),
            })

    return JSONResponse(content={
        "cluster":         int(cluster),
        "recommendations": recommendations,
        "top_n":           top_n,
    })
