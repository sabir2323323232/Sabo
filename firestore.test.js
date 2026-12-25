const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_sabo_1";
const BOB_UID = "bob_sabo_2";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any Sabo Helper collection", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("products").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("products").doc("prod_1").set({
      userId: ALICE_UID,
      name: "Basmati Rice",
      category: "Grocery",
      costPrice: 280,
      sellPrice: 320,
      quantity: 20,
      lowStockLimit: 5,
      expiryEpochMs: 0,
      discountPercent: 0,
      flashDeal: false,
      soldCount: 0,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can CRUD products, bills, udhaar, receipts, shopping_items, and profile", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Products
  const prodRef = db.collection("users").doc(ALICE_UID).collection("products").doc("prod_1");
  await assertSucceeds(
    prodRef.set({
      userId: ALICE_UID,
      name: "Milk Pack 1L",
      category: "Dairy",
      costPrice: 200,
      sellPrice: 240,
      quantity: 12,
      lowStockLimit: 4,
      expiryEpochMs: Date.now() + 86400000 * 5,
      discountPercent: 20,
      flashDeal: true,
      soldCount: 2,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(prodRef.update({ quantity: 10, soldCount: 4, updatedAt: updated }));
  await assertSucceeds(db.collection("users").doc(ALICE_UID).collection("products").get());
  // Immutable createdAt blocked
  await assertFails(prodRef.update({ createdAt: updated, updatedAt: updated }));
  // Ghost field blocked
  await assertFails(prodRef.update({ isVerified: true, updatedAt: updated }));

  // Bills
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("bills").doc("bill_1").set({
      userId: ALICE_UID,
      billNumber: "SH-1001",
      shopName: "Sabo Mart",
      shopWhatsapp: "03001234567",
      customerName: "Walk-in",
      customerPhone: "",
      itemsSummary: "1x Milk Pack 1L = Rs 240",
      subtotal: 240,
      discount: 0,
      total: 240,
      estimatedProfit: 40,
      paymentMethod: "CASH",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Udhaar
  const udhaarRef = db.collection("users").doc(ALICE_UID).collection("udhaar").doc("ud_1");
  await assertSucceeds(
    udhaarRef.set({
      userId: ALICE_UID,
      customerName: "Ali Khan",
      phone: "03001112222",
      amountDue: 1500,
      note: "Weekly grocery",
      dueDateEpochMs: Date.now() + 86400000 * 7,
      settled: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(udhaarRef.update({ settled: true, amountDue: 0, updatedAt: updated }));

  // Receipts
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("receipts").doc("rec_1").set({
      userId: ALICE_UID,
      title: "Iron Warranty",
      shopName: "City Electronics",
      amount: 4500,
      category: "Electronics",
      warrantyExpiryEpochMs: Date.now() + 86400000 * 365,
      notes: "1 year warranty",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Shopping items
  const shopItemRef = db.collection("users").doc(ALICE_UID).collection("shopping_items").doc("si_1");
  await assertSucceeds(
    shopItemRef.set({
      userId: ALICE_UID,
      name: "Cooking Oil",
      quantityText: "2L",
      estimatedPrice: 1100,
      checked: false,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(shopItemRef.update({ checked: true, updatedAt: updated }));

  // Profile
  await assertSucceeds(
    db.collection("users").doc(ALICE_UID).collection("profile").doc("main").set({
      userId: ALICE_UID,
      shopName: "Sabo Mart",
      shopWhatsapp: "03001234567",
      currencySymbol: "Rs",
      loyaltyPoints: 50,
      streakDays: 3,
      lastCheckInDay: 20400,
      createdAt: created,
      updatedAt: created,
    })
  );
});

test("Cross-user access and invalid payloads are strictly rejected", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).collection("products").doc("b_1").set({
      userId: BOB_UID,
      name: "Sugar",
      category: "Grocery",
      costPrice: 130,
      sellPrice: 150,
      quantity: 30,
      lowStockLimit: 5,
      expiryEpochMs: 0,
      discountPercent: 0,
      flashDeal: false,
      soldCount: 1,
      createdAt: new Date(Date.now() - 5000),
      updatedAt: new Date(Date.now() - 5000),
    });
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("products").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("products").doc("b_1").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("products").doc("bad_ts").set({
      userId: ALICE_UID,
      name: "Future Item",
      category: "Grocery",
      costPrice: 10,
      sellPrice: 20,
      quantity: 1,
      lowStockLimit: 1,
      expiryEpochMs: 0,
      discountPercent: 0,
      flashDeal: false,
      soldCount: 0,
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );
  // Extra @DocumentId 'id' field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("shopping_items").doc("bad_id").set({
      id: "bad_id",
      userId: ALICE_UID,
      name: "Eggs",
      quantityText: "1 dozen",
      estimatedPrice: 300,
      checked: false,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
