const { initializeApp, getApps } = require("firebase-admin/app");
const { getAuth } = require("firebase-admin/auth");
const { getFirestore } = require("firebase-admin/firestore");
const { performance } = require("node:perf_hooks");
const { randomUUID } = require("node:crypto");

const CONCURRENCY = 50;
const projectId = process.env.GCLOUD_PROJECT || "demo-zaikazone";
const authHost = process.env.FIREBASE_AUTH_EMULATOR_HOST;
const firestoreHost = process.env.FIRESTORE_EMULATOR_HOST;

if (!projectId.startsWith("demo-") || !authHost || !firestoreHost) {
  throw new Error("Load test must run against the local Firebase Auth and Firestore emulators.");
}

if (getApps().length === 0) initializeApp({ projectId });
const db = getFirestore();

function emulatorUrl(host, path) {
  const base = host.startsWith("http://") ? host : `http://${host}`;
  return `${base}${path}`;
}

async function createEmulatorUser() {
  const response = await fetch(emulatorUrl(
    authHost,
    "/identitytoolkit.googleapis.com/v1/accounts:signUp?key=fake-api-key",
  ), {
    method: "POST",
    headers: { "Content-Type": "application/json" },
    body: JSON.stringify({
      email: `load-test-${randomUUID()}@example.test`,
      password: `Load-${randomUUID()}-123`,
      returnSecureToken: true,
    }),
  });
  const body = await response.json();
  if (!response.ok || typeof body.idToken !== "string") {
    throw new Error(`Could not create emulator test user: ${JSON.stringify(body)}`);
  }
  return body.idToken;
}

async function submitOrder(idToken, orderId) {
  const startedAt = performance.now();
  const response = await fetch(
    `http://127.0.0.1:5001/${projectId}/us-central1/submitOrder`,
    {
      method: "POST",
      headers: {
        Authorization: `Bearer ${idToken}`,
        "Content-Type": "application/json",
      },
      body: JSON.stringify({
        data: { orderId, items: { "load-test-food": 2 } },
      }),
    },
  );
  const body = await response.json();
  const latencyMs = performance.now() - startedAt;
  if (!response.ok) {
    throw new Error(`Order ${orderId} failed (${response.status}): ${JSON.stringify(body)}`);
  }
  const result = body.result || body.data;
  if (!result || result.total !== 146 || result.orderId !== orderId) {
    throw new Error(`Unexpected trusted order response: ${JSON.stringify(body)}`);
  }
  return latencyMs;
}

async function waitForRecommendations(uid) {
  const deadline = Date.now() + 60000;
  while (Date.now() < deadline) {
    const recommendations = await db.collection("recommendations").doc(uid).get();
    if (recommendations.exists && recommendations.get("foodIds").includes("load-test-food")) {
      return;
    }
    await new Promise((resolve) => setTimeout(resolve, 250));
  }
  throw new Error("The order-created trigger did not save recommendations within 60 seconds.");
}

async function main() {
  await db.collection("foods").doc("load-test-food").set({
    name: "Load test food",
    category: "Test",
    price: 73,
    available: true,
  });
  const idToken = await createEmulatorUser();
  const user = await getAuth().verifyIdToken(idToken);
  const orderIds = Array.from({ length: CONCURRENCY }, () => randomUUID());

  const startedAt = performance.now();
  const results = await Promise.allSettled(
    orderIds.map((orderId) => submitOrder(idToken, orderId)),
  );
  const elapsedMs = performance.now() - startedAt;
  const latencies = results
    .filter((result) => result.status === "fulfilled")
    .map((result) => result.value)
    .sort((left, right) => left - right);
  const failures = results.filter((result) => result.status === "rejected");

  if (latencies.length > 0) {
    const percentile = (fraction) => latencies[Math.ceil(fraction * latencies.length) - 1];
    console.log(JSON.stringify({
      target: "local Firebase emulators; Functions emulator uses one debug worker (not production)",
      concurrentOrders: CONCURRENCY,
      succeeded: latencies.length,
      failed: failures.length,
      elapsedMs: Number(elapsedMs.toFixed(2)),
      latencyMs: {
        min: Number(latencies[0].toFixed(2)),
        p50: Number(percentile(0.5).toFixed(2)),
        p95: Number(percentile(0.95).toFixed(2)),
        max: Number(latencies[latencies.length - 1].toFixed(2)),
      },
    }, null, 2));
  }

  if (failures.length > 0) {
    for (const failure of failures) console.error(failure.reason);
    throw new Error(`${failures.length} of ${CONCURRENCY} concurrent orders failed.`);
  }
  const storedOrders = await db.getAll(
    ...orderIds.map((orderId) => db.collection("orders").doc(orderId)),
  );
  if (storedOrders.some((order) =>
    !order.exists || order.get("userId") !== user.uid || order.get("total") !== 146)) {
    throw new Error("One or more stored orders do not have the expected server-calculated total.");
  }
  await waitForRecommendations(user.uid);
  console.log("Recommendation trigger persisted order-history recommendations.");
}

main().catch((error) => {
  console.error(error);
  process.exitCode = 1;
});
