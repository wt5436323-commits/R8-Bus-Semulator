const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE = "alice_uid";
const BOB = "bob_uid";
const CHARLIE = "charlie_uid";
const ROOM = "R8DHKA";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validProfile(uid, ts) {
  return {
    userId: uid,
    displayName: "Rafi Driver",
    balanceBdt: 50000,
    xp: 0,
    level: 1,
    selectedBusId: "r8_express_ac",
    ownedBusIds: ["r8_express_ac"],
    liveryColorHex: "#00E5FF",
    completedMissions: 0,
    distanceKm: 0.0,
    languageCode: "en",
    graphicsQuality: "MEDIUM",
    createdAt: ts,
    updatedAt: ts,
  };
}

function validRoom(hostUid, members, ts) {
  return {
    roomCode: ROOM,
    hostId: hostUid,
    roomName: "Dhaka Highway Convoy",
    routeId: "dhaka_flyover",
    status: "LOBBY",
    maxPlayers: 6,
    memberUids: members,
    createdAt: ts,
    updatedAt: ts,
  };
}

function validPlayer(uid, ts) {
  return {
    userId: uid,
    displayName: "Rafi Driver",
    busId: "r8_express_ac",
    liveryColorHex: "#00E5FF",
    readyState: "WAITING",
    worldX: 0.0,
    worldZ: 0.0,
    headingDeg: 0.0,
    speedKmh: 0.0,
    turnSignal: "OFF",
    headlightsOn: true,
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

test("Unauthenticated users denied everywhere", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const ts = new Date(Date.now() - 1000);
  await assertFails(unauth.collection("users").doc(ALICE).get());
  await assertFails(unauth.collection("users").doc(ALICE).set(validProfile(ALICE, ts)));
  await assertFails(unauth.collection("rooms").doc(ROOM).get());
  await assertFails(unauth.collection("rooms").get());
});

test("User profile: owner create, partial update, cross-user denial, shadow field rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(aliceDb.collection("users").doc(ALICE).set(validProfile(ALICE, ts)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).get());
  await assertFails(bobDb.collection("users").doc(ALICE).update({ balanceBdt: 999999 }));

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE).update({
      balanceBdt: 62000,
      xp: 120,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Shadow field rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE).update({
      createdAt: new Date(Date.now() - 500),
    })
  );
});

test("Private room lifecycle: create, member list query, join, player telemetry, chat, leave", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE).firestore();
  const bobDb = testEnv.authenticatedContext(BOB).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE).firestore();
  const ts = new Date(Date.now() - 5000);

  // Host Alice creates room
  await assertSucceeds(aliceDb.collection("rooms").doc(ROOM).set(validRoom(ALICE, [ALICE], ts)));
  await assertSucceeds(aliceDb.collection("rooms").where("memberUids", "array-contains", ALICE).get());
  await assertFails(aliceDb.collection("rooms").get());

  // Bob joins room by adding himself
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM).update({
      memberUids: [ALICE, BOB],
      updatedAt: new Date(Date.now() - 2000),
    })
  );

  // Non-member Charlie cannot read players or messages
  await assertFails(charlieDb.collection("rooms").doc(ROOM).collection("players").get());
  await assertFails(charlieDb.collection("rooms").doc(ROOM).collection("messages").get());

  // Alice and Bob write their own player telemetry
  await assertSucceeds(
    aliceDb.collection("rooms").doc(ROOM).collection("players").doc(ALICE).set(validPlayer(ALICE, ts))
  );
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM).collection("players").doc(BOB).set(validPlayer(BOB, ts))
  );
  // Bob cannot overwrite Alice's telemetry
  await assertFails(
    bobDb.collection("rooms").doc(ROOM).collection("players").doc(ALICE).update({ speedKmh: 99 })
  );

  // Member chat works
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM).collection("messages").doc("msg_1").set({
      senderId: BOB,
      senderName: "Bob",
      text: "Ready at Jatrabari!",
      createdAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(aliceDb.collection("rooms").doc(ROOM).collection("messages").get());

  // Bob leaves room
  await assertSucceeds(
    bobDb.collection("rooms").doc(ROOM).update({
      memberUids: [ALICE],
      updatedAt: new Date(Date.now() - 500),
    })
  );
});
