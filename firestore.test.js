const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ROOT_OWNER_UID = "root_owner_uid";
const ROOT_OWNER_EMAIL = "jankovicadzintra@gmail.com";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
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

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("friendCodes").doc("DH-1111").get());
  await assertFails(unauth.collection("rooms").doc("DHABCD").get());
  await assertFails(
    unauth.collection("friendships").where("memberUids", "array-contains", ALICE_UID).get()
  );
  await assertFails(
    unauth.collection("roomInvites").where("recipientUid", "==", ALICE_UID).get()
  );
});

test("Users can manage only their own profile (no cross-user read or email hijack)", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTime();

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      email: "alice@example.com",
      displayName: "Alice",
      friendCode: "DH-1111",
      coins: 500,
      equippedSkinId: "drifter",
      quickItemId: "flare",
      totalEscapes: 0,
      totalMatches: 0,
      totalKillsAsMonster: 0,
      totalCoinsEarned: 500,
      unlockedLevelIds: ["sector_1", "sector_2", "sector_3"],
      ownedSkinIds: ["drifter"],
      inventory: { battery: 2, medkit: 1, flare: 1 },
      soundEnabled: true,
      hapticsEnabled: true,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can partial update her coins and name
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "AliceV",
      coins: 650,
      updatedAt: pastTime(1000),
    })
  );

  // Bob cannot read or mutate Alice's profile
  await assertFails(bob.collection("users").doc(ALICE_UID).get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ coins: 0, updatedAt: pastTime(1000) }));

  // Future timestamp rejected
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      coins: 700,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Friend code lookup cards allow exact-match get without list scraping", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    alice.collection("friendCodes").doc("DH-1111").set({
      userId: ALICE_UID,
      displayName: "Alice",
      friendCode: "DH-1111",
      skinId: "drifter",
      presence: "ONLINE",
      updatedAt: pastTime(),
    })
  );

  // Bob can look up Alice by exact friend code
  await assertSucceeds(bob.collection("friendCodes").doc("DH-1111").get());
  // Bob cannot list/scrape all friend codes
  await assertFails(bob.collection("friendCodes").get());
  // Bob cannot overwrite Alice's friend code card
  await assertFails(
    bob.collection("friendCodes").doc("DH-1111").update({
      displayName: "Spoofed",
      updatedAt: pastTime(500),
    })
  );
});

test("Owner grants: only root or delegated owners can grant/revoke", async () => {
  const root = testEnv.authenticatedContext(ROOT_OWNER_UID, {
    email: ROOT_OWNER_EMAIL,
    email_verified: true,
  }).firestore();
  const spoofedRoot = testEnv.authenticatedContext("spoof_uid", {
    email: ROOT_OWNER_EMAIL,
    email_verified: false,
  }).firestore();
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();

  // Spoofed unverified email cannot grant owner
  await assertFails(
    spoofedRoot.collection("ownerGrants").doc(ALICE_UID).set({
      targetUid: ALICE_UID,
      displayName: "Alice",
      friendCode: "DH-1111",
      grantedByUid: "spoof_uid",
      createdAt: pastTime(),
    })
  );

  // Alice cannot grant herself owner
  await assertFails(
    alice.collection("ownerGrants").doc(ALICE_UID).set({
      targetUid: ALICE_UID,
      displayName: "Alice",
      friendCode: "DH-1111",
      grantedByUid: ALICE_UID,
      createdAt: pastTime(),
    })
  );

  // Root owner grants Alice owner access
  await assertSucceeds(
    root.collection("ownerGrants").doc(ALICE_UID).set({
      targetUid: ALICE_UID,
      displayName: "Alice",
      friendCode: "DH-1111",
      grantedByUid: ROOT_OWNER_UID,
      createdAt: pastTime(),
    })
  );

  // Alice can read her own grant & now delegate to Bob
  await assertSucceeds(alice.collection("ownerGrants").doc(ALICE_UID).get());
  await assertSucceeds(
    alice.collection("ownerGrants").doc(BOB_UID).set({
      targetUid: BOB_UID,
      displayName: "Bob",
      friendCode: "DH-2222",
      grantedByUid: ALICE_UID,
      createdAt: pastTime(),
    })
  );
});

