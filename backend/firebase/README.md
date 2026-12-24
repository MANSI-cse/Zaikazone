# Firebase configuration

Firestore rules, indexes, and emulator configuration live in this directory.
The Android app does not yet connect to Firebase. Firestore user profiles,
orders, reviews, and recommendations are restricted to their owning user;
authenticated users can read the shared food catalog, and only admins can
write catalog data.

The trusted server/Cloud Function that validates order totals and availability
is not implemented yet. See [database-schema.md](database-schema.md) for the
current schema and limitation.
