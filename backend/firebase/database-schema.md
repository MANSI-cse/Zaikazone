# Firestore schema

| Collection | Document ID | Fields |
|---|---|---|
| users | auth uid | name, phone |
| foods | food id | name, category, price (int, rupees), available (bool), description, imageUrl |
| orders | checkout request id | userId, items (foodId: quantity), total, status, createdAt |
| reviews | uid_foodId | userId, foodId, text |
| recommendations | auth uid | foodIds (list), reason, updatedAt |

Status values: PLACED, PREPARING, READY, COLLECTED, CANCELLED.
User profiles, orders, reviews, and recommendations are private to their owner;
the food catalog is shared with signed-in users.

## Known limitation
Rules check the shape of an order but cannot reliably total a variable list of items.
Before real use, a Cloud Function or server must recalculate `total` and check availability.