test("Friendships: request, accept by recipient only, filtered list, delete", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const pairId = `${ALICE_UID}_${BOB_UID}`;
  const now = pastTime();

  await assertSucceeds(
    alice.collection("friendships").doc(pairId).set({
      memberUids: [ALICE_UID, BOB_UID],
      requesterUid: ALICE_UID,
      recipientUid: BOB_UID,
      requesterName: "Alice",
      requesterCode: "DH-1111",
      requesterSkinId: "drifter",
      recipientName: "Bob",
      recipientCode: "DH-2222",
      recipientSkinId: "plague",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-accept her own outgoing request
  await assertFails(
    alice.collection("friendships").doc(pairId).update({
      status: "ACCEPTED",
      updatedAt: pastTime(1000),
    })
  );

  // Bob accepts
  await assertSucceeds(
    bob.collection("friendships").doc(pairId).update({
      status: "ACCEPTED",
      updatedAt: pastTime(1000),
    })
  );

  // Filtered query succeeds for Bob; unfiltered fails; Charlie cannot read
  await assertSucceeds(
    bob.collection("friendships").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(charlie.collection("friendships").get());
  await assertFails(charlie.collection("friendships").doc(pairId).get());

  // Either member can remove friendship
  await assertSucceeds(alice.collection("friendships").doc(pairId).delete());
});

test("Multiplayer rooms: create, join, update own state only, send chat, monster takeover", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTime();

  await assertSucceeds(
    alice.collection("rooms").doc("DH7K2X").set({
      roomCode: "DH7K2X",
      hostUid: ALICE_UID,
      levelId: "sector_1",
      status: "LOBBY",
      memberUids: [ALICE_UID],
      memberStates: {
        [ALICE_UID]: {
          displayName: "Alice",
          skinId: "drifter",
          role: "SURVIVOR",
          ready: true,
          x: 160,
          y: 160,
          angle: 0,
          hp: 100,
          flashlightOn: true,
          speaking: false,
          eliminated: false,
        },
      },
      recentMessages: [],
      monsterUid: "",
      monsterArchetypeId: "hollow_nurse",
      ownerBroadcast: "",
      monsterSpeedMult: 1.0,
      monstersFrozen: false,
      monstersEnraged: false,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob joins by room code
  await assertSucceeds(
    bob.collection("rooms").doc("DH7K2X").update({
      memberUids: [ALICE_UID, BOB_UID],
      [`memberStates.${BOB_UID}`]: {
        displayName: "Bob",
        skinId: "plague",
        role: "SURVIVOR",
        ready: true,
        x: 190,
        y: 160,
        angle: 0,
        hp: 100,
        flashlightOn: true,
        speaking: false,
        eliminated: false,
      },
      updatedAt: pastTime(2000),
    })
  );

  // Bob can update ONLY his own state entry
  await assertSucceeds(
    bob.collection("rooms").doc("DH7K2X").update({
      [`memberStates.${BOB_UID}.x`]: 240,
      [`memberStates.${BOB_UID}.y`]: 210,
      updatedAt: pastTime(1000),
    })
  );

  // Bob CANNOT spoof Alice's state entry
  await assertFails(
    bob.collection("rooms").doc("DH7K2X").update({
      [`memberStates.${ALICE_UID}.hp`]: 0,
      updatedAt: pastTime(500),
    })
  );

  // Bob can send room chat message
  await assertSucceeds(
    bob.collection("rooms").doc("DH7K2X").update({
      recentMessages: [
        {
          id: "m1",
          senderUid: BOB_UID,
          senderName: "Bob",
          text: "On my way to generator!",
          channel: "SQUAD",
          ownerBadge: false,
          timestampLabel: "12:00",
        },
      ],
      updatedAt: pastTime(400),
    })
  );

  // Host (Alice) starts game and assigns herself as monster
  await assertSucceeds(
    alice.collection("rooms").doc("DH7K2X").update({
      status: "IN_GAME",
      monsterUid: ALICE_UID,
      monsterArchetypeId: "pale_wendigo",
      updatedAt: pastTime(200),
    })
  );

  // Room list query with memberUids array-contains succeeds
  await assertSucceeds(
    bob.collection("rooms").where("memberUids", "array-contains", BOB_UID).get()
  );
  // Unfiltered room list fails
  await assertFails(bob.collection("rooms").get());
});

test("Room invites: send, read scoped, accept by recipient only", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = pastTime();

  await assertSucceeds(
    alice.collection("roomInvites").doc("inv_1").set({
      senderUid: ALICE_UID,
      senderName: "Alice",
      recipientUid: BOB_UID,
      roomCode: "DH7K2X",
      levelId: "sector_1",
      levelName: "Blackwood Asylum",
      status: "PENDING",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bob.collection("roomInvites").where("recipientUid", "==", BOB_UID).get()
  );
  await assertFails(charlie.collection("roomInvites").doc("inv_1").get());
  await assertSucceeds(
    bob.collection("roomInvites").doc("inv_1").update({
      status: "ACCEPTED",
      updatedAt: pastTime(500),
    })
  );
  await assertFails(
    alice.collection("roomInvites").doc("inv_1").update({
      status: "DECLINED",
      updatedAt: pastTime(400),
    })
  );
});
