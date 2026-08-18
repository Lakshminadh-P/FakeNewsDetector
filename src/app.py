
from flask import Flask, request, jsonify
from flask_cors import CORS
import joblib
import numpy as np
import traceback

app = Flask(__name__)
CORS(app)

# === Configuration ===
# Use a fixed decision threshold of -0.3 (anything below = FAKE; ≥ -0.3 = REAL)
DECISION_THRESHOLD = -0.3

try:
    model = joblib.load('model/fake_news_model.pkl')
    vectorizer = joblib.load('model/tfidf_vectorizer.pkl')
    print("✅ Model loaded successfully!")
except Exception as e:
    print(f"❌ Model loading failed: {str(e)}")
    traceback.print_exc()

def sigmoid(x: float) -> float:
    """Standard sigmoid on |x| to get confidence in [0, 1)."""
    return 1.0 / (1.0 + np.exp(-abs(x)))

def calculate_confidence(raw_score: float) -> float:
    """
    Compute confidence as sigmoid(|raw_score|), then cap at 0.99 so we never return 100%.
    """
    try:
        conf = sigmoid(raw_score)
        # Cap at 0.99 (no full certainty)
        return round(min(conf, 0.99), 3)
    except Exception:
        return 0.5  # fallback if something goes wrong

@app.route("/predict", methods=["POST"])
def predict():
    try:
        if not request.is_json:
            return jsonify({"error": "Missing JSON in request"}), 400

        data = request.get_json()
        text = data.get("text", "").strip()
        if not text:
            return jsonify({"error": "Empty text field"}), 400

        # Transform input text to TF–IDF vector
        X = vectorizer.transform([text])
        raw_score = model.decision_function(X)[0]

        # Label according to threshold
        prediction = "FAKE" if raw_score < DECISION_THRESHOLD else "REAL"
        confidence = calculate_confidence(raw_score)

        # Debug logging for your console
        print(f"DEBUG: {text[:30]}... | Raw: {raw_score:.2f} → Pred: {prediction}, Conf: {confidence:.1%}")

        return jsonify({
            "label": prediction,
            "confidence": confidence
        })

    except Exception as e:
        print(f"\n🔥 Prediction error: {str(e)}")
        traceback.print_exc()
        return jsonify({"error": "Analysis failed. Please try again."}), 500

if __name__ == "__main__":
    # Run in debug mode on port 5000
    app.run(debug=True, port=5000)
