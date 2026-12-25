# Android app

This is the ZaikaZone Android Gradle project. Open this directory in Android
Studio, or build the debug APK from this directory:

```bash
./gradlew assembleDebug
```

Requires JDK 17 and Android SDK Platform 35.

**Status: in progress.** The app is a small Android starter implementation
with local cart behavior and Firebase integration. Without local Firebase
configuration, the app opens the sign-in screen and reports that Firebase is
not configured.

## Firebase setup

The app uses Firebase Phone Authentication, Cloud Firestore, and the
`submitOrder` callable Cloud Function. Copy
`firebase.properties.example` to `firebase.properties`, then fill in values
from **Firebase Console → Project settings → Your apps → Android app**:

```properties
apiKey=...
appId=...
projectId=...
```

`firebase.properties` and `app/google-services.json` are ignored by Git.
The app does not require `google-services.json`; the Gradle build writes the
three values into BuildConfig. Do not commit service-account JSON or secrets.

Manual Firebase Console steps:

1. Create or select a Firebase project and add an Android app whose package name
   is `com.zaikazone`.
2. Enable Authentication → Sign-in method → Phone. Register test phone numbers
   in the Firebase console if Play Integrity/reCAPTCHA restrictions prevent
   emulator or development testing.
3. Create a Firestore database. Deploy the Firebase Functions, rules, and
   indexes from `backend/firebase` as described in its README.
4. In Firestore, create `foods/{foodId}` documents with `name` (string),
   `category` (string), `price` (integer rupees), `available` (boolean), and
   optional `description` and `imageUrl`.
5. Add SHA-1/SHA-256 fingerprints in Project settings for debug builds if
   phone authentication requires it. Download APK details vary; test on a
   physical device or emulator with Google Play services.
6. Configure authorized domains are not required for native phone auth; for
   App Check or production, configure appropriate providers rather than
   disabling security rules.

The app currently provides:
- Phone OTP sign-in and sign-out.
- Live Firestore menu and live latest-order status.
- In-memory cart and server-priced order placement.
- Order-history recommendations saved to Firestore and displayed in the app.
- Admin-claim-only order status controls.

Admin status controls appear only for users with the Firebase Authentication
custom claim `admin: true`; only a trusted Admin SDK environment should assign
that claim. Production App Check configuration is not included.
