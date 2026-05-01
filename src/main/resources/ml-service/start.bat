@echo off
echo ============================================
echo   Mawalni ML Service - FastAPI
echo ============================================

REM Aller dans le dossier du script
cd /d "%~dp0"

REM Creer le dossier models s'il n'existe pas
if not exist models mkdir models

REM Copier les fichiers bo2 depuis ../ml vers ./models
echo Copie des modeles BO2...
copy /Y "..\ml\bo2_kmeans.joblib"          "models\bo2_kmeans.joblib"
copy /Y "..\ml\bo2_scaler.joblib"          "models\bo2_scaler.joblib"
copy /Y "..\ml\bo2_user_item_matrix.joblib" "models\bo2_user_item_matrix.joblib"
copy /Y "..\ml\bo2_user_similarity.joblib"  "models\bo2_user_similarity.joblib"
copy /Y "..\ml\bo2_metadata.json"           "models\bo2_metadata.json"
copy /Y "..\ml\bo2_service_catalog.json"    "models\bo2_service_catalog.json"
copy /Y "..\ml\bo2_user_profiles.json"      "models\bo2_user_profiles.json"

echo Copie des modeles BO3...
copy /Y "..\ml\bo3_model.joblib"            "models\bo3_model.joblib"
copy /Y "..\ml\bo3_label_encoder.joblib"    "models\bo3_label_encoder.joblib"
copy /Y "..\ml\bo3_metadata.json"           "models\bo3_metadata.json"

echo Copie des modeles BO4...
copy /Y "..\ml\bo4_regression_model.joblib"   "models\bo4_regression_model.joblib"
copy /Y "..\ml\bo4_classification_model.joblib" "models\bo4_classification_model.joblib"
copy /Y "..\ml\bo4_metadata.json"             "models\bo4_metadata.json"

echo.
echo Installation des dependances Python...
pip install -r requirements.txt

echo.
echo Demarrage FastAPI sur http://localhost:8000
echo Docs disponibles sur http://localhost:8000/docs
echo.
uvicorn main:app --host 0.0.0.0 --port 8000 --reload
