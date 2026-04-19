"""
FastAPI ML Microservice — Mawalni
Exposes endpoints:
  POST /recommend-plan     → BO3 XGBoost repayment plan recommendation
  POST /insurance-pricing  → BO4 Gradient Boosting premium rate prediction
  POST /extract-signature  → AI signature extraction (remove background, keep ink only)
"""

import os
import io
import json
import joblib
import numpy as np
from fastapi import FastAPI, HTTPException, UploadFile, File
from fastapi.responses import Response
from pydantic import BaseModel
from typing import Optional

# ── Paths ─────────────────────────────────────────────────────────────────────
ML_DIR = os.path.join(os.path.dirname(__file__), "models")

# ── Load models at startup ────────────────────────────────────────────────────
bo3_model   = joblib.load(os.path.join(ML_DIR, "bo3_model.joblib"))
bo3_encoder = joblib.load(os.path.join(ML_DIR, "bo3_label_encoder.joblib"))
with open(os.path.join(ML_DIR, "bo3_metadata.json")) as f:
    bo3_meta = json.load(f)

bo4_reg = joblib.load(os.path.join(ML_DIR, "bo4_regression_model.joblib"))
bo4_cls = joblib.load(os.path.join(ML_DIR, "bo4_classification_model.joblib"))
with open(os.path.join(ML_DIR, "bo4_metadata.json")) as f:
    bo4_meta = json.load(f)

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
        pct = round(max(1.0, prob * 100), 1)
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
    pred_rate = round(max(0.10, min(2.0, pred_rate)), 2)

    # Classification: risk quartile
    quartile = str(bo4_cls.predict(features)[0])
    if quartile not in QUARTILE_RATE:
        quartile = "Q3"

    monthly_premium = round(req.coverage_amount * pred_rate / 100.0, 2)
    annual_premium  = round(monthly_premium * 12, 2)

    return {
        "premiumRate":       pred_rate,
        "monthlyPremium":    monthly_premium,
        "annualPremium":     annual_premium,
        "riskLevel":         QUARTILE_RISK.get(quartile, "MEDIUM"),
        "riskQuartile":      quartile,
        "riskExplanation":   QUARTILE_EXPLANATION.get(quartile, "Standard risk profile"),
        "source":            "bo4-gradient-boosting",
    }


@app.get("/health")
def health():
    return {"status": "ok", "models": ["bo3_xgboost", "bo4_gradient_boosting"]}


# ── Signature Extraction ──────────────────────────────────────────────────────

@app.post("/extract-signature")
async def extract_signature(file: UploadFile = File(...)):
    """
    AI Signature Extraction Pipeline:
    1. Read uploaded image (any format)
    2. Convert to grayscale
    3. Adaptive thresholding to isolate dark ink strokes
    4. Morphological cleanup to remove noise
    5. Find bounding box of signature strokes and crop tightly
    6. Return PNG with transparent background — only black ink strokes
    """
    try:
        import cv2
        from PIL import Image
    except ImportError:
        raise HTTPException(status_code=500, detail="OpenCV/Pillow not installed")

    # Read image bytes
    data = await file.read()
    nparr = np.frombuffer(data, np.uint8)
    img_bgr = cv2.imdecode(nparr, cv2.IMREAD_COLOR)

    if img_bgr is None:
        raise HTTPException(status_code=400, detail="Cannot decode image")

    # ── Step 1: Convert to grayscale ─────────────────────────────────────────
    gray = cv2.cvtColor(img_bgr, cv2.COLOR_BGR2GRAY)

    # ── Step 2: Denoise slightly ──────────────────────────────────────────────
    gray = cv2.GaussianBlur(gray, (3, 3), 0)

    # ── Step 3: Adaptive threshold — isolates dark ink on any background ─────
    # ADAPTIVE_THRESH_GAUSSIAN_C handles uneven lighting (shadows, paper texture)
    binary = cv2.adaptiveThreshold(
        gray, 255,
        cv2.ADAPTIVE_THRESH_GAUSSIAN_C,
        cv2.THRESH_BINARY_INV,   # ink = white (255), background = black (0)
        blockSize=25,
        C=10
    )

    # ── Step 4: Morphological cleanup — remove tiny noise dots ───────────────
    kernel = cv2.getStructuringElement(cv2.MORPH_ELLIPSE, (2, 2))
    binary = cv2.morphologyEx(binary, cv2.MORPH_OPEN, kernel, iterations=1)

    # ── Step 5: Find bounding box of all ink pixels ───────────────────────────
    coords = cv2.findNonZero(binary)
    if coords is None:
        # No ink found — return transparent image
        out = Image.new("RGBA", (200, 80), (255, 255, 255, 0))
        buf = io.BytesIO()
        out.save(buf, format="PNG")
        return Response(content=buf.getvalue(), media_type="image/png")

    x, y, w, h = cv2.boundingRect(coords)

    # Add small padding around signature
    pad = 10
    x = max(0, x - pad)
    y = max(0, y - pad)
    w = min(img_bgr.shape[1] - x, w + 2 * pad)
    h = min(img_bgr.shape[0] - y, h + 2 * pad)

    # Crop binary mask to signature area
    binary_crop = binary[y:y+h, x:x+w]

    # ── Step 6: Build RGBA image — black ink on transparent background ────────
    # Alpha channel = binary mask (ink pixels are opaque, background transparent)
    rgba = np.zeros((h, w, 4), dtype=np.uint8)
    rgba[:, :, 0] = 0    # R = 0 (black ink)
    rgba[:, :, 1] = 0    # G = 0
    rgba[:, :, 2] = 0    # B = 0
    rgba[:, :, 3] = binary_crop  # Alpha = ink mask

    # Convert to PIL and save as PNG
    pil_img = Image.fromarray(rgba, mode="RGBA")

    # Optional: scale down if too large (max 400px wide for PDF embedding)
    max_w = 400
    if pil_img.width > max_w:
        ratio = max_w / pil_img.width
        new_h = int(pil_img.height * ratio)
        pil_img = pil_img.resize((max_w, new_h), Image.LANCZOS)

    buf = io.BytesIO()
    pil_img.save(buf, format="PNG", optimize=True)
    return Response(content=buf.getvalue(), media_type="image/png")
