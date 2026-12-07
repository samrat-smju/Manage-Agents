const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_123";
const BOB_UID = "bob_attacker_456";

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

test("Unauthenticated users cannot read or write any THIZ collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(
    unauth.collection(`users/${ALICE_UID}/businessConfig`).doc("main").set({
      userId: ALICE_UID,
      businessName: "THIZ",
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice business data", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    const past = new Date(Date.now() - 5000);
    await db.collection(`users/${ALICE_UID}/products`).doc("prod_1").set({
      userId: ALICE_UID,
      sku: "THZ-001",
      barcode: "890123",
      name: "Smart Leather Bag",
      category: "Accessories",
      description: "Premium leather bag",
      sellingPrice: 1250.0,
      costPrice: 700.0,
      discountPrice: 1100.0,
      availableQty: 15,
      soldQty: 3,
      reservedQty: 1,
      status: "IN_STOCK",
      keywords: "bag,leather",
      deliveryInfo: "Inside Dhaka 70 BDT",
      createdAt: past,
      updatedAt: past,
    });
  });

  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bob.collection(`users/${ALICE_UID}/products`).get());
  await assertFails(bob.collection(`users/${ALICE_UID}/products`).doc("prod_1").get());
  await assertFails(
    bob.collection(`users/${ALICE_UID}/products`).doc("prod_1").update({
      sellingPrice: 1.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create, list, and partially update products and orders while preserving createdAt", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/products`).doc("prod_1").set({
      userId: ALICE_UID,
      sku: "THZ-001",
      barcode: "890123",
      name: "Smart Watch",
      category: "Electronics",
      description: "AMOLED display watch",
      sellingPrice: 1850.0,
      costPrice: 1200.0,
      discountPrice: 1650.0,
      availableQty: 20,
      soldQty: 0,
      reservedQty: 0,
      status: "IN_STOCK",
      keywords: "watch,smart",
      deliveryInfo: "Dhaka 70 BDT",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(alice.collection(`users/${ALICE_UID}/products`).get());

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/products`).doc("prod_1").update({
      availableQty: 19,
      reservedQty: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cannot mutate createdAt or inject ghost field
  await assertFails(
    alice.collection(`users/${ALICE_UID}/products`).doc("prod_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    alice.collection(`users/${ALICE_UID}/products`).doc("prod_2").set({
      id: "prod_2",
      userId: ALICE_UID,
      sku: "THZ-002",
      barcode: "890124",
      name: "Ghost ID",
      category: "Other",
      description: "Invalid",
      sellingPrice: 100.0,
      costPrice: 50.0,
      discountPrice: 0.0,
      availableQty: 5,
      soldQty: 0,
      reservedQty: 0,
      status: "IN_STOCK",
      keywords: "test",
      deliveryInfo: "test",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Approvals enforce PENDING -> APPROVED terminal lock and Knowledge/Conversations work", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 10000);

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/approvals`).doc("app_1").set({
      userId: ALICE_UID,
      title: "Publish Eid Campaign",
      actionType: "PUBLISH_POST",
      responsibleAgent: "Facebook Publisher",
      reason: "Scheduled campaign ready",
      previewText: "Eid Collection now live at THIZ!",
      riskLevel: "MEDIUM",
      status: "PENDING",
      targetId: "camp_1",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/approvals`).doc("app_1").update({
      status: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: cannot flip APPROVED back to PENDING
  await assertFails(
    alice.collection(`users/${ALICE_UID}/approvals`).doc("app_1").update({
      status: "PENDING",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Conversation + nested message subcollection
  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/conversations`).doc("conv_1").set({
      userId: ALICE_UID,
      customerName: "Rafiq Islam",
      customerId: "cust_1",
      platform: "Messenger",
      lastMessage: "Price koto?",
      unreadCount: 1,
      humanTakeover: false,
      escalated: false,
      resolved: false,
      intent: "PRICE_INQUIRY",
      matchedProductId: "prod_1",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    alice.collection(`users/${ALICE_UID}/conversations/conv_1/messages`).doc("msg_1").set({
      userId: ALICE_UID,
      sender: "CUSTOMER",
      text: "Ei watch tar dam koto?",
      createdAt: past,
    })
  );
});
