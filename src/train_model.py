import pandas as pd
from sklearn.model_selection import train_test_split
from sklearn.feature_extraction.text import TfidfVectorizer
from sklearn.linear_model import PassiveAggressiveClassifier
from sklearn.metrics import accuracy_score, confusion_matrix, classification_report
import joblib
import os

# Load the raw dataset where each line starts with 'fake' or 'real'
df = pd.read_csv("../news_dataset.csv", header=None, names=["raw"])

# Extract label and text from raw column
df["label"] = df["raw"].apply(lambda x: x.split(" ", 1)[0].upper())  # e.g., FAKE or REAL
df["text"] = df["raw"].apply(lambda x: x.split(" ", 1)[1])

# Keep only necessary columns
df = df[["text", "label"]]

# Vectorize text using TF-IDF
tfidf_vectorizer = TfidfVectorizer(stop_words='english', max_df=0.7)
X = tfidf_vectorizer.fit_transform(df["text"])
y = df["label"]

# Split data into training and test sets
X_train, X_test, y_train, y_test = train_test_split(X, y, test_size=0.2, random_state=42)

# Train PassiveAggressiveClassifier
model = PassiveAggressiveClassifier(max_iter=50)
model.fit(X_train, y_train)

# Evaluate the model
y_pred = model.predict(X_test)
print("Accuracy:", accuracy_score(y_test, y_pred))
print("Confusion Matrix:\n", confusion_matrix(y_test, y_pred))
print("Classification Report:\n", classification_report(y_test, y_pred))

# Save the trained model and vectorizer
os.makedirs("model", exist_ok=True)
joblib.dump(model, "model/fake_news_model.pkl")
joblib.dump(tfidf_vectorizer, "model/tfidf_vectorizer.pkl")

print("Model and vectorizer saved in 'model/' directory.")
