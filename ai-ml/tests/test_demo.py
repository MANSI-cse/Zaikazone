import pandas as pd

from demo import recommend, sentiment


def test_recommendation_prefers_the_users_order_history():
    orders = pd.DataFrame(
        {
            "user": [1, 1, 1, 2, 2, 3],
            "item": ["Dosa", "Dosa", "Dosa", "Tea", "Tea", "Tea"],
        }
    )

    assert recommend(orders, user=1, k=1).index.tolist() == ["Dosa"]


def test_recommendation_falls_back_to_popularity_for_a_new_user():
    orders = pd.DataFrame(
        {"user": [1, 2, 3], "item": ["Dosa", "Tea", "Tea"]}
    )

    assert recommend(orders, user=99, k=1).index.tolist() == ["Tea"]


def test_sentiment_handles_positive_negative_and_negation():
    assert sentiment("Fresh and tasty") == "Positive"
    assert sentiment("Cold and bland") == "Negative"
    assert sentiment("Not good") == "Negative"
    assert sentiment("A meal") == "Neutral"
