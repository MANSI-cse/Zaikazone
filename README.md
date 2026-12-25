# ZaikaZone

![CI](https://github.com/MANSI-cse/Zaikazone/actions/workflows/ci.yml/badge.svg)

An Android food pre-ordering starter project with small Python recommendation
and sentiment demos.

> **Status:** This repository contains a working Android starter with Firebase
> Phone Authentication and Firestore menu/order flows when configured locally,
> plus local Python demos and emulator-tested Firestore rules. It is not a
> production food-ordering system. Payment processing, production App Check,
> deployment configuration, and real menu data are not included.
>
> **Data notice:** all datasets and review examples in this repository are
> synthetic. The reported demo metrics are not evidence of real-world accuracy.

## Repository layout

```text
android/             Android Gradle project
ai-ml/src/            Recommendation, sentiment, and training scripts
ai-ml/datasets/       Checked-in synthetic demo data
ai-ml/models/         Generated model output
ai-ml/screenshots/    Generated charts and existing image assets
ai-ml/tests/          Pytest coverage for recommendation and sentiment behavior
backend/firebase/     Firestore rules, indexes, and emulator configuration
LICENSE
```

## Python demo

Requires Python 3.11 or newer. From the repository root:

```bash
python -m venv .venv
source .venv/bin/activate       # Windows: .venv\Scripts\activate
python -m pip install -r ai-ml/requirements.txt
python ai-ml/src/demo.py
python ai-ml/src/train.py
python -m pytest ai-ml/tests
```

`demo.py` generates synthetic orders and review text, recommendation and
sentiment charts. `train.py` creates the confusion matrix and serialized model.
Both scripts create their output directories as needed. The dataset is
synthetic; generated metrics describe only this synthetic demo and are not
real-world measurements.

The current scripts produce these results on synthetic data only:

| Evaluation | Result |
| --- | ---: |
| Personalized recommendation hit@3 | 0.825 |
| Most-popular recommendation hit@3 baseline | 0.450 |
| Next-dish logistic regression accuracy | 0.362 |
| Next-dish logistic regression macro precision / recall / F1 | 0.357 / 0.343 / 0.333 |
| Next-dish most-popular accuracy baseline | 0.121 |
| Next-dish most-popular macro precision / recall / F1 baseline | 0.015 / 0.125 / 0.027 |
| Logistic-regression top-3 accuracy | 0.683 |
| Most-popular-dish top-3 accuracy baseline | 0.396 |

The next-dish evaluation uses 640 training examples and 240 later-sequence
test examples from 960 generated orders by 80 synthetic users. Review sentiment
is a small dictionary-and-negation heuristic demonstrated on eight synthetic
reviews; it has no labeled holdout set, so no sentiment accuracy is reported.
None of these figures measures real users, and the Python demos are not
integrated into the Android app. Android recommendations are separately
generated from the signed-in user's Firestore order history.

These values are not comparable to real-world accuracy or to the original
reported figure.

The original project reported **87% prediction accuracy**. That figure has
**not been reproduced** by this repository and should not be treated as a
verified result.

The synthetic next-dish result is low for several concrete reasons: the
demonstration has only 960 synthetic orders across eight dishes and no real
user behavior, the train/test split is sequence-based with limited per-user
history, and the logistic-regression model uses aggregate dish-history
features rather than a trained sequence model. Improvements would include
collecting and validating a larger real-world dataset, using a chronological
split and tuning/cross-validation, adding time, recency, meal, and context
features, and testing sequence or collaborative recommendation models. Real
user and item data would also require cold-start, privacy, and leakage checks.

Generated charts:

![Synthetic preorder analytics](ai-ml/screenshots/preorder_analytics.png)
![Synthetic review sentiment](ai-ml/screenshots/review_sentiment.png)
![Synthetic next-dish confusion matrix](ai-ml/screenshots/confusion_matrix.png)

## Android app

**Firebase-connected starter:** the Android app can sign in by phone OTP,
read `foods` from Firestore, keep an in-memory cart, place `orders`, and listen
for the latest order status. The app requires a local `android/firebase.properties`
file and is not usable against Firebase until the project/app is configured.

The app uses a trusted callable function to validate availability and calculate
order totals, shows recommendations generated from the signed-in user's recent
orders, and exposes status controls only to admin-claim users. Real menu/seed
data, payment processing, App Check, and notification delivery are not included.

Requires JDK 17 and Android SDK Platform 35. From the repository root:

```bash
cd android
./gradlew assembleDebug
```

## Web demo

A dependency-free local demo is available in [`demo/`](demo/). It includes
Dashboard, Orders, Menu, and About views with navigation. It uses clearly
marked sample data and is not an implementation of the Android app or a
production backend.

![ZaikaZone demo dashboard preview](demo/dashboard-preview.svg)

To view it:

```bash
python -m http.server 4173 --directory demo
```

Then open `http://localhost:4173`.

The debug APK is written to
`android/app/build/outputs/apk/debug/app-debug.apk`. Open `android/` in
Android Studio to run the app. A configured Firebase project and food catalog
are required for live menu and order data.

## Firebase status

Firestore rules are in `backend/firebase/firestore.rules`. Signed-in users can
read the shared food catalog, while profile, order, review, and recommendation
documents are restricted to their owner. The callable `submitOrder` Cloud
Function creates orders after server-side price and availability checks.
Admin-only catalog writes and order-status updates use the `admin` custom claim.
The order-created function stores recommendations based on real Firestore
order history.

Run them with:

```bash
cd backend/firebase
npm install
npm test
npm run load-test
```

The load test issues 50 concurrent orders against local emulators and reports
measured latency for that run (the Functions emulator is one sequential debug
worker); it is not a production performance claim. See
[backend/firebase/README.md](backend/firebase/README.md) for deploy and
admin-claim setup.


## Limitations

- The datasets are synthetic; demo metrics do not represent real-world
  performance.
- The Android app is unfinished and requires Firebase configuration; it is not
  a production-ready ordering app.

## Validation

GitHub Actions runs the Python tests and demo scripts, and builds the Android
debug APK on pushes and pull requests.

See [LICENSE](LICENSE) for licensing terms.
