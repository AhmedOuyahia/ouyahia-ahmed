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
const BOB_UID = "bob_other_org_2";
const ADMIN_EMAIL = "tomtomsahor20@gmail.com";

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

function buildOrgPayload(ownerUid) {
  const now = new Date(Date.now() - 2000);
  return {
    ownerId: ownerUid,
    name: "شركة رائد للتقنية",
    industry: "Technology",
    country: "Algeria",
    city: "Algiers",
    currency: "DZD",
    language: "ar",
    timezone: "Africa/Algiers",
    fiscalYearStart: "01-01",
    taxRatePercent: 19,
    planTier: "BUSINESS",
    subscriptionStatus: "TRIAL",
    status: "ACTIVE",
    memberUids: [ownerUid],
    createdAt: now,
    updatedAt: now,
  };
}

test("Unauthenticated requests are denied across organizations and users", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("organizations").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@raed.dz",
      displayName: "Alice",
      preferredLanguage: "ar",
      preferredTheme: "light",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Multi-tenant isolation: Bob cannot read, list, or modify Alice's org or financial records", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("organizations").doc("org_alice").set(buildOrgPayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb
      .collection("organizations")
      .doc("org_alice")
      .collection("transactions")
      .doc("tx_1")
      .set({
        orgId: "org_alice",
        memberUids: [ALICE_UID],
        type: "INCOME",
        category: "Sales",
        title: "Software License",
        amount: 150000,
        currency: "DZD",
        exchangeRate: 1,
        amountDzd: 150000,
        accountName: "CCP / Bank",
        paymentMethod: "BANK",
        paymentStatus: "PAID",
        dateMillis: Date.now(),
        createdByUid: ALICE_UID,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Alice's scoped query succeeds
  await assertSucceeds(
    aliceDb
      .collection("organizations")
      .where("memberUids", "array-contains", ALICE_UID)
      .get()
  );

  // Unfiltered organization list fails
  await assertFails(bobDb.collection("organizations").get());

  // Cross-tenant access by Bob fails
  await assertFails(bobDb.collection("organizations").doc("org_alice").get());
  await assertFails(
    bobDb
      .collection("organizations")
      .doc("org_alice")
      .collection("transactions")
      .doc("tx_1")
      .get()
  );
  await assertFails(
    bobDb
      .collection("organizations")
      .doc("org_alice")
      .collection("transactions")
      .where("memberUids", "array-contains", BOB_UID)
      .get()
  );
});

test("Shadow update & negative amount guards reject invalid writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("organizations").doc("org_alice").set(buildOrgPayload(ALICE_UID))
  );

  // Negative amount rejected
  await assertFails(
    aliceDb
      .collection("organizations")
      .doc("org_alice")
      .collection("transactions")
      .doc("tx_bad")
      .set({
        orgId: "org_alice",
        memberUids: [ALICE_UID],
        type: "EXPENSE",
        category: "Ops",
        title: "Invalid negative",
        amount: -500,
        currency: "DZD",
        exchangeRate: 1,
        amountDzd: -500,
        accountName: "Cash",
        paymentMethod: "CASH",
        paymentStatus: "PAID",
        dateMillis: Date.now(),
        createdByUid: ALICE_UID,
        createdAt: now,
        updatedAt: now,
      })
  );

  // @DocumentId 'id' field rejected on user profile
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      id: ALICE_UID,
      userId: ALICE_UID,
      email: "alice@raed.dz",
      displayName: "Alice",
      preferredLanguage: "ar",
      preferredTheme: "light",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Document verification token allows get without list and protects against email spoofing on admin config", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const spoofedAdminDb = testEnv
    .authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false })
    .firestore();
  const realAdminDb = testEnv
    .authenticatedContext("admin_1", { email: ADMIN_EMAIL, email_verified: true })
    .firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("organizations").doc("org_alice").set(buildOrgPayload(ALICE_UID))
  );

  await assertSucceeds(
    aliceDb.collection("doc_verifications").doc("verif_token_123").set({
      orgId: "org_alice",
      ownerUid: ALICE_UID,
      orgName: "شركة رائد للتقنية",
      docType: "INVOICE",
      refNumber: "INV-2026-001",
      issuedDateLabel: "2026-12-10",
      status: "VALID",
      updatedAt: now,
    })
  );

  // Bob can verify a single document by token, but cannot list all tokens
  await assertSucceeds(bobDb.collection("doc_verifications").doc("verif_token_123").get());
  await assertFails(bobDb.collection("doc_verifications").get());

  // Email spoofing (email_verified: false) is rejected on platform_config
  await assertFails(
    spoofedAdminDb.collection("platform_config").doc("branding").set({
      configId: "branding",
      platformName: "RAED",
      tagline: "Hacked",
      announcementText: "",
      announcementActive: false,
      starterPriceDzd: 0,
      businessPriceDzd: 4900,
      proPriceDzd: 12900,
      enterprisePriceDzd: 29900,
      defaultTaxRate: 19,
      updatedAt: now,
    })
  );

  // Verified platform admin succeeds
  await assertSucceeds(
    realAdminDb.collection("platform_config").doc("branding").set({
      configId: "branding",
      platformName: "RAED",
      tagline: "كل أعمالك تحت السيطرة",
      announcementText: "Welcome to RAED",
      announcementActive: true,
      starterPriceDzd: 0,
      businessPriceDzd: 4900,
      proPriceDzd: 12900,
      enterprisePriceDzd: 29900,
      defaultTaxRate: 19,
      updatedAt: now,
    })
  );
});
