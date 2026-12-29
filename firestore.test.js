const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const ADMIN_UID = "admin_789";
const ADMIN_EMAIL = "poolfabian12@gmail.com";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validPlayerPayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Ana Gamer",
    authEmail: "ana@example.com",
    authProvider: "google",
    linkedContact: "+51999888777",
    currentLevel: 12,
    highestUnlockedLevel: 12,
    points: 145,
    streakDays: 3,
    solvedCount: 11,
    totalPlaySeconds: 980,
    notificationsEnabled: true,
    notificationChannel: "app",
    reminderFrequencyHours: 24,
    lastActiveAt: past,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

function validGameStatePayload(uid, overrides = {}) {
  const past = new Date(Date.now() - 2000);
  return {
    userId: uid,
    highestUnlockedLevel: 12,
    currentLevel: 12,
    points: 145,
    streakDays: 3,
    lastActiveDate: "2026-12-27",
    lastStreakClaimDate: "2026-12-27",
    totalFirstTryWins: 5,
    totalNoHintWins: 7,
    totalBossWins: 1,
    maxPointsReached: 180,
    batchCount: 2,
    solvedLevels: [1, 2, 3, 4],
    skippedLevels: [],
    claimedChests: [],
    unlockedAchievements: ["first_win"],
    softHintsUnlocked: [5],
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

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

test("Unauthenticated users cannot read, list, or write players or gameState", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("players").get());
  await assertFails(db.collection("players").doc(ALICE_UID).get());
  await assertFails(db.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID)));
  await assertFails(
    db.collection("players").doc(ALICE_UID).collection("gameState").doc("progress").set(validGameStatePayload(ALICE_UID))
  );
});

test("Player can create, read, and partially update own profile (no ghost/id fields)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "ana@example.com", email_verified: true }).firestore();
  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("players").doc(ALICE_UID).get());

  // Partial update preserves immutable userId & createdAt
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).update({
      currentLevel: 15,
      highestUnlockedLevel: 15,
      points: 150,
      solvedCount: 14,
      totalPlaySeconds: 1200,
      lastActiveAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Ghost field rejected
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Creating with @DocumentId 'id' key rejected
  await assertFails(
    aliceDb.collection("players").doc("extra_user").set(validPlayerPayload("extra_user", { id: "extra_user" }))
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).update({
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("PII isolation: regular user cannot read, modify, or list other players", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("players").doc(BOB_UID).set(validPlayerPayload(BOB_UID, { displayName: "Bob" }));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID, { email: "ana@example.com", email_verified: true }).firestore();
  await assertFails(aliceDb.collection("players").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("players").doc(BOB_UID).update({ currentLevel: 99 }));
  await assertFails(aliceDb.collection("players").get());
  await assertFails(aliceDb.collection("players").orderBy("lastActiveAt", "desc").get());
});

test("Admin email spoofing rejected when email_verified is false", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("players").doc(BOB_UID).set(validPlayerPayload(BOB_UID, { displayName: "Bob" }));
  });

  const spoofDb = testEnv.authenticatedContext("spoof_1", { email: ADMIN_EMAIL, email_verified: false }).firestore();
  await assertFails(spoofDb.collection("players").get());
  await assertFails(spoofDb.collection("players").doc(BOB_UID).get());
});

test("Verified admin can list and inspect all players", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("players").doc(ALICE_UID).set(validPlayerPayload(ALICE_UID, { displayName: "Alice" }));
    await ctx.firestore().collection("players").doc(BOB_UID).set(validPlayerPayload(BOB_UID, { displayName: "Bob" }));
  });

  const adminDb = testEnv.authenticatedContext(ADMIN_UID, { email: ADMIN_EMAIL, email_verified: true }).firestore();
  await assertSucceeds(adminDb.collection("players").get());
  await assertSucceeds(adminDb.collection("players").orderBy("lastActiveAt", "desc").get());
  await assertSucceeds(adminDb.collection("players").doc(BOB_UID).get());
});

test("Player can back up and read own gameState progress; cross-user blocked", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).collection("gameState").doc("progress").set(validGameStatePayload(ALICE_UID))
  );
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).collection("gameState").doc("progress").get()
  );
  await assertSucceeds(
    aliceDb.collection("players").doc(ALICE_UID).collection("gameState").doc("progress").update({
      currentLevel: 14,
      solvedLevels: [1, 2, 3, 4, 5],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Wrong docId blocked
  await assertFails(
    aliceDb.collection("players").doc(ALICE_UID).collection("gameState").doc("other").set(validGameStatePayload(ALICE_UID))
  );

  // Cross-user blocked
  await assertFails(
    bobDb.collection("players").doc(ALICE_UID).collection("gameState").doc("progress").get()
  );
  await assertFails(
    bobDb.collection("players").doc(ALICE_UID).collection("gameState").doc("progress").update({ currentLevel: 1 })
  );
});

test("Admins collection is read-only for own doc and non-writable by clients", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ enabled: true }));
  await assertFails(aliceDb.collection("admins").get());
});
