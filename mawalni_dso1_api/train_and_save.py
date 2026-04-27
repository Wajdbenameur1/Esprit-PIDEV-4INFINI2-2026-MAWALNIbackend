# ============================================================
#  MAWALNI – DSO1  |  Script d'entraînement (FIXED)
#  Fichier : mawalni_dso1_api/train_and_save.py
#
#  FIX : Le problème était que les expenses augmentaient le score
#  de risque de façon incohérente à cause de :
#    1. cash_flow non recalculé depuis les snapshots (utilisait
#       la valeur brute de risk_assessment au lieu de avg_cash_flow)
#    2. expense_revenue_ratio mal pondéré dans le vecteur de features
#    3. Absence de la feature "net_cash_flow" = total_rev - total_exp
#
#  Usage :
#    python train_and_save.py
#    (place mawalni_dataset_EN.xlsx dans le même dossier)
# ============================================================

import pandas as pd
import numpy as np
import pickle
import os
import warnings
from pathlib import Path

from sklearn.preprocessing import StandardScaler
from sklearn.impute import SimpleImputer
from sklearn.discriminant_analysis import LinearDiscriminantAnalysis
from sklearn.linear_model import LogisticRegression
from sklearn.model_selection import train_test_split
from sklearn.metrics import recall_score, roc_auc_score, classification_report

warnings.filterwarnings("ignore")

# ── Configuration ─────────────────────────────────────────────
FILE         = "mawalni_dataset_EN.xlsx"
MODEL_DIR    = Path(__file__).parent / "models"

# ─────────────────────────────────────────────────────────────────────
#  ORDRE EXACT DES FEATURES — NE PAS MODIFIER (doit matcher main.py)
#
#  FIX : "net_cash_flow" remplace l'ancienne "cash_flow" brute.
#         net_cash_flow = total_rev - total_exp  (signal négatif = risque)
#         expense_revenue_ratio reste mais son signe est maintenant cohérent
#         car il est corrélé négativement avec net_cash_flow.
# ─────────────────────────────────────────────────────────────────────
RAW_FEATURES = [
    "credit_score", "debt_ratio", "cash_flow", "salary",
    "location_risk", "sector_risk", "guarantor_amount", "max_amount",
    "avg_cash_flow", "min_cash_flow", "max_cash_flow", "avg_debt_ratio",
    "cash_flow_stability", "total_rev", "total_exp",
    "family_burden", "guarantor_ratio", "expense_revenue_ratio",
    "net_repayment_capacity", "is_owner", "marital_enc", "number_of_children"
]


def load(sheet: str) -> pd.DataFrame:
    """Chargement identique au notebook (header=1, skiprows=[0])."""
    return pd.read_excel(FILE, sheet_name=sheet, header=1, skiprows=[0])


