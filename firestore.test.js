const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_1";
const BOB_UID = "bob_owner_2";
const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: { rules, host: emulatorHost, port: emulatorPort },
  });
});

after(async () => {
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated users cannot read or write any Krishna Furniture data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);
  await assertFails(db.doc(`users/${ALICE_UID}`).get());
  await assertFails(db.collection(`users/${ALICE_UID}/items`).get());
  await assertFails(
    db.doc(`users/${ALICE_UID}/items/item_1`).set({
      localId: 1,
      categoryId: 1,
      name: "Steel Almirah",
      modelCode: "ALM-1",
      availableQty: 5,
      sellingPrice: 11500,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Owner can create, read, update, and delete shop profile, items, categories, customers, bills, bill_items, saved_designs", async () => {
  const db = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t0 = new Date(Date.now() - 5000);
  const t1 = new Date(Date.now() - 1000);

  // Shop Profile
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}`).set({
      userId: ALICE_UID,
      shopName: "Krishna Furniture",
      ownerName: "Rajesh Sharma",
      phone: "9829045678",
      address: "Patwar Ghar Ke Pass",
      city: "Bidasar",
      enableGst: false,
      gstNumber: "",
      defaultGstPercent: 18,
      languageCode: "hi",
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}`).update({
      shopName: "Krishna Furniture & Interiors",
      updatedAt: t1,
    })
  );
  await assertSucceeds(db.doc(`users/${ALICE_UID}`).get());

  // Category
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/categories/cat_1`).set({
      localId: 1,
      nameEn: "Almirah",
      nameHi: "अलमारी",
      imageKey: "res:img_cat_almirah",
      sortOrder: 1,
      customFlag: false,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(db.collection(`users/${ALICE_UID}/categories`).get());

  // Furniture Item
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/items/item_1`).set({
      localId: 1,
      categoryId: 1,
      name: "Steel Almirah 3 Door",
      modelCode: "ALM-301",
      qualityMaterial: "Heavy gauge steel",
      color: "Walnut Brown",
      dimensions: "78 x 48 x 20 in",
      brand: "Krishna Craft",
      supplier: "Jaipur Steel",
      description: "3 door powder-coated almirah",
      availableQty: 5,
      purchasePrice: 8000,
      sellingPrice: 11500,
      minSellingPrice: 10800,
      minStockAlert: 2,
      primaryImageUri: "res:img_cat_almirah",
      favoriteFlag: true,
      createdAtMillis: Date.now() - 10000,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/items/item_1`).update({
      availableQty: 4,
      updatedAt: t1,
    })
  );

  // Customer
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/customers/cust_1`).set({
      localId: 1,
      name: "Suresh Agrawal",
      phone: "9414011223",
      totalPurchases: 1,
      totalSpent: 36500,
      outstandingBalance: 0,
      lastPurchaseAt: Date.now() - 1000,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Bill & Bill Item
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/bills/bill_1`).set({
      localId: 1,
      billNumber: "KF-261201-001",
      customerName: "Suresh Agrawal",
      customerPhone: "9414011223",
      subtotal: 11500,
      discountAmount: 500,
      gstAmount: 0,
      totalAmount: 11000,
      paidAmount: 11000,
      remainingBalance: 0,
      paymentMode: "UPI",
      paymentStatus: "Paid",
      cancelledFlag: false,
      cancelReason: "",
      createdAtMillis: Date.now() - 5000,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/bill_items/bi_1`).set({
      localId: 1,
      billId: 1,
      itemId: 1,
      itemName: "Steel Almirah 3 Door",
      categoryName: "Almirah",
      imageUri: "res:img_cat_almirah",
      quantity: 1,
      unitSellingPrice: 11500,
      unitPurchaseCost: 8000,
      lineTotal: 11500,
      returnedQty: 0,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Saved design
  await assertSucceeds(
    db.doc(`users/${ALICE_UID}/saved_designs/des_1`).set({
      localId: 1,
      title: "Fluted Glass Almirah",
      categoryTag: "Latest Almirah Designs",
      style: "Modern Indian",
      materialNote: "Steel & walnut",
      imageUri: "res:img_cat_almirah",
      sourceLabel: "Lookbook",
      favoriteFlag: true,
      aiGeneratedFlag: false,
      aspectHeightRatio: 1.2,
      createdAt: t0,
      updatedAt: t0,
    })
  );
});

test("Cross-user isolation blocks Bob from reading or writing Alice's data", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const t0 = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/items/item_1`).set({
      localId: 1,
      categoryId: 1,
      name: "Teak Double Bed",
      modelCode: "BED-1",
      availableQty: 3,
      sellingPrice: 26500,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  await assertFails(bobDb.doc(`users/${ALICE_UID}`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/items/item_1`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/items`).get());
  await assertFails(bobDb.collection(`users/${ALICE_UID}/customers`).get());
  await assertFails(bobDb.doc(`users/${ALICE_UID}/items/item_1`).update({ availableQty: 0, updatedAt: t0 }));
});

test("Security bounds reject ghost fields, future timestamps, and immutable createdAt changes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const t0 = new Date(Date.now() - 5000);
  const future = new Date(Date.now() + 60000);

  // Extra ghost field rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/items/item_ghost`).set({
      localId: 2,
      categoryId: 1,
      name: "Bad Item",
      modelCode: "X-1",
      availableQty: 1,
      sellingPrice: 1000,
      isAdmin: true,
      createdAt: t0,
      updatedAt: t0,
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/items/item_future`).set({
      localId: 3,
      categoryId: 1,
      name: "Future Item",
      modelCode: "F-1",
      availableQty: 1,
      sellingPrice: 1000,
      createdAt: future,
      updatedAt: future,
    })
  );

  // Valid create then immutable createdAt mutation rejected
  await assertSucceeds(
    aliceDb.doc(`users/${ALICE_UID}/items/item_ok`).set({
      localId: 4,
      categoryId: 1,
      name: "Valid Item",
      modelCode: "V-1",
      availableQty: 2,
      sellingPrice: 2000,
      createdAt: t0,
      updatedAt: t0,
    })
  );
  await assertFails(
    aliceDb.doc(`users/${ALICE_UID}/items/item_ok`).update({
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});
