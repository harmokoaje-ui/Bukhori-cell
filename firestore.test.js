const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_agent_01";
const BOB_UID = "bob_agent_02";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mutations")
      .get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("deposits")
      .get()
  );
});

test("Agent profile create, partial update, and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      counterName: "Konter Bukhori Cell",
      ownerName: "Ahmad Bukhori",
      balance: 250000,
      selectedServerId: "srv_jkt_01",
      autoFailover: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Allowed partial update: balance only
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 350000,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Allowed partial update: server & printer settings
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      selectedServerId: "srv_sby_02",
      autoFailover: false,
      printerName: "RPP02N Thermal 58mm",
      printerAddress: "00:11:22:33:44:55",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      balance: 400000,
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      balance: 9999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").get());
});

test("Transactions create, sellPrice update, query list, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("trx_001")
      .set({
        userId: ALICE_UID,
        productCode: "TSEL10",
        productName: "Telkomsel 10.000",
        category: "PULSA",
        targetNumber: "081234567890",
        agentPrice: 10150,
        sellPrice: 12000,
        discountAmount: 350,
        profit: 1850,
        status: "SUCCESS",
        serialNumber: "SN-20261214-9981",
        serverNode: "SRV-JKT-01 (34ms)",
        createdAt: now,
        updatedAt: now,
      })
  );

  // List subcollection succeeds for owner, fails for other user
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .get()
  );

  // Allowed partial update: customize sellPrice & profit for thermal receipt
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("trx_001")
      .update({
        sellPrice: 13000,
        profit: 2850,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject immutable agentPrice mutation
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("trx_001")
      .update({
        agentPrice: 100,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject including @DocumentId 'id' inside document body
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("transactions")
      .doc("trx_002")
      .set({
        id: "trx_002",
        userId: ALICE_UID,
        productCode: "PLN50",
        productName: "Token Listrik 50.000",
        category: "TOKEN_PLN",
        targetNumber: "14235678901",
        agentPrice: 50100,
        sellPrice: 52500,
        discountAmount: 400,
        profit: 2400,
        status: "SUCCESS",
        serialNumber: "4821-9012-3312-8841-1029",
        serverNode: "SRV-CLOUD-03 (29ms)",
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Bank mutations and QRIS deposits with terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mutations")
      .doc("mut_001")
      .set({
        userId: ALICE_UID,
        mutationType: "CREDIT",
        channel: "QRIS_AUTO",
        amount: 100321,
        balanceBefore: 0,
        balanceAfter: 100321,
        referenceCode: "QRIS-BC-881201",
        description: "Deposit Otomatis QRIS",
        status: "VERIFIED",
        createdAt: now,
      })
  );

  // Already VERIFIED mutation cannot be modified
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mutations")
      .doc("mut_001")
      .update({ status: "WAITING" })
  );

  // QRIS deposit starts PENDING
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("deposits")
      .doc("dep_001")
      .set({
        userId: ALICE_UID,
        amount: 100000,
        uniqueCode: 321,
        totalAmount: 100321,
        qrisPayload: "00020101021226610014ID.CO.QRIS.WWW0118936009143000088412",
        referenceCode: "QRIS-BC-881201",
        status: "PENDING",
        createdAt: now,
        updatedAt: now,
      })
  );

  // Transition PENDING -> PAID succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("deposits")
      .doc("dep_001")
      .update({
        status: "PAID",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Terminal state locking: PAID cannot revert or change
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("deposits")
      .doc("dep_001")
      .update({
        status: "PENDING",
        updatedAt: new Date(Date.now() - 200),
      })
  );

  // Cross-user read fails
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("deposits")
      .doc("dep_001")
      .get()
  );
});
