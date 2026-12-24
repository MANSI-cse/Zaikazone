"""Recommendation and sentiment demo using synthetic data only."""
import re
from pathlib import Path

import matplotlib
import numpy as np
import pandas as pd

matplotlib.use("Agg")
import matplotlib.pyplot as plt


ROOT = Path(__file__).resolve().parents[1]
ITEMS = np.array(
    [
        "Masala dosa",
        "Chole bhature",
        "Veg momos",
        "Cold coffee",
        "Poha",
        "Paneer roll",
        "Samosa",
        "Lemon tea",
    ]
)
POSITIVE_WORDS = {"tasty", "fresh", "loved", "quick", "good", "great"}
NEGATIVE_WORDS = {"cold", "bland", "stale", "slow", "bad"}


def synthetic_orders():
    rng = np.random.default_rng(42)
    rows = []
    for user in range(80):
        taste = rng.dirichlet(np.full(len(ITEMS), 0.4))
        for sequence in range(12):
            hour = rng.choice(
                [9, 10, 12, 13, 14, 16, 17],
                p=[0.08, 0.07, 0.2, 0.3, 0.15, 0.1, 0.1],
            )
            rows.append((user, sequence, rng.choice(ITEMS, p=taste), hour))
    return pd.DataFrame(rows, columns=["user", "seq", "item", "hour"])


def recommend(train, user, k=3):
    """Rank dishes by the user's training history, with popularity as fallback."""
    popularity = train.item.value_counts()
    own = train.loc[train.user == user, "item"].value_counts()
    scores = own.add(popularity / popularity.sum(), fill_value=0)
    return scores.sort_values(ascending=False).head(k)


def sentiment(text):
    score, flip = 0, 1
    for word in re.findall(r"[a-z]+", text.lower()):
        if word == "not":
            flip = -1
            continue
        value = (word in POSITIVE_WORDS) - (word in NEGATIVE_WORDS)
        if value:
            score += value * flip
            flip = 1
    return "Positive" if score > 0 else "Negative" if score < 0 else "Neutral"


def save_chart(series, title, ylabel, filename):
    output_dir = ROOT / "screenshots"
    output_dir.mkdir(parents=True, exist_ok=True)
    ax = series.plot.bar(
        color="#C2410C", figsize=(8, 4.5), title=title + " (synthetic data)"
    )
    ax.set_ylabel(ylabel)
    ax.set_xlabel("")
    plt.tight_layout()
    plt.savefig(output_dir / filename, dpi=130)
    plt.close()


def main():
    datasets_dir = ROOT / "datasets"
    datasets_dir.mkdir(parents=True, exist_ok=True)
    orders = synthetic_orders()
    orders.to_csv(datasets_dir / "synthetic_orders.csv", index=False)

    train = orders[orders.seq < 11]
    test = orders[orders.seq == 11]
    hit_rate = np.mean(
        [row.item in recommend(train, row.user).index for row in test.itertuples()]
    )
    popularity = train.item.value_counts()
    baseline = test.item.isin(popularity.head(3).index).mean()

    save_chart(
        recommend(train, 0),
        "Top 3 recommendations for demo user 0",
        "Score",
        "recommendations.png",
    )
    save_chart(
        orders.hour.value_counts().sort_index(),
        "Pre-orders by hour of day",
        "Orders",
        "preorder_analytics.png",
    )

    reviews = [
        "The dosa was tasty and fresh",
        "Momos were cold and bland",
        "Loved the quick service",
        "Coffee was not good",
        "Poha is okay",
        "Great paneer roll",
        "Samosa was stale",
        "Tea was served at 4 pm",
    ]
    pd.Series(reviews, name="review").to_csv(
        datasets_dir / "synthetic_reviews.csv", index=False
    )
    labels = pd.Series([sentiment(review) for review in reviews])
    for review, label in zip(reviews, labels):
        print(label, "|", review)
    save_chart(
        labels.value_counts(),
        "Sentiment of 8 sample reviews",
        "Reviews",
        "review_sentiment.png",
    )
    print(f"hit@3 model={hit_rate:.3f} popularity={baseline:.3f}")


if __name__ == "__main__":
    main()
