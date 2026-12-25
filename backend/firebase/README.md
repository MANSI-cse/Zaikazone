# Firebase configuration

Firestore rules, indexes, and emulator configuration live in this directory.
The Android app connects to Firebase when a local `android/firebase.properties`
file is present. Firestore user profiles, orders, reviews, and recommendations
are restricted to their owning user; authenticated users can read the shared
food catalog, and only admins can write catalog data or update order status.
The callable `submitOrder` function validates current food availability and
prices, calculates the total, and creates the order. An order-created function
uses that user's recent order history to save available food recommendations.
Both server functions use the Admin SDK; clients cannot create orders or write
recommendations directly.

## Test rules locally

Requires Node.js 20 or newer and Java for the Firebase emulators.

```bash
cd backend/firebase
npm install
npm test
npm run load-test
```

The load test sends 50 concurrent requests to the local emulators using a
test-only user and menu item. It runs the Functions emulator in debug mode
(one sequential worker) to avoid spawning 50 local runtimes. It prints the
measured request latency and execution mode; this is an emulator measurement,
not production Firebase latency.

## Deploy

Configure a Firebase project and deploy its functions, rules, and indexes:

```bash
firebase deploy --only functions,firestore:rules,firestore:indexes
```

Admin access depends on the Firebase Authentication custom claim `admin: true`.
Set this claim only from a trusted Admin SDK environment, then have the admin
sign in again or refresh their ID token. Never let a client set its own claim.
See [database-schema.md](database-schema.md) for stored fields and ownership.
