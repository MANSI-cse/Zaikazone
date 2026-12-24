# ZaikaZone

An Android food pre-ordering starter project with small Python recommendation
and sentiment demos.

> **Status:** the Android sample menu and in-memory cart build as an Android
> app. The Python scripts and focused tests run locally. Firebase configuration
> and rules are present, but the app is not connected to Firebase; production
> ordering, authentication, and recommendation serving are not implemented.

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

The current scripts produce a synthetic recommendation hit@3 of 0.825
(popularity baseline 0.450) and next-dish accuracy of 0.362. These are not
comparable to the original reported figure.

The original project reported **87% prediction accuracy**. That figure has
**not been reproduced** by this repository and should not be treated as a
verified result.

Generated charts:

![Synthetic preorder analytics](ai-ml/screenshots/preorder_analytics.png)
![Synthetic review sentiment](ai-ml/screenshots/review_sentiment.png)
![Synthetic next-dish confusion matrix](ai-ml/screenshots/confusion_matrix.png)

## Android app

Requires JDK 17 and Android SDK Platform 35. From the repository root:

```bash
cd android
./gradlew assembleDebug
```

The debug APK is written to
`android/app/build/outputs/apk/debug/app-debug.apk`. Open `android/` in
Android Studio to run the sample app. The menu and cart are local sample data;
Firebase is not configured in the app.

## Firebase status

Firestore rules are in `backend/firebase/firestore.rules`. Signed-in users can
read the shared food catalog, while profile, order, review, and recommendation
documents are restricted to their owner. Admin-only catalog writes and
order-status updates use the `admin` custom claim. A trusted backend that
recalculates order totals and checks food availability is still needed before
real use.

## Validation

GitHub Actions runs the Python tests and demo scripts, and builds the Android
debug APK on pushes and pull requests.

See [LICENSE](LICENSE) for licensing terms.
