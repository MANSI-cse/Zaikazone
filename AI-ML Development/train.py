"""Predict a user's next dish from past orders (SYNTHETIC data). Run demo.py first."""
from pathlib import Path
import joblib, pandas as pd, matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt
from sklearn.linear_model import LogisticRegression
from sklearn.metrics import accuracy_score, precision_recall_fscore_support, ConfusionMatrixDisplay

ROOT = Path(__file__).resolve().parents[1]
orders = pd.read_csv(ROOT/"datasets/synthetic_orders.csv").sort_values(["user","seq"])
items = sorted(orders.item.unique())

# Features use only the orders placed BEFORE the one being predicted
rows = []
for _, g in orders.groupby("user"):
    hist = []
    for r in g.itertuples():
        if hist:
            rows.append([hist.count(i)/len(hist) for i in items] + [r.hour, r.seq, r.item])
        hist.append(r.item)
data = pd.DataFrame(rows, columns=items + ["hour","seq","target"])
train, test = data[data.seq < 9], data[data.seq >= 9]
X = items + ["hour"]

model = LogisticRegression(max_iter=2000).fit(train[X], train.target)
pred = model.predict(test[X])
baseline = [train.target.mode()[0]] * len(test)
for name, p in [("Logistic regression", pred), ("Most popular dish", baseline)]:
    pr, rc, f1, _ = precision_recall_fscore_support(test.target, p, average="macro", zero_division=0)
    print(f"{name}: accuracy={accuracy_score(test.target,p):.3f} precision={pr:.3f} recall={rc:.3f} f1={f1:.3f}")
print("train", len(train), "test", len(test))

ConfusionMatrixDisplay.from_predictions(test.target, pred, labels=items, xticks_rotation=45, cmap="Oranges")
plt.title("Next-dish prediction (synthetic data)"); plt.tight_layout()
plt.savefig(ROOT/"screenshots/confusion_matrix.png", dpi=130)
path = ROOT/"models/next_dish.joblib"
joblib.dump(model, path)
assert (joblib.load(path).predict(test[X]) == pred).all()
