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
const DAY_KEY = "2026-12-25";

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

function validEntry(uid, overrides = {}) {
  const past = new Date(Date.now() - 5000);
  return {
    userId: uid,
    displayName: "CalmChamp",
    countryCode: "BD",
    periodType: "DAY",
    periodKey: DAY_KEY,
    heldCount: 42,
    allowedCount: 6,
    focusMinutes: 60,
    streakDays: 4,
    publicEntry: true,
    createdAt: past,
    updatedAt: past,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write leaderboard entries", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("leaderboard_entries").where("publicEntry", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("leaderboard_entries").doc(`${DAY_KEY}_${ALICE_UID}`).set(validEntry(ALICE_UID))
  );
});

test("Owner can create, update mutable fields, and query public leaderboard", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const entryId = `${DAY_KEY}_${ALICE_UID}`;

  // First-time sync in LeaderboardRepository calls get() before set()
  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(entryId).get()
  );

  // Another user cannot probe Alice's missing entry ID
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(entryId).get()
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(entryId).set(validEntry(ALICE_UID))
  );

  // Partial update mirroring Kotlin LeaderboardRepository.syncScore
  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(entryId).update({
      displayName: "CalmHero",
      countryCode: "BD",
      heldCount: 55,
      allowedCount: 7,
      focusMinutes: 90,
      streakDays: 5,
      publicEntry: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Matches Kotlin query: whereEqualTo("publicEntry", true).whereEqualTo("periodKey", DAY_KEY)
  await assertSucceeds(
    aliceDb.collection("leaderboard_entries")
      .where("publicEntry", "==", true)
      .where("periodKey", "==", DAY_KEY)
      .get()
  );

  // Unfiltered list query without publicEntry == true must fail
  await assertFails(
    aliceDb.collection("leaderboard_entries").where("periodKey", "==", DAY_KEY).get()
  );
});

test("Rejects cross-user hijack, shadow fields, future timestamps, and mismatched entry IDs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const aliceEntryId = `${DAY_KEY}_${ALICE_UID}`;

  await assertSucceeds(
    aliceDb.collection("leaderboard_entries").doc(aliceEntryId).set(validEntry(ALICE_UID))
  );

  // Bob cannot overwrite or delete Alice's entry
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(aliceEntryId).update({
      heldCount: 99999,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(aliceEntryId).delete()
  );

  // Cannot create duplicate entry with wrong doc ID
  await assertFails(
    bobDb.collection("leaderboard_entries").doc("fake_doc_id").set(validEntry(BOB_UID))
  );

  // Rejects shadow field
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(`${DAY_KEY}_${BOB_UID}`).set(
      validEntry(BOB_UID, { isAdmin: true })
    )
  );

  // Rejects tampered future timestamp
  await assertFails(
    bobDb.collection("leaderboard_entries").doc(`${DAY_KEY}_${BOB_UID}`).set(
      validEntry(BOB_UID, { updatedAt: new Date(Date.now() + 60000) })
    )
  );

  // Rejects immutable field mutation on update
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(aliceEntryId).update({
      periodKey: "2026-12-26",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Rejects impossible heldCount and impossible focusMinutes
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(aliceEntryId).update({
      heldCount: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("leaderboard_entries").doc(aliceEntryId).update({
      focusMinutes: 999999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
