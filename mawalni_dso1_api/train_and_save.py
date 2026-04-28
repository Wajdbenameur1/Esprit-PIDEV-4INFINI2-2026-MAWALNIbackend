# ============================================================
#  MAWALNI – DSO1  |  train_and_save.py  (v3 - HYBRID SCORE)
#
#  PROBLÈME RÉSOLU :
#    La LDA seule peut donner score=0 même avec cash_flow=-100k
#    car elle combine toutes les features mathématiquement et
#    d'autres features (credit_score, salary...) peuvent compenser.
#
#  SOLUTION : Score hybride = 50% règles métier + 50% LDA
#    → Les règles métier garantissent que cash_flow négatif
#      et expenses > revenue TOUJOURS augmentent le score.
#    → La LDA ajoute les patterns complexes du dataset.
# ============================================================

import pandas as pd
import numpy as np
import pickle
import warnings
from pathlib import Path

from sklearn.preprocessing import StandardScaler
from sklearn.impute import SimpleImputer
from sklearn.discriminant_analysis import LinearDiscriminantAnalysis
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split
from sklearn.metrics import recall_score, roc_auc_score, classification_report

warnings.filterwarnings("ignore")

FILE      = "mawalni_dataset_EN.xlsx"
MODEL_DIR = Path(__file__).parent / "models"

RAW_FEATURES = [
    "credit_score", "debt_ratio", "cash_flow", "salary",
    "location_risk", "sector_risk", "guarantor_amount", "max_amount",
    "avg_cash_flow", "min_cash_flow", "max_cash_flow", "avg_debt_ratio",
    "cash_flow_stability", "total_rev", "total_exp",
    "family_burden", "guarantor_ratio", "expense_revenue_ratio",
    "net_repayment_capacity", "is_owner", "marital_enc", "number_of_children"
]

# Features protectrices : quand elles augmentent → risque diminue
# On les inverse avant LDA pour uniformiser l'espace
PROTECTIVE_FEATURES = [
    "credit_score", "cash_flow", "salary", "guarantor_amount", "max_amount",
    "avg_cash_flow", "min_cash_flow", "max_cash_flow", "cash_flow_stability",
    "total_rev", "guarantor_ratio", "net_repayment_capacity", "is_owner",
]

# Poids du score hybride
RULE_WEIGHT = 0.50
LDA_WEIGHT  = 0.50


# ════════════════════════════════════════════════════════════════
#  RULE-BASED SCORE  (0→100, 100 = risque maximal)
#  Logique métier EXPLICITE et déterministe.
#
#  Règle 1 : cash_flow négatif          → jusqu'à +25 pts
#  Règle 2 : expenses > revenue         → jusqu'à +20 pts
#  Règle 3 : debt_ratio > 0.3           → jusqu'à +15 pts
#  Règle 4 : credit_score < 500         → jusqu'à +15 pts
#  Règle 5 : net_repayment < 0          → +15 pts fixe
#  Règle 6 : expense_revenue_ratio > 0.8→ jusqu'à +10 pts
#  Total max = 100 pts
# ════════════════════════════════════════════════════════════════
def compute_rule_score(row: dict) -> float:
    score = 0.0

    cash_flow    = row.get("cash_flow",    0.0)
    avg_cf       = row.get("avg_cash_flow", 0.0)
    total_rev    = row.get("total_rev",    0.0)
    total_exp    = row.get("total_exp",    0.0)
    debt_ratio   = row.get("debt_ratio",   0.0)
    credit_score = row.get("credit_score", 500.0)
    net_repay    = row.get("net_repayment_capacity", 0.0)
    exp_ratio    = row.get("expense_revenue_ratio",  0.0)

    # avg_cash_flow est plus représentatif que la valeur brute
    effective_cf = avg_cf if avg_cf != 0.0 else cash_flow

    # ── Règle 1 : Cash flow négatif ──────────────────── max +25
    if effective_cf < 0:
        severity = min(abs(effective_cf) / (abs(total_rev) + 1), 1.0)
        score += 25 * (0.5 + 0.5 * severity)

    # ── Règle 2 : Dépenses > Revenus ─────────────────── max +20
    if total_exp > total_rev and total_rev > 0:
        overspend = min((total_exp - total_rev) / (total_rev + 1), 2.0)
        score += 20 * min(overspend / 2.0, 1.0)

    # ── Règle 3 : Debt ratio élevé ───────────────────── max +15
    if debt_ratio > 0.3:
        score += 15 * min((debt_ratio - 0.3) / 0.7, 1.0)

    # ── Règle 4 : Mauvais credit score ───────────────── max +15
    if credit_score < 500:
        score += 15 * (1 - credit_score / 500)

    # ── Règle 5 : Capacité de remboursement négative ─── +15 fixe
    if net_repay < 0:
        score += 15

    # ── Règle 6 : Ratio dépenses/revenus critique ────── max +10
    if exp_ratio > 0.8:
        score += 10 * min((exp_ratio - 0.8) / 1.2, 1.0)

    return float(np.clip(score, 0, 100))


