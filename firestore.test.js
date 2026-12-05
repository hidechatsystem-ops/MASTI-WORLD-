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
const CHARLIE_UID = "charlie_789";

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

test("Unauthenticated users are denied across all collections", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("public_profiles").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("videos").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("stories").where("visibility", "==", "public").get());
  await assertFails(unauthDb.collection("game_rooms").where("status", "==", "waiting").get());
  await assertFails(unauthDb.collection("watch_rooms").where("status", "==", "active").get());
  await assertFails(unauthDb.collection("reports").where("reporterId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("chats").where("participantUids", "array-contains", ALICE_UID).get());
});

test("Users cannot self-escalate to admin or premium membershipTier", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  // Reject creating user with role = 'admin'
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      photoURL: "",
      privateAccount: false,
      friendRequestPolicy: "everyone",
      restrictUnknownDms: true,
      contentModerationEnabled: true,
      darkThemeEnabled: true,
      highScore: 0,
      role: "admin",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject creating /admins/{uid}
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ active: true }));

  // Valid member creation
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      uid: ALICE_UID,
      displayName: "Alice",
      email: "alice@example.com",
      photoURL: "",
      privateAccount: false,
      friendRequestPolicy: "everyone",
      restrictUnknownDms: true,
      contentModerationEnabled: true,
      darkThemeEnabled: true,
      highScore: 420,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject self-updating membershipTier or role
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      membershipTier: "premium",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "admin",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Public profiles: owner can create/update without PII, private profiles hidden from others", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertFails(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice_masti",
      bio: "Creator",
      avatarKey: "emblem",
      visibility: "public",
      postsCount: 0,
      followersCount: 12,
      followingCount: 5,
      privateAccount: false,
      email: "alice@example.com",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice_masti",
      bio: "Creator & gamer",
      avatarKey: "emblem",
      visibility: "public",
      postsCount: 0,
      followersCount: 12,
      followingCount: 5,
      privateAccount: false,
      profileTheme: "obsidian_neon",
      profileFrame: "neon_halo",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("public_profiles").where("visibility", "==", "public").get()
  );
  await assertFails(bobDb.collection("public_profiles").get());

  await assertSucceeds(
    aliceDb.collection("public_profiles").doc(ALICE_UID).update({
      privateAccount: true,
      visibility: "private",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("public_profiles").doc(ALICE_UID).get());
});

