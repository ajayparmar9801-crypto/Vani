const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_123";
const BOB_UID = "bob_uid_456";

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

function validCreatePayload(uid) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "Vani Owner",
    email: "owner@example.com",
    accountStatus: "ACTIVE",
    privacyPolicyAccepted: true,
    dataSaveEnabled: true,
    preferredLanguage: "gu-IN",
    preferredMode: "elder",
    policyAcceptedAt: past,
    createdAt: past,
    updatedAt: past,
  };
}

test("Unauthenticated user cannot read, list, create, update, or delete user profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set(validCreatePayload(ALICE_UID))
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).delete());
});

test("Authenticated owner can create, read, activate/deactivate, update dataSaveEnabled, and delete own profile", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID);

  await assertSucceeds(docRef.set(validCreatePayload(ALICE_UID)));
  await assertSucceeds(docRef.get());

  // Deactivate account
  await assertSucceeds(
    docRef.update({
      accountStatus: "DEACTIVATED",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reactivate account and toggle dataSaveEnabled
  await assertSucceeds(
    docRef.update({
      accountStatus: "ACTIVE",
      dataSaveEnabled: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Delete own account document
  await assertSucceeds(docRef.delete());
});

test("Cross-user access and list scraping are denied", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context
      .firestore()
      .collection("users")
      .doc(BOB_UID)
      .set(validCreatePayload(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("users").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).get());
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).update({
      accountStatus: "DEACTIVATED",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(aliceDb.collection("users").doc(BOB_UID).delete());
});

test("Invalid fields, @DocumentId id injection, immutable createdAt mutation, and future timestamps are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const docRef = aliceDb.collection("users").doc(ALICE_UID);

  // Reject ghost field / @DocumentId `id`
  await assertFails(
    docRef.set({
      ...validCreatePayload(ALICE_UID),
      id: ALICE_UID,
    })
  );

  // Reject invalid accountStatus
  await assertFails(
    docRef.set({
      ...validCreatePayload(ALICE_UID),
      accountStatus: "ADMIN",
    })
  );

  // Reject future timestamp
  await assertFails(
    docRef.set({
      ...validCreatePayload(ALICE_UID),
      createdAt: new Date(Date.now() + 60000),
    })
  );

  // Create valid doc, then verify immutable fields cannot change
  await assertSucceeds(docRef.set(validCreatePayload(ALICE_UID)));
  await assertFails(
    docRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    docRef.update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
