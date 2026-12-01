const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_uid_001";
const BOB_UID = "bob_uid_002";
const CHARLIE_UID = "charlie_uid_003";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "NeonAce",
    avatarEmoji: "⚡",
    totalScore: 1200,
    xp: 450,
    level: 2,
    hintsRemaining: 5,
    currentStreak: 1,
    bestStreak: 1,
    lastDailyClaimDay: "2026-11-30",
    lastDailyPuzzleDay: "",
    gamesPlayed: 3,
    gamesWon: 2,
    unlockedBadges: ["FIRST_WIN"],
    createdAt: ts,
    updatedAt: ts,
  };
}

function validLeaderboard(uid, ts) {
  return {
    userId: uid,
    displayName: "NeonAce",
    avatarEmoji: "⚡",
    totalScore: 1200,
    level: 2,
    gamesWon: 2,
    bestStreak: 1,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoom(hostId, ts) {
  return {
    roomCode: "NP4291",
    hostId,
    hostName: "Alice",
    gameId: "SLIDING",
    difficulty: "MEDIUM",
    puzzleSeed: 987654,
    status: "waiting",
    hostScore: 0,
    guestScore: 0,
    hostFinished: false,
    guestFinished: false,
    memberUids: [hostId],
    createdAt: ts,
    updatedAt: ts,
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

test("Unauthenticated requests are denied across all collections", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertFails(unauth.collection("leaderboard").where("totalScore", ">=", 0).get());
  await assertFails(unauth.collection("multiplayer_rooms").where("status", "==", "waiting").get());
});

test("User profile and game_history enforce strict ownership and immutable createdAt", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validProfile(ALICE_UID, ts)));
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalScore: 1800,
      xp: 650,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field / shadow update and immutable createdAt change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ totalScore: 9999, updatedAt: ts }));

  // Game history subcollection create & list
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("game_history").doc("sess_1").set({
      userId: ALICE_UID,
      gameId: "SUDOKU",
      difficulty: "HARD",
      score: 850,
      durationSeconds: 195,
      hintsUsed: 1,
      won: true,
      dailyChallenge: false,
      createdAt: ts,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("game_history").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("game_history").get());
});

test("Leaderboard allows signed-in filtered ranking queries and restricts writes to owner", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 2000);

  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(validLeaderboard(ALICE_UID, ts)));
  await assertSucceeds(
    bobDb.collection("leaderboard").where("totalScore", ">=", 0).orderBy("totalScore", "desc").limit(50).get()
  );
  // Bob cannot overwrite Alice's leaderboard entry
  await assertFails(
    bobDb.collection("leaderboard").doc(ALICE_UID).update({
      totalScore: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Multiplayer rooms enforce join, score updates, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("multiplayer_rooms").doc("room_1").set(validRoom(ALICE_UID, ts)));
  await assertSucceeds(aliceDb.collection("multiplayer_rooms").where("status", "==", "waiting").get());

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("multiplayer_rooms").doc("room_1").update({
      guestId: BOB_UID,
      guestName: "Bob",
      status: "playing",
      memberUids: [ALICE_UID, BOB_UID],
      updatedAt: new Date(Date.now() - 3000),
    })
  );

  // Non-member Charlie cannot read or update playing room
  await assertFails(charlieDb.collection("multiplayer_rooms").doc("room_1").get());
  await assertFails(
    charlieDb.collection("multiplayer_rooms").doc("room_1").update({
      guestScore: 9999,
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Alice finishes, Bob finishes and closes room
  await assertSucceeds(
    aliceDb.collection("multiplayer_rooms").doc("room_1").update({
      hostScore: 700,
      hostFinished: true,
      updatedAt: new Date(Date.now() - 2000),
    })
  );
  await assertSucceeds(
    bobDb.collection("multiplayer_rooms").doc("room_1").update({
      guestScore: 850,
      guestFinished: true,
      status: "finished",
      winnerId: BOB_UID,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Terminal state locking: no updates once finished
  await assertFails(
    aliceDb.collection("multiplayer_rooms").doc("room_1").update({
      hostScore: 999,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