test("Stories enforce Close Friends audience gating", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("stories").doc("story_cf").set({
      userId: ALICE_UID,
      creatorUsername: "alice_masti",
      creatorDisplayName: "Alice",
      avatarKey: "emblem",
      caption: "Close friends jam",
      mediaKey: "creator_vibe",
      storyType: "vibe",
      closeFriendsOnly: true,
      audienceUids: [ALICE_UID, BOB_UID],
      visibility: "close_friends",
      reactionsCount: 0,
      expiresAtMs: Date.now() + 86400000,
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(bobDb.collection("stories").doc("story_cf").get());
  await assertFails(charlieDb.collection("stories").doc("story_cf").get());
});

test("Videos, comments, and saved videos enforce ownership & visibility", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("videos").doc("vid_1").set({
      userId: ALICE_UID,
      creatorUsername: "alice_masti",
      creatorDisplayName: "Alice",
      title: "Neon Dance Drop",
      caption: "Friday night Masti!",
      category: "dance",
      visibility: "public",
      ownershipConfirmed: true,
      likesCount: 0,
      viewsCount: 1,
      thumbnailKey: "neon_stage",
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("videos").doc("vid_1").collection("comments").doc("c1").set({
      videoId: "vid_1",
      videoOwnerId: ALICE_UID,
      videoVisibility: "public",
      userId: BOB_UID,
      authorUsername: "bob_456",
      authorDisplayName: "Bob",
      text: "Fire moves!",
      reactionEmoji: "🔥",
      createdAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("saved_videos").doc("vid_1").set({
      videoId: "vid_1",
      title: "Neon Dance Drop",
      creatorUsername: "alice_masti",
      thumbnailKey: "neon_stage",
      category: "dance",
      createdAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("saved_videos").get()
  );
});

test("Multiplayer game rooms & watch rooms isolate participants and lock finished games", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("game_rooms").doc("room_1").set({
      roomCode: "MASTI1",
      gameType: "tic_tac_toe",
      hostUid: ALICE_UID,
      hostName: "Alice",
      guestUid: "",
      guestName: "",
      participantUids: [ALICE_UID],
      board: ["", "", "", "", "", "", "", "", ""],
      turnUid: ALICE_UID,
      status: "waiting",
      winnerUid: "",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob joins
  await assertSucceeds(
    bobDb.collection("game_rooms").doc("room_1").update({
      guestUid: BOB_UID,
      guestName: "Bob",
      participantUids: [ALICE_UID, BOB_UID],
      status: "active",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Charlie cannot move in active Alice-Bob game
  await assertFails(
    charlieDb.collection("game_rooms").doc("room_1").update({
      board: ["X", "", "", "", "", "", "", "", ""],
      turnUid: BOB_UID,
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Alice finishes game
  await assertSucceeds(
    aliceDb.collection("game_rooms").doc("room_1").update({
      board: ["X", "X", "X", "", "", "", "", "", ""],
      status: "finished",
      winnerUid: ALICE_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Terminal state lock: finished game cannot be altered
  await assertFails(
    bobDb.collection("game_rooms").doc("room_1").update({
      winnerUid: BOB_UID,
      updatedAt: new Date(),
    })
  );

  // Watch Together room
  await assertSucceeds(
    aliceDb.collection("watch_rooms").doc("wr_1").set({
      roomCode: "SYNC9",
      title: "Synthwave Party",
      hostUid: ALICE_UID,
      hostName: "Alice",
      videoId: "vid_1",
      videoTitle: "Neon Dance Drop",
      videoCategory: "dance",
      thumbnailKey: "neon_stage",
      playing: true,
      positionMs: 12000,
      status: "active",
      participantUids: [ALICE_UID],
      participantNames: ["Alice"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(
    bobDb.collection("watch_rooms").doc("wr_1").update({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: ["Alice", "Bob"],
      updatedAt: new Date(Date.now() - 300),
    })
  );
});

test("Server-provisioned admins can read/moderate reports; regular users cannot", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "video",
      targetId: "vid_1",
      reason: "Spam or misleading",
      details: "Test details",
      status: "submitted",
      createdAt: now,
    })
  );

  // Bob (non-admin) cannot read or review Alice's report
  await assertFails(bobDb.collection("reports").doc("rep_1").get());
  await assertFails(bobDb.collection("reports").doc("rep_1").update({ status: "reviewed" }));

  // Grant Bob admin via server/admin context (rules disabled)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(BOB_UID).set({ grantedBy: "server" });
  });

  // Now Bob (server-verified admin) can read and moderate the report
  await assertSucceeds(bobDb.collection("reports").doc("rep_1").get());
  await assertSucceeds(bobDb.collection("reports").doc("rep_1").update({ status: "reviewed" }));
});

test("Friend requests & group/direct chats isolate participants", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const now = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").set({
      participantUids: [ALICE_UID, BOB_UID],
      participantNames: ["Alice", "Bob"],
      lastMessage: "Hey!",
      unknownSender: false,
      groupChat: false,
      groupTitle: "",
      pinnedByUids: [],
      typingUids: [],
      createdAt: now,
      updatedAt: now,
    })
  );

  await assertSucceeds(
    bobDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").set({
      senderId: BOB_UID,
      senderName: "Bob",
      text: "Ready!",
      participantUids: [ALICE_UID, BOB_UID],
      messageType: "text",
      mediaLabel: "",
      voiceDurationSec: 0,
      replyToMessageId: "",
      replyToPreview: "",
      reactionEmoji: "",
      readByUids: [BOB_UID],
      createdAt: new Date(Date.now() - 500),
    })
  );

  // Alice adds reaction & read receipt
  await assertSucceeds(
    aliceDb.collection("chats").doc("chat_ab").collection("messages").doc("msg_1").update({
      reactionEmoji: "💜",
      readByUids: [BOB_UID, ALICE_UID],
    })
  );

  // Charlie cannot access chat or messages
  await assertFails(charlieDb.collection("chats").doc("chat_ab").get());
  await assertFails(charlieDb.collection("chats").doc("chat_ab").collection("messages").get());
});

test("Instagram Reels enforce public read for published and admin-only creation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice (non-admin) cannot create an instagram reel
  await assertFails(
    aliceDb.collection("instagramReels").doc("reel_1").set({
      url: "https://www.instagram.com/reel/C_test123/",
      status: "published",
      category: "Entertainment",
      title: "Test Reel",
      caption: "Awesome Reel",
      addedBy: ALICE_UID,
      likesCount: 0,
      viewsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Grant Bob admin
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(BOB_UID).set({ grantedBy: "server" });
  });

  // Bob (admin) can create published reel
  await assertSucceeds(
    bobDb.collection("instagramReels").doc("reel_1").set({
      url: "https://www.instagram.com/reel/C_test123/",
      status: "published",
      category: "Entertainment",
      title: "Test Reel",
      caption: "Awesome Reel",
      addedBy: BOB_UID,
      likesCount: 0,
      viewsCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice can read published reel
  await assertSucceeds(aliceDb.collection("instagramReels").doc("reel_1").get());
  await assertSucceeds(aliceDb.collection("instagramReels").where("status", "==", "published").get());
});

