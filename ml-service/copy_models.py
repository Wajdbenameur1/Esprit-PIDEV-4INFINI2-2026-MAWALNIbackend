"""
Copies model files from Spring Boot resources/ml/ into ml-service/models/
Run once before starting the FastAPI server.
"""
import shutil, os

SRC = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "ml")
DST = os.path.join(os.path.dirname(__file__), "models")
os.makedirs(DST, exist_ok=True)

files = [
    "bo3_model.joblib",
    "bo3_label_encoder.joblib",
    "bo3_metadata.json",
    "bo4_regression_model.joblib",
    "bo4_classification_model.joblib",
    "bo4_metadata.json",
]
for f in files:
    src_path = os.path.join(SRC, f)
    dst_path = os.path.join(DST, f)
    if os.path.exists(src_path):
        shutil.copy2(src_path, dst_path)
        print(f"Copied: {f}")
    else:
        print(f"WARNING: {f} not found in {SRC}")

print("Done.")
