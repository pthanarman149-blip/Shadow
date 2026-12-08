const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ADMIN_UID = "admin_owner_001";
const ADMIN_EMAIL = "pthanarman149@gmail.com";
const ALICE_UID = "alice_uid_123";
const ALICE_EMAIL = "alice@example.com";
const BOB_UID = "bob_uid_456";
const BOB_EMAIL = "bob@example.com";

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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

function adminContext(verified = true) {
  return testEnv.authenticatedContext(ADMIN_UID, {
    email: ADMIN_EMAIL,
    email_verified: verified,
  });
}

function userContext(uid, email) {
  return testEnv.authenticatedContext(uid, {
    email,
    email_verified: true,
  });
}

function buildValidCodePayload(code, label = "VIP Tester", expiresAtMillis = 0) {
  const now = new Date(Date.now() - 2000);
  return {
    code,
    label,
    active: true,
    createdByUid: ADMIN_UID,
    claimedByUid: "",
    claimedByEmail: "",
    claimedDevice: "",
    expiresAtMillis,
    createdAt: now,
    updatedAt: now,
  };
}

function buildValidAiConfigPayload(overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    aiEnabled: true,
    maintenanceMessage: "Ultron Neural Core temporarily paused by Admin.",
    systemPromptOverride: "",
    replaceDefaultPersona: false,
    defaultModel: "gemini-4-hydrogen",
    allowGodMode: true,
    allowPhoneControl: true,
    forceVoiceEngine: "AUTO",
    defaultGeminiVoice: "Charon",
    voiceStyleDirective: "",
    welcomeBanner: "",
    updatedByEmail: ADMIN_EMAIL,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users: denied read/write across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("ai_config").doc("global").get());
  await assertFails(unauthDb.collection("access_codes").doc("ULT-1001").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("ai_config").doc("global").set(buildValidAiConfigPayload())
  );
});

test("Email spoofing defense: unverified admin email is rejected", async () => {
  const spoofedDb = adminContext(false).firestore();
  await assertFails(
    spoofedDb.collection("access_codes").doc("ULT-SPOOF1").set(buildValidCodePayload("ULT-SPOOF1"))
  );
  await assertFails(
    spoofedDb.collection("ai_config").doc("global").set(buildValidAiConfigPayload())
  );
  await assertFails(spoofedDb.collection("users").get());
});

