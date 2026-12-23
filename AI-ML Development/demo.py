"""Demo on SYNTHETIC data: recommendations, pre-order analytics, review sentiment."""
import re
from pathlib import Path
import numpy as np, pandas as pd, matplotlib
matplotlib.use("Agg")
import matplotlib.pyplot as plt

ROOT = Path(__file__).resolve().parents[1]
rng = np.random.default_rng(42)
items = np.array(["Masala dosa","Chole bhature","Veg momos","Cold coffee","Poha","Paneer roll","Samosa","Lemon tea"])

rows = []
for user in range(80):
    taste = rng.dirichlet(np.full(len(items), 0.4))
    for n in range(12):
        hour = rng.choice([9,10,12,13,14,16,17], p=[.08,.07,.2,.3,.15,.1,.1])
        rows.append((user, n, rng.choice(items, p=taste), hour))
orders = pd.DataFrame(rows, columns=["user","seq","item","hour"])
orders.to_csv(ROOT/"datasets/synthetic_orders.csv", index=False)

# Leave each user's last order out, then recommend 3 dishes
train, test = orders[orders.seq < 11], orders[orders.seq == 11]
popular = train.item.value_counts()
def recommend(user, k=3):
    own = train[train.user == user].item.value_counts()
    score = own.add(popular / popular.sum(), fill_value=0)  # popularity breaks ties, covers new users
    return score.sort_values(ascending=False).head(k)
hit = np.mean([r.item in recommend(r.user).index for r in test.itertuples()])
base = test.item.isin(popular.head(3).index).mean()

def save(series, title, ylabel, name):
    ax = series.plot.bar(color="#C2410C", figsize=(8,4.5), title=title + " (synthetic data)")
    ax.set_ylabel(ylabel); ax.set_xlabel("")
    plt.tight_layout(); plt.savefig(ROOT/"screenshots"/name, dpi=130); plt.close()

save(recommend(0), "Top 3 recommendations for demo user 0", "Score", "recommendations.png")
save(orders.hour.value_counts().sort_index(), "Pre-orders by hour of day", "Orders", "preorder_analytics.png")

reviews = ["The dosa was tasty and fresh","Momos were cold and bland","Loved the quick service",
  "Coffee was not good","Poha is okay","Great paneer roll","Samosa was stale","Tea was served at 4 pm"]
pd.Series(reviews, name="review").to_csv(ROOT/"datasets/synthetic_reviews.csv", index=False)
POS, NEG = {"tasty","fresh","loved","quick","good","great"}, {"cold","bland","stale","slow","bad"}
def sentiment(text):
    score, flip = 0, 1
    for w in re.findall(r"[a-z]+", text.lower()):
        if w == "not": flip = -1; continue
        v = (w in POS) - (w in NEG)
        if v: score += v*flip; flip = 1
    return "Positive" if score > 0 else "Negative" if score < 0 else "Neutral"
labels = pd.Series([sentiment(r) for r in reviews])
for r, l in zip(reviews, labels): print(l, "|", r)
# Cold coffee is a dish name; the sample reviews avoid that ambiguity
save(labels.value_counts(), "Sentiment of 8 sample reviews", "Reviews", "review_sentiment.png")
print(f"hit@3 model={hit:.3f} popularity={base:.3f}")