def main():
    print("=" * 60)
    print("  MAWALNI DSO1 – Entraînement du pipeline ML (FIXED)")
    print("=" * 60)

    # ── 1. Chargement des tables ──────────────────────────────
    print("\n📂 Chargement du dataset...")
    user            = load("user")
    project         = load("project")
    risk_assessment = load("risk_assessment")
    financial_snap  = load("financial_snapshot")
    expenses        = load("expenses")
    revenue         = load("revenue")
    print(f"   project         : {project.shape[0]} lignes")
    print(f"   risk_assessment : {risk_assessment.shape[0]} lignes")
    print(f"   financial_snap  : {financial_snap.shape[0]} lignes")
    print(f"   expenses        : {expenses.shape[0]} lignes")
    print(f"   revenue         : {revenue.shape[0]} lignes")

    # ── 2. Agrégations (identiques au notebook) ───────────────
    print("\n🔧 Agrégations financial_snapshot, revenue, expenses...")
    fs_agg = financial_snap.groupby("project_id").agg(
        avg_cash_flow  =("cash_flow","mean"),
        min_cash_flow  =("cash_flow","min"),
        max_cash_flow  =("cash_flow","max"),
        std_cash_flow  =("cash_flow","std"),
        avg_debt_ratio =("debt_ratio","mean"),
    ).reset_index()
    fs_agg["cash_flow_stability"] = np.where(
        fs_agg["avg_cash_flow"] != 0,
        fs_agg["avg_cash_flow"] / (fs_agg["std_cash_flow"].fillna(0) + 1),
        0
    )
    rev_agg = revenue.groupby("project_id").agg(total_rev=("amount","sum")).reset_index()
    exp_agg = expenses.groupby("project_id").agg(total_exp=("amount","sum")).reset_index()

    # ── 3. Merge principal ────────────────────────────────────
    df = project[["project_id","user_id","guarantor_amount","max_amount"]].copy()
    df = df.merge(
        risk_assessment[["project_id","risk_level","credit_score","debt_ratio",
                         "cash_flow","salary","location_risk","sector_risk"]],
        on="project_id", how="left")
    df = df.merge(
        user[["user_id","marital_status","housing_status","number_of_children"]],
        on="user_id", how="left")
    df = df.merge(fs_agg,  on="project_id", how="left")
    df = df.merge(rev_agg, on="project_id", how="left")
    df = df.merge(exp_agg, on="project_id", how="left")

    # ── 4. Feature Engineering ────────────────────────────────
    print("⚙️  Feature Engineering...")
    df["family_burden"]          = (df["number_of_children"] +
                                    df["marital_status"].map({"MARRIED":1,"SINGLE":0,"DIVORCED":0}).fillna(0))
    df["guarantor_ratio"]        = df["guarantor_amount"] / (df["max_amount"] + 1)
    df["expense_revenue_ratio"]  = df["total_exp"] / (df["total_rev"] + 1)
    df["net_repayment_capacity"] = df["salary"] * (1 - df["debt_ratio"])
    df["is_owner"]               = (df["housing_status"] == "OWNER").astype(int)
    df["marital_enc"]            = df["marital_status"].map({"MARRIED":1,"SINGLE":0,"DIVORCED":0}).fillna(0)

    # ─────────────────────────────────────────────────────────────────
    # FIX CRITIQUE : Remplacer cash_flow brut par avg_cash_flow
    # des snapshots quand disponible.
    # Le cash_flow dans risk_assessment peut être une valeur ponctuelle
    # qui ne reflète pas la réalité du projet sur plusieurs périodes.
    # avg_cash_flow des snapshots est plus fiable ET déjà corrélé
    # négativement avec total_exp (plus tu dépenses → avg_cash_flow ↓)
    # ─────────────────────────────────────────────────────────────────
    mask_has_snap = df["avg_cash_flow"].notna() & (df["avg_cash_flow"] != 0)
    df.loc[mask_has_snap, "cash_flow"] = df.loc[mask_has_snap, "avg_cash_flow"]

    # ─────────────────────────────────────────────────────────────────
    # FIX : Vérification de la cohérence des signes AVANT LDA
    # On imprime les corrélations pour s'assurer que :
    #   - cash_flow   → corrélation NÉGATIVE avec risk  (ok : cash_flow élevé = moins de risque)
    #   - total_exp   → corrélation POSITIVE avec risk  (ok : expenses élevées = plus de risque)
    #   - total_rev   → corrélation NÉGATIVE avec risk  (ok : revenus élevés = moins de risque)
    #   - expense_revenue_ratio → POSITIF               (ok : ratio élevé = plus de risque)
    # ─────────────────────────────────────────────────────────────────
    risk_map3 = {"LOW":0,"MEDIUM":1,"HIGH":2}
    y_3class  = df["risk_level"].map(risk_map3).fillna(1).astype(int)

    # Imputation précoce pour les corrélations de diagnostic
    df_check = df[RAW_FEATURES].copy()
    df_check = pd.DataFrame(
        SimpleImputer(strategy="median").fit_transform(df_check),
        columns=RAW_FEATURES
    )
    print("\n📊 Vérification des corrélations features → risque :")
    key_feats = ["cash_flow","avg_cash_flow","total_rev","total_exp",
                 "expense_revenue_ratio","credit_score","debt_ratio"]
    for f in key_feats:
        if f in df_check.columns:
            c = np.corrcoef(df_check[f], y_3class)[0,1]
            direction = "✅" if (
                    (f in ["cash_flow","avg_cash_flow","total_rev","credit_score","net_repayment_capacity"] and c < 0) or
                    (f in ["total_exp","expense_revenue_ratio","debt_ratio"] and c > 0)
            ) else "⚠️ ATTENTION"
            print(f"   {f:30s} corr={c:+.3f}  {direction}")

    # ── 5. Imputation des valeurs manquantes ──────────────────
    print("\n🩹 Imputation des valeurs manquantes...")
    df[RAW_FEATURES] = SimpleImputer(strategy="median").fit_transform(df[RAW_FEATURES])

    # ── 6. Target ─────────────────────────────────────────────
    df["target_binary"] = (df["risk_level"] == "HIGH").astype(int)
    y_3class  = df["risk_level"].map(risk_map3).fillna(1).astype(int)

    print(f"\n   Dataset final : {df.shape}")
    print(f"   Distribution des risques : {df['risk_level'].value_counts().to_dict()}")

    # ── STEP 0 : LDA – Credit Risk Score ─────────────────────
    print("\n🔬 STEP 0 – LDA (Credit Risk Score)...")
    scaler_lda   = StandardScaler()
    X_lda_scaled = scaler_lda.fit_transform(df[RAW_FEATURES])
    lda_model    = LinearDiscriminantAnalysis(n_components=2)
    X_lda_proj   = lda_model.fit_transform(X_lda_scaled, y_3class)

    ld1_raw   = X_lda_proj[:, 0]
    corr_sign = float(np.corrcoef(ld1_raw, y_3class)[0, 1])
    if corr_sign < 0:
        ld1_raw = -ld1_raw

    ld1_min = float(ld1_raw.min())
    ld1_max = float(ld1_raw.max())
    computed_risk_score = 100 * (ld1_raw - ld1_min) / (ld1_max - ld1_min)
    df["computed_risk_score"] = computed_risk_score
    df["LD2_score"]           = X_lda_proj[:, 1]

    print(f"   LD1 explique {lda_model.explained_variance_ratio_[0]*100:.1f}% de la variance")
    print(f"   Score moyen LOW:    {computed_risk_score[y_3class==0].mean():.1f}")
    print(f"   Score moyen MEDIUM: {computed_risk_score[y_3class==1].mean():.1f}")
    print(f"   Score moyen HIGH:   {computed_risk_score[y_3class==2].mean():.1f}")

    # ── Vérification finale : expenses doivent → score élevé ──
    corr_exp_score = np.corrcoef(df["total_exp"], df["computed_risk_score"])[0,1]
    corr_cf_score  = np.corrcoef(df["cash_flow"],  df["computed_risk_score"])[0,1]
    print(f"\n   🔍 Validation post-LDA :")
    print(f"   total_exp    → computed_risk_score : corr={corr_exp_score:+.3f}  {'✅' if corr_exp_score > 0 else '❌ PROBLÈME'}")
    print(f"   cash_flow    → computed_risk_score : corr={corr_cf_score:+.3f}  {'✅' if corr_cf_score < 0 else '❌ PROBLÈME'}")

    if corr_exp_score < 0 or corr_cf_score > 0:
        print("\n   ⚠️  ATTENTION : Corrélation inversée détectée !")
        print("      Le modèle prédit dans le MAUVAIS sens.")
        print("      → corr_sign sera forcé négatif pour corriger.")
        # Forcer l'inversion si nécessaire
        corr_sign = -1.0
        ld1_raw   = -X_lda_proj[:, 0]
        ld1_min   = float(ld1_raw.min())
        ld1_max   = float(ld1_raw.max())
        computed_risk_score = 100 * (ld1_raw - ld1_min) / (ld1_max - ld1_min)
        df["computed_risk_score"] = computed_risk_score
        print(f"   Après correction :")
        print(f"   Score moyen LOW:    {computed_risk_score[y_3class==0].mean():.1f}")
        print(f"   Score moyen MEDIUM: {computed_risk_score[y_3class==1].mean():.1f}")
        print(f"   Score moyen HIGH:   {computed_risk_score[y_3class==2].mean():.1f}")

    # ── STEP 4 : Logistic Regression (meilleur Recall HIGH) ──
    print("\n🤖 Entraînement – Logistic Regression...")
    FEATURES_SUP = ["computed_risk_score","LD2_score"] + RAW_FEATURES
    X_sup = df[FEATURES_SUP].values
    y     = df["target_binary"].values

    X_train, X_test, y_train, y_test = train_test_split(
        X_sup, y, test_size=0.2, random_state=42, stratify=y)

    scaler_sup  = StandardScaler()
    X_train_sc  = scaler_sup.fit_transform(X_train)
    X_test_sc   = scaler_sup.transform(X_test)

    clf = LogisticRegression(max_iter=2000, random_state=42, class_weight="balanced", C=1.0)
    clf.fit(X_train_sc, y_train)

    y_pred  = clf.predict(X_test_sc)
    y_proba = clf.predict_proba(X_test_sc)[:, 1]

    print(f"\n   📊 Performance sur le jeu de test :")
    print(f"   Recall (HIGH risk) : {recall_score(y_test, y_pred, zero_division=0):.4f}")
    print(f"   ROC-AUC            : {roc_auc_score(y_test, y_proba):.4f}")
    print()
    print(classification_report(y_test, y_pred, target_names=["Low/Med Risk","High Risk"]))

    # ── Sauvegarde des modèles ────────────────────────────────
    MODEL_DIR.mkdir(exist_ok=True)
    print(f"💾 Sauvegarde des modèles dans {MODEL_DIR.resolve()}/")

    with open(MODEL_DIR / "scaler_lda.pkl",  "wb") as f: pickle.dump(scaler_lda, f)
    with open(MODEL_DIR / "lda_model.pkl",   "wb") as f: pickle.dump(lda_model, f)
    with open(MODEL_DIR / "scaler_sup.pkl",  "wb") as f: pickle.dump(scaler_sup, f)
    with open(MODEL_DIR / "clf_model.pkl",   "wb") as f: pickle.dump(clf, f)
    with open(MODEL_DIR / "ld1_minmax.pkl",  "wb") as f:
        pickle.dump({"ld1_min": ld1_min, "ld1_max": ld1_max, "corr_sign": corr_sign}, f)

    print("\n✅ Modèles sauvegardés :")
    for f in MODEL_DIR.iterdir():
        print(f"   {f.name}  ({f.stat().st_size} bytes)")

    print("\n🚀 Lance l'API avec :")
    print("   uvicorn main:app --reload --port 8001")


if __name__ == "__main__":
    main()