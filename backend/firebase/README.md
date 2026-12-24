# Firebase configuration

Firestore rules, indexes, and emulator configuration live in this directory.
The Android app connects to Firebase when a local `android/firebase.properties`
file is present. Firestore user profiles, orders, reviews, and recommendations
are restricted to their owning user; authenticated users can read the shared
food catalog, and only admins can write catalog data.

The trusted server/Cloud Function that validates order totals and availability
is not implemented yet. See [database-schema.md](database-schema.md) for the
current schema and limitation.

## Test rules locally

Requires Node.js 20 or newer and Java for the Firebase emulator.

```bash
cd backend/firebase
npm install
npm test
```
