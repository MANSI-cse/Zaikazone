# Firestore schema

| Collection | Document ID | Fields |
|---|---|---|
| users | auth uid | name, phone |
| foods | food id | name, category, price (int, rupees), available (bool), description, imageUrl |
| orders | checkout request id | userId, items (foodId: quantity), total (server-calculated), status, createdAt |
| reviews | uid_foodId | userId, foodId, text |
| recommendations | auth uid | foodIds (list, ranked from recent order counts), reason, updatedAt |

Status values: PLACED, PREPARING, READY, COLLECTED, CANCELLED.
User profiles, orders, reviews, and recommendations are private to their owner;
the food catalog is shared with signed-in users. Admin-claim users can read
all orders and update only their status. Clients cannot create orders or write
recommendations; `submitOrder` and the order-created trigger write those
documents using the Admin SDK.

Order totals use current available food prices at submission time. The
recommendation trigger considers up to 100 most recent orders for that user
and includes only currently available foods.