def load(sheet: str) -> pd.DataFrame:
    return pd.read_excel(FILE, sheet_name=sheet, header=1, skiprows=[0])


def main():
    print("=" * 60)
    print("  MAWALNI DSO1 – Entraînement v3 (HYBRID SCORE)")
    print("=" * 60)

    # ── 1. Chargement ─────────────────────────────────────────
    print("\n📂 Chargement...")
    user            = load("user")
    project         = load("project")
    risk_assessment = load("risk_assessment")
    financial_snap  = load("financial_snapshot")
    expenses        = load("expenses")
    revenue         = load("revenue")

    # ── 2. Agrégations ────────────────────────────────────────
    print("🔧 Agrégations...")
    fs_agg = financial_snap.groupby("project_id").agg(
        avg_cash_flow  =("cash_flow", "mean"),
        min_cash_flow  =("cash_flow", "min"),
        max_cash_flow  =("cash_flow", "max"),
        std_cash_flow  =("cash_flow", "std"),
        avg_debt_ratio =("debt_ratio","mean"),
    ).reset_index()
    fs_agg["cash_flow_stability"] = np.where(
        fs_agg["avg_cash_flow"] != 0,
        fs_agg["avg_cash_flow"] / (fs_agg["std_cash_flow"].fillna(0) + 1), 0
    )
    rev_agg = revenue.groupby("project_id").agg(total_rev=("amount","sum")).reset_index()
    exp_agg = expenses.groupby("project_id").agg(total_exp=("amount","sum")).reset_index()

    # ── 3. Merge ──────────────────────────────────────────────
    df = project[["project_id","user_id","guarantor_amount","max_amount"]].copy()
    df = df.merge(risk_assessment[["project_id","risk_level","credit_score","debt_ratio",
                                   "cash_flow","salary","location_risk","sector_risk"]],
                  on="project_id", how="left")
    df = df.merge(user[["user_id","marital_status","housing_status","number_of_children"]],
                  on="user_id", how="left")
    df = df.merge(fs_agg,  on="project_id", how="left")
    df = df.merge(rev_agg, on="project_id", how="left")
    df = df.merge(exp_agg, on="project_id", how="left")

    # ── 4. Feature Engineering ────────────────────────────────
    print("⚙️  Feature Engineering...")
    mask = df["avg_cash_flow"].notna() & (df["avg_cash_flow"] != 0)
    df.loc[mask, "cash_flow"] = df.loc[mask, "avg_cash_flow"]

    df["family_burden"]          = df["number_of_children"] + \
                                   df["marital_status"].map({"MARRIED":1,"SINGLE":0,"DIVORCED":0}).fillna(0)
    df["guarantor_ratio"]        = df["guarantor_amount"] / (df["max_amount"] + 1)
    df["expense_revenue_ratio"]  = df["total_exp"] / (df["total_rev"] + 1)
    df["net_repayment_capacity"] = df["salary"] * (1 - df["debt_ratio"])
    df["is_owner"]               = (df["housing_status"] == "OWNER").astype(int)
    df["marital_enc"]            = df["marital_status"].map(
        {"MARRIED":1,"SINGLE":0,"DIVORCED":0}).fillna(0)

    # ── 5. Imputation ─────────────────────────────────────────
    print("🩹 Imputation...")
    df[RAW_FEATURES] = SimpleImputer(strategy="median").fit_transform(df[RAW_FEATURES])

    # ── 6. Target ─────────────────────────────────────────────
    df["target_binary"] = (df["risk_level"] == "HIGH").astype(int)
    risk_map3 = {"LOW":0,"MEDIUM":1,"HIGH":2}
    y_3class  = df["risk_level"].map(risk_map3).fillna(1).astype(int)

    print(f"\n   Dataset : {df.shape}")
    print(f"   Risques : {df['risk_level'].value_counts().to_dict()}")

    # ── 7. RULE-BASED SCORE ───────────────────────────────────
    print("\n📐 Rule-Based Score...")
    df["rule_score"] = df.apply(lambda r: compute_rule_score(r.to_dict()), axis=1)
    print(f"   Moyen LOW    : {df.loc[y_3class==0,'rule_score'].mean():.1f}")
    print(f"   Moyen MEDIUM : {df.loc[y_3class==1,'rule_score'].mean():.1f}")
    print(f"   Moyen HIGH   : {df.loc[y_3class==2,'rule_score'].mean():.1f}")
    r = np.corrcoef(df["rule_score"], y_3class)[0,1]
    print(f"   Corrélation rule_score↔risque : {r:+.3f}  {'✅' if r>0.3 else '⚠️'}")

    # ── 8. LDA SCORE ──────────────────────────────────────────
    print("\n🔬 LDA Score...")
    df_lda = df[RAW_FEATURES].copy()
    for f in PROTECTIVE_FEATURES:
        if f in df_lda.columns:
            df_lda[f] = -df_lda[f]

    scaler_lda   = StandardScaler()
    X_lda_scaled = scaler_lda.fit_transform(df_lda)
    lda_model    = LinearDiscriminantAnalysis(n_components=2)
    X_lda_proj   = lda_model.fit_transform(X_lda_scaled, y_3class)

    ld1_raw   = X_lda_proj[:, 0]
    corr_sign = float(np.corrcoef(ld1_raw, y_3class)[0, 1])
    if corr_sign < 0:
        ld1_raw = -ld1_raw

    ld1_min   = float(ld1_raw.min())
    ld1_max   = float(ld1_raw.max())
    lda_score = 100 * (ld1_raw - ld1_min) / (ld1_max - ld1_min)
    df["lda_score"] = lda_score
    df["LD2_score"] = X_lda_proj[:, 1]

    print(f"   Moyen LOW    : {lda_score[y_3class==0].mean():.1f}")
    print(f"   Moyen MEDIUM : {lda_score[y_3class==1].mean():.1f}")
    print(f"   Moyen HIGH   : {lda_score[y_3class==2].mean():.1f}")

    # ── 9. SCORE HYBRIDE ──────────────────────────────────────
    print(f"\n🔀 Score Hybride ({int(RULE_WEIGHT*100)}% règles + {int(LDA_WEIGHT*100)}% LDA)...")
    raw_hybrid = RULE_WEIGHT * df["rule_score"] + LDA_WEIGHT * df["lda_score"]
    s_min = float(raw_hybrid.min())
    s_max = float(raw_hybrid.max())
    df["computed_risk_score"] = 100 * (raw_hybrid - s_min) / (s_max - s_min)

    hybrid = df["computed_risk_score"].values
    print(f"   🎯 Moyen LOW    : {hybrid[y_3class==0].mean():.1f}  (attendu: ~15-30)")
    print(f"   🎯 Moyen MEDIUM : {hybrid[y_3class==1].mean():.1f}  (attendu: ~35-55)")
    print(f"   🎯 Moyen HIGH   : {hybrid[y_3class==2].mean():.1f}  (attendu: ~65-85)")

    # ── 10. Validation logique ────────────────────────────────
    print("\n✅ Validation sens logique sur computed_risk_score :")
    checks = [
        ("cash_flow",    True,  "cash_flow ↑  → score ↓"),
        ("total_rev",    True,  "revenue ↑    → score ↓"),
        ("total_exp",    False, "expenses ↑   → score ↑"),
        ("debt_ratio",   False, "debt ↑       → score ↑"),
        ("credit_score", True,  "credit ↑     → score ↓"),
    ]
    all_ok = True
    for feat, should_neg, label in checks:
        c = np.corrcoef(df[feat], df["computed_risk_score"])[0,1]
        ok = (c < 0) == should_neg
        all_ok = all_ok and ok
        print(f"   {label:32s} corr={c:+.3f}  {'✅' if ok else '❌ PROBLÈME'}")

    if not all_ok:
        print("\n   ⚠️  Certaines corrélations sont incorrectes.")
        print("      Vérifie PROTECTIVE_FEATURES et les règles métier.")

    # ── 11. Logistic Regression ───────────────────────────────
    print("\n🤖 Logistic Regression...")
    FEATURES_SUP = ["computed_risk_score","rule_score","lda_score","LD2_score"] + RAW_FEATURES
    X_sup = df[FEATURES_SUP].values
    y     = df["target_binary"].values

    X_train, X_test, y_train, y_test = train_test_split(
        X_sup, y, test_size=0.2, random_state=42, stratify=y)

    scaler_sup = StandardScaler()
    X_train_sc = scaler_sup.fit_transform(X_train)
    X_test_sc  = scaler_sup.transform(X_test)

    clf = LogisticRegression(max_iter=2000, random_state=42,
                             class_weight="balanced", C=1.0)
    clf.fit(X_train_sc, y_train)

    y_pred  = clf.predict(X_test_sc)
    y_proba = clf.predict_proba(X_test_sc)[:, 1]

    print(f"   Recall HIGH : {recall_score(y_test, y_pred, zero_division=0):.4f}")
    print(f"   ROC-AUC     : {roc_auc_score(y_test, y_proba):.4f}")
    print(classification_report(y_test, y_pred,
                                target_names=["Low/Med Risk","High Risk"]))

    # ── 12. Sauvegarde ────────────────────────────────────────
    MODEL_DIR.mkdir(exist_ok=True)
    with open(MODEL_DIR / "scaler_lda.pkl", "wb") as f: pickle.dump(scaler_lda, f)
    with open(MODEL_DIR / "lda_model.pkl",  "wb") as f: pickle.dump(lda_model,  f)
    with open(MODEL_DIR / "scaler_sup.pkl", "wb") as f: pickle.dump(scaler_sup, f)
    with open(MODEL_DIR / "clf_model.pkl",  "wb") as f: pickle.dump(clf,        f)
    with open(MODEL_DIR / "ld1_minmax.pkl", "wb") as f:
        pickle.dump({
            "ld1_min":             ld1_min,
            "ld1_max":             ld1_max,
            "corr_sign":           corr_sign,
            "hybrid_s_min":        s_min,
            "hybrid_s_max":        s_max,
            "rule_weight":         RULE_WEIGHT,
            "lda_weight":          LDA_WEIGHT,
            "protective_features": PROTECTIVE_FEATURES,
            "features_sup":        FEATURES_SUP,
        }, f)

    print(f"\n✅ Modèles sauvegardés dans {MODEL_DIR.resolve()}/")
    print("🚀 uvicorn main:app --host 0.0.0.0 --port 8001 --reload")


if __name__ == "__main__":
    main()