test("Admin: can mint access_codes, list users/codes, manage ai_config/global", async () => {
  const adminDb = adminContext(true).firestore();

  // Create Unique ID
  await assertSucceeds(
    adminDb.collection("access_codes").doc("ULT-7777").set(buildValidCodePayload("ULT-7777", "First Tester"))
  );
  await assertSucceeds(adminDb.collection("access_codes").get());

  // Create & update global AI config
  await assertSucceeds(
    adminDb.collection("ai_config").doc("global").set(buildValidAiConfigPayload())
  );
  await assertSucceeds(
    adminDb.collection("ai_config").doc("global").update({
      aiEnabled: false,
      maintenanceMessage: "Upgrading neural weights",
      systemPromptOverride: "Respond in pure Hindi royal tone.",
      defaultModel: "gemini-3.8-flash",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Create Admin own access profile
  const now = new Date(Date.now() - 1000);
  await assertSucceeds(
    adminDb.collection("users").doc(ADMIN_UID).set({
      userId: ADMIN_UID,
      email: ADMIN_EMAIL,
      displayName: "Admin Boss",
      accessCode: "ADMIN_OWNER",
      accessGranted: true,
      deviceInfo: "Pixel 9 Pro",
      claimedAt: now,
      updatedAt: now,
    })
  );
});

test("Unique ID one-time claim transaction succeeds once and blocks reuse or forgery", async () => {
  const adminDb = adminContext(true).firestore();
  await assertSucceeds(
    adminDb.collection("access_codes").doc("ULT-ALPHA1").set(buildValidCodePayload("ULT-ALPHA1", "Alpha User"))
  );

  const aliceDb = userContext(ALICE_UID, ALICE_EMAIL).firestore();
  const bobDb = userContext(BOB_UID, BOB_EMAIL).firestore();

  // Normal user cannot list codes or users
  await assertFails(aliceDb.collection("access_codes").get());
  await assertFails(aliceDb.collection("users").get());

  // Normal user cannot forge /users/{uid} without atomically claiming a real active code
  const now = new Date(Date.now() - 1000);
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: ALICE_EMAIL,
      displayName: "Alice",
      accessCode: "ULT-ALPHA1",
      accessGranted: true,
      deviceInfo: "Galaxy S24",
      claimedAt: now,
      updatedAt: now,
    })
  );

  // Atomic WriteBatch claiming ULT-ALPHA1 + creating Alice's profile succeeds
  const aliceBatch = aliceDb.batch();
  aliceBatch.update(aliceDb.collection("access_codes").doc("ULT-ALPHA1"), {
    claimedByUid: ALICE_UID,
    claimedByEmail: ALICE_EMAIL,
    claimedDevice: "Galaxy S24",
    claimedAt: now,
    updatedAt: now,
  });
  aliceBatch.set(aliceDb.collection("users").doc(ALICE_UID), {
    userId: ALICE_UID,
    email: ALICE_EMAIL,
    displayName: "Alice",
    accessCode: "ULT-ALPHA1",
    accessGranted: true,
    deviceInfo: "Galaxy S24",
    claimedAt: now,
    updatedAt: now,
  });
  await assertSucceeds(aliceBatch.commit());

  // Bob CANNOT reuse the already claimed ULT-ALPHA1 code
  const bobBatch = bobDb.batch();
  bobBatch.update(bobDb.collection("access_codes").doc("ULT-ALPHA1"), {
    claimedByUid: BOB_UID,
    claimedByEmail: BOB_EMAIL,
    claimedDevice: "OnePlus 13",
    claimedAt: now,
    updatedAt: now,
  });
  bobBatch.set(bobDb.collection("users").doc(BOB_UID), {
    userId: BOB_UID,
    email: BOB_EMAIL,
    displayName: "Bob",
    accessCode: "ULT-ALPHA1",
    accessGranted: true,
    deviceInfo: "OnePlus 13",
    claimedAt: now,
    updatedAt: now,
  });
  await assertFails(bobBatch.commit());

  // PII isolation: Bob cannot read Alice's profile
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());

  // Alice cannot self-escalate or alter accessGranted/accessCode, nor modify ai_config
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accessCode: "ADMIN_OWNER",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("ai_config").doc("global").set(buildValidAiConfigPayload())
  );

  // Alice CAN update her own deviceInfo/displayName safely
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Alice Pro",
      deviceInfo: "Galaxy S25",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Admin can revoke Alice's accessGranted & deactivate code
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).update({
      accessGranted: false,
      updatedAt: new Date(Date.now() - 300),
    })
  );
  await assertSucceeds(
    adminDb.collection("access_codes").doc("ULT-ALPHA1").update({
      active: false,
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Shadow update & expired code protections hold", async () => {
  const adminDb = adminContext(true).firestore();
  const expiredMs = Date.now() - 60_000;
  await assertSucceeds(
    adminDb.collection("access_codes").doc("ULT-OLD01").set(buildValidCodePayload("ULT-OLD01", "Expired", expiredMs))
  );

  const bobDb = userContext(BOB_UID, BOB_EMAIL).firestore();
  const now = new Date(Date.now() - 1000);

  // Claiming expired code fails
  const expiredBatch = bobDb.batch();
  expiredBatch.update(bobDb.collection("access_codes").doc("ULT-OLD01"), {
    claimedByUid: BOB_UID,
    claimedByEmail: BOB_EMAIL,
    claimedDevice: "Pixel 8",
    claimedAt: now,
    updatedAt: now,
  });
  expiredBatch.set(bobDb.collection("users").doc(BOB_UID), {
    userId: BOB_UID,
    email: BOB_EMAIL,
    displayName: "Bob",
    accessCode: "ULT-OLD01",
    accessGranted: true,
    deviceInfo: "Pixel 8",
    claimedAt: now,
    updatedAt: now,
  });
  await assertFails(expiredBatch.commit());

  // Ghost field in ai_config fails
  await assertFails(
    adminDb.collection("ai_config").doc("global").set(buildValidAiConfigPayload({ ghostField: true }))
  );
  // Invalid model name in ai_config fails
  await assertFails(
    adminDb.collection("ai_config").doc("global").set(buildValidAiConfigPayload({ defaultModel: "bad-model" }))
  );
});
