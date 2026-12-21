const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const CUSTOMER_UID = "customer_123";
const OTHER_UID = "other_456";
const SELLER_UID = "seller_789";
const ADMIN_EMAIL = "malithishan403@gmail.com";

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

test("Unauthenticated users cannot read or write marketplace data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("products").where("status", "==", "ACTIVE").get());
  await assertFails(unauthDb.collection("users").doc(CUSTOMER_UID).get());
  await assertFails(unauthDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
});

test("Customer registration enforces role=CUSTOMER and blocks self-assigned ADMIN", async () => {
  const db = testEnv.authenticatedContext(CUSTOMER_UID, { email: "cust@example.lk", email_verified: true }).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    db.collection("users").doc(CUSTOMER_UID).set({
      uid: CUSTOMER_UID,
      fullName: "Nimal Perera",
      email: "cust@example.lk",
      phone: "0771234567",
      role: "CUSTOMER",
      accountStatus: "ACTIVE",
      district: "Colombo",
      language: "en",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    db.collection("users").doc(OTHER_UID).set({
      uid: OTHER_UID,
      fullName: "Fake Admin",
      email: "fake@example.lk",
      role: "ADMIN",
      accountStatus: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    db.collection("users").doc(CUSTOMER_UID).update({
      role: "ADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Customer cannot read another customer's cart, wishlist, or orders", async () => {
  const now = new Date(Date.now() - 10000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("users").doc(OTHER_UID).collection("cart").doc("prod_1").set({
      productId: "prod_1",
      title: "Wireless Headphones",
      sellerId: "seller_1",
      price: 12500,
      quantity: 1,
      maxStock: 10,
      selected: true,
      updatedAt: now,
    });
    await db.collection("orders").doc("order_other").set({
      customerId: OTHER_UID,
      customerName: "Other User",
      sellerIds: ["seller_1"],
      sellerOwnerIds: [SELLER_UID],
      items: [{ productId: "prod_1", title: "Headphones", quantity: 1, price: 12500 }],
      deliveryAddress: { district: "Kandy", city: "Kandy" },
      subtotal: 12500,
      deliveryFee: 450,
      discount: 0,
      total: 12950,
      paymentMethod: "DEMO_CARD",
      paymentStatus: "PAID_DEMO",
      orderStatus: "CONFIRMED",
      demoRecord: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  await assertFails(custDb.collection("users").doc(OTHER_UID).collection("cart").get());
  await assertFails(custDb.collection("orders").doc("order_other").get());
  await assertFails(custDb.collection("orders").get());
});

test("Seller registration forces PENDING; only verified Admin can approve", async () => {
  const sellerDb = testEnv.authenticatedContext(SELLER_UID, { email: "seller@example.lk", email_verified: true }).firestore();
  const spoofAdminDb = testEnv.authenticatedContext("spoof", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  const adminDb = testEnv.authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true }).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    sellerDb.collection("sellers").doc(SELLER_UID).set({
      ownerId: SELLER_UID,
      shopName: "Lanka Tech",
      description: "Audio & gadgets",
      email: "seller@example.lk",
      phone: "0779876543",
      address: "12 Galle Road",
      district: "Colombo",
      approvalStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    sellerDb.collection("sellers").doc(SELLER_UID).set({
      ownerId: SELLER_UID,
      shopName: "Lanka Tech",
      description: "Audio & gadgets",
      email: "seller@example.lk",
      phone: "0779876543",
      address: "12 Galle Road",
      district: "Colombo",
      approvalStatus: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertFails(
    spoofAdminDb.collection("sellers").doc(SELLER_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    adminDb.collection("sellers").doc(SELLER_UID).update({
      approvalStatus: "APPROVED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Approved seller creates product; unapproved seller is blocked", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("sellers").doc("seller_ok").set({
      ownerId: SELLER_UID,
      shopName: "Aurex Official",
      description: "Approved shop",
      email: "s@example.lk",
      phone: "0771112222",
      address: "Colombo 03",
      district: "Colombo",
      approvalStatus: "APPROVED",
      createdAt: now,
      updatedAt: now,
    });
  });

  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  await assertSucceeds(
    sellerDb.collection("products").doc("prod_ok").set({
      sellerId: "seller_ok",
      sellerOwnerId: SELLER_UID,
      sellerName: "Aurex Official",
      title: "Pro ANC Headphones",
      description: "Crisp audio",
      categoryId: "electronics",
      brand: "Aurex",
      price: 24500,
      originalPrice: 29500,
      stock: 15,
      images: ["https://example.com/1.jpg"],
      status: "ACTIVE",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    sellerDb.collection("products").where("status", "==", "ACTIVE").get()
  );

  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();
  await assertFails(
    otherDb.collection("products").doc("prod_ok").update({
      price: 100,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Orders allow customer query and seller query; block unrelated users", async () => {
  const now = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("orders").doc("ord_1").set({
      customerId: CUSTOMER_UID,
      customerName: "Kasun",
      sellerIds: ["seller_ok"],
      sellerOwnerIds: [SELLER_UID],
      items: [{ productId: "prod_ok", title: "Headphones", quantity: 1, price: 24500 }],
      deliveryAddress: { district: "Colombo", city: "Nugegoda" },
      subtotal: 24500,
      deliveryFee: 350,
      discount: 0,
      total: 24850,
      paymentMethod: "DEMO_CARD",
      paymentStatus: "PAID_DEMO",
      orderStatus: "CONFIRMED",
      demoRecord: true,
      createdAt: now,
      updatedAt: now,
    });
  });

  const custDb = testEnv.authenticatedContext(CUSTOMER_UID).firestore();
  const sellerDb = testEnv.authenticatedContext(SELLER_UID).firestore();
  const otherDb = testEnv.authenticatedContext(OTHER_UID).firestore();

  await assertSucceeds(custDb.collection("orders").where("customerId", "==", CUSTOMER_UID).get());
  await assertSucceeds(sellerDb.collection("orders").where("sellerOwnerIds", "array-contains", SELLER_UID).get());
  await assertSucceeds(
    sellerDb.collection("orders").doc("ord_1").update({
      orderStatus: "SHIPPED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(otherDb.collection("orders").doc("ord_1").get());
});
