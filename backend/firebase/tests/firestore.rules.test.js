const { readFileSync } = require("node:fs");
const assert = require("node:assert/strict");
const test = require("node:test");
const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const {
  doc,
  getDoc,
  setDoc,
  updateDoc,
  serverTimestamp,
} = require("firebase/firestore");

const projectId = "demo-zaikazone";
let env;

test.before(async () => {
  env = await initializeTestEnvironment({
    projectId,
    firestore: {
      rules: readFileSync(new URL("../firestore.rules", `file://${__dirname}/`), "utf8"),
    },
  });
});

test.after(async () => env?.cleanup());

test("catalog requires authentication", async () => {
  const db = env.unauthenticatedContext().firestore();
  await assertFails(getDoc(doc(db, "foods", "dosa")));

  await env.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), "foods", "dosa"), {
      name: "Masala dosa",
      category: "South Indian",
      price: 70,
      available: true,
    });
  });

  const signedIn = env.authenticatedContext("u1", { phone_number: "+15551234567" }).firestore();
  await assertSucceeds(getDoc(doc(signedIn, "foods", "dosa")));
  await assertFails(setDoc(doc(signedIn, "foods", "new"), {
    name: "Momos", category: "Snacks", price: 60, available: true,
  }));
});

test("orders are private to the owner and clients cannot create orders", async () => {
  const alice = env.authenticatedContext("alice", { phone_number: "+15550000001" }).firestore();
  await assertFails(setDoc(doc(alice, "orders", "a1"), {
    userId: "alice", items: { dosa: 2 }, total: 1, status: "PLACED",
    createdAt: serverTimestamp(),
  }));

  await env.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), "orders", "a1"), {
      userId: "alice",
      items: { dosa: 2 },
      total: 140,
      status: "PLACED",
      createdAt: serverTimestamp(),
    });
  });
  await assertSucceeds(getDoc(doc(alice, "orders", "a1")));

  const bob = env.authenticatedContext("bob", { phone_number: "+15550000002" }).firestore();
  await assertFails(getDoc(doc(bob, "orders", "a1")));
  await assertFails(setDoc(doc(bob, "orders", "b1"), {
    userId: "alice",
    items: { dosa: 1 },
    total: 70,
    status: "PLACED",
    createdAt: serverTimestamp(),
  }));
});

test("only admins can update order status", async () => {
  await env.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), "orders", "status-test"), {
      userId: "alice",
      items: { dosa: 1 },
      total: 70,
      status: "PLACED",
      createdAt: serverTimestamp(),
    });
  });

  const owner = env.authenticatedContext("alice").firestore();
  await assertFails(updateDoc(doc(owner, "orders", "status-test"), { status: "CANCELLED" }));

  const admin = env.authenticatedContext("admin", { admin: true }).firestore();
  await assertSucceeds(updateDoc(doc(admin, "orders", "status-test"), { status: "PREPARING" }));
});
