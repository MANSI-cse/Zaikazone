const { initializeApp } = require("firebase-admin/app");
const { FieldValue, getFirestore } = require("firebase-admin/firestore");
const { onDocumentCreated } = require("firebase-functions/v2/firestore");
const { HttpsError, onCall } = require("firebase-functions/v2/https");

initializeApp();

const db = getFirestore();
const MAX_ITEMS = 50;
const MAX_QUANTITY = 10;
const RECOMMENDATION_LIMIT = 5;

function normalizeItems(items) {
  if (!items || typeof items !== "object" || Array.isArray(items)) {
    throw new HttpsError("invalid-argument", "Items must be a food-to-quantity map.");
  }

  const entries = Object.entries(items);
  if (entries.length === 0 || entries.length > MAX_ITEMS) {
    throw new HttpsError("invalid-argument", `Orders must contain 1 to ${MAX_ITEMS} foods.`);
  }

  for (const [foodId, quantity] of entries) {
    if (!foodId || foodId.length > 150 || !Number.isInteger(quantity)
        || quantity < 1 || quantity > MAX_QUANTITY) {
      throw new HttpsError("invalid-argument", "Each food must have a valid id and quantity.");
    }
  }
  return Object.fromEntries(entries.sort(([left], [right]) => left.localeCompare(right)));
}

function sameItems(left, right) {
  const leftEntries = Object.entries(left || {}).sort(([a], [b]) => a.localeCompare(b));
  const rightEntries = Object.entries(right).sort(([a], [b]) => a.localeCompare(b));
  return JSON.stringify(leftEntries) === JSON.stringify(rightEntries);
}

exports.submitOrder = onCall(async (request) => {
  if (!request.auth) {
    throw new HttpsError("unauthenticated", "Sign in before placing an order.");
  }

  const data = request.data;
  if (!data || typeof data !== "object"
      || Object.keys(data).some((key) => !["orderId", "items"].includes(key))
      || typeof data.orderId !== "string"
      || !/^[A-Za-z0-9_-]{1,128}$/.test(data.orderId)) {
    throw new HttpsError("invalid-argument", "A valid order id and item map are required.");
  }

  const items = normalizeItems(data.items);
  const orderRef = db.collection("orders").doc(data.orderId);
  const foodRefs = Object.keys(items).map((foodId) => db.collection("foods").doc(foodId));
  const total = await db.runTransaction(async (transaction) => {
    const current = await transaction.get(orderRef);
    if (current.exists) {
      const order = current.data();
      if (order.userId === request.auth.uid && sameItems(order.items, items)) return order.total;
      throw new HttpsError("already-exists", "This order id is already in use.");
    }

    const foodDocs = await Promise.all(foodRefs.map((foodRef) => transaction.get(foodRef)));
    let orderTotal = 0;
    for (let index = 0; index < foodDocs.length; index += 1) {
      const food = foodDocs[index].data();
      if (!food || food.available !== true || !Number.isSafeInteger(food.price) || food.price <= 0) {
        throw new HttpsError("failed-precondition", "One or more foods are unavailable.");
      }
      orderTotal += food.price * items[foodDocs[index].id];
      if (!Number.isSafeInteger(orderTotal)) {
        throw new HttpsError("failed-precondition", "The order total is outside the supported range.");
      }
    }

    transaction.create(orderRef, {
      userId: request.auth.uid,
      items,
      total: orderTotal,
      status: "PLACED",
      createdAt: FieldValue.serverTimestamp(),
    });
    return orderTotal;
  });

  return { orderId: orderRef.id, total };
});

exports.updateRecommendations = onDocumentCreated("orders/{orderId}", async (event) => {
  const order = event.data.data();
  if (typeof order.userId !== "string" || !order.items || typeof order.items !== "object") {
    throw new Error(`Order ${event.params.orderId} is missing recommendation source fields.`);
  }

  const orders = await db.collection("orders")
    .where("userId", "==", order.userId)
    .orderBy("createdAt", "desc")
    .limit(100)
    .get();
  const counts = new Map();
  for (const userOrder of orders.docs) {
    for (const [foodId, quantity] of Object.entries(userOrder.get("items") || {})) {
      counts.set(foodId, (counts.get(foodId) || 0) + quantity);
    }
  }

  const availableFoods = await db.collection("foods").where("available", "==", true).get();
  const foodIds = availableFoods.docs
    .filter((food) => counts.has(food.id))
    .sort((left, right) =>
      counts.get(right.id) - counts.get(left.id) || left.id.localeCompare(right.id))
    .slice(0, RECOMMENDATION_LIMIT)
    .map((food) => food.id);

  await db.collection("recommendations").doc(order.userId).set({
    foodIds,
    reason: "Based on your order history",
    updatedAt: FieldValue.serverTimestamp(),
  });
});
