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
const CHARLIE_UID = "charlie_uid_789";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTime(msAgo = 2000) {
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write any collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("chats").get());
  await assertFails(unauth.collection("handles").get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Hacker",
      username: "hacker",
      online: true,
      createdAt: pastTime(),
      updatedAt: pastTime(),
    })
  );
});

test("User profile & private PII settings isolation", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = pastTime(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice_g",
      bio: "Google Material 3 fan",
      online: true,
      lastSeenAt: t,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Private settings with email PII
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("settings").set({
      userId: ALICE_UID,
      email: "alice@gmail.com",
      themeMode: "system",
      dynamicColor: true,
      compactBubbles: false,
      chatWallpaper: "default",
      showLastSeen: true,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Bob cannot read Alice's private settings or modify Alice's profile
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("private").doc("settings").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("private").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).update({ displayName: "Hacked" }));

  // Bob cannot list all users unfiltered
  await assertFails(bob.collection("users").get());
  // Bob can get single public profile
  await assertSucceeds(bob.collection("users").doc(ALICE_UID).get());

  // Reject ghost field / @DocumentId id injection
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: pastTime(500),
    })
  );
  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      displayName: "Future Alice",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Public handles directory: discoverable list filter & ownership", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = pastTime(5000);

  await assertSucceeds(
    alice.collection("handles").doc("alice_g").set({
      userId: ALICE_UID,
      username: "alice_g",
      displayName: "Alice",
      discoverable: true,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Filtered query matches rule
  await assertSucceeds(bob.collection("handles").where("discoverable", "==", true).get());
  // Unfiltered query rejected
  await assertFails(bob.collection("handles").get());
  // Bob cannot hijack Alice's handle
  await assertFails(bob.collection("handles").doc("alice_g").update({ displayName: "Bob" }));
});

test("User contacts, folders, and chat_prefs strictly owner-scoped", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = pastTime(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("contacts").doc(BOB_UID).set({
      contactUid: BOB_UID,
      displayName: "Bob",
      username: "bob_dev",
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("folders").doc("folder_work").set({
      userId: ALICE_UID,
      title: "Work",
      iconKey: "work",
      includedTypes: ["group"],
      orderIndex: 0,
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("chat_prefs").doc("saved_alice").set({
      chatId: "saved_alice",
      pinned: true,
      muted: false,
      archived: false,
      lastReadAt: t,
      createdAt: t,
      updatedAt: t,
    })
  );

  await assertFails(bob.collection("users").doc(ALICE_UID).collection("contacts").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("folders").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("chat_prefs").get());
});

test("Direct chat & messages: member isolation, reply/reactions, and query parity", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const t = pastTime(5000);
  const chatId = `dm_${ALICE_UID}_${BOB_UID}`;

  await assertSucceeds(
    alice.collection("chats").doc(chatId).set({
      ownerId: ALICE_UID,
      type: "direct",
      visibility: "private",
      title: "Alice & Bob",
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      memberCount: 2,
      lastMessageText: "",
      createdAt: t,
      updatedAt: t,
    })
  );

  // Query matching Kotlin observeMyChats
  await assertSucceeds(alice.collection("chats").where("memberUids", "array-contains", ALICE_UID).get());
  await assertSucceeds(bob.collection("chats").where("memberUids", "array-contains", BOB_UID).get());
  // Unfiltered query fails
  await assertFails(charlie.collection("chats").get());
  // Charlie cannot read private DM
  await assertFails(charlie.collection("chats").doc(chatId).get());

  // Bob sends a message in the DM
  const msgRef = bob.collection("chats").doc(chatId).collection("messages").doc("msg_1");
  await assertSucceeds(
    msgRef.set({
      chatId,
      senderId: BOB_UID,
      senderName: "Bob",
      visibility: "private",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "text",
      text: "Привет! Как Exlgram Google?",
      reactions: {},
      readByUids: [BOB_UID],
      edited: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Alice observes DM messages using memberUids filter
  await assertSucceeds(
    alice.collection("chats").doc(chatId).collection("messages")
      .where("memberUids", "array-contains", ALICE_UID).get()
  );

  // Alice adds an emoji reaction
  await assertSucceeds(
    alice.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      reactions: { "👍": [ALICE_UID] },
      updatedAt: pastTime(1000),
    })
  );

  // Alice CANNOT edit Bob's message text
  await assertFails(
    alice.collection("chats").doc(chatId).collection("messages").doc("msg_1").update({
      text: "Tampered",
      edited: true,
      updatedAt: pastTime(500),
    })
  );

  // Charlie CANNOT read messages in private DM (unfiltered fails, direct get fails)
  await assertFails(
    charlie.collection("chats").doc(chatId).collection("messages").get()
  );
  await assertFails(
    charlie.collection("chats").doc(chatId).collection("messages").doc("msg_1").get()
  );
  await assertFails(
    charlie.collection("chats").doc(chatId).collection("messages").doc("msg_2").set({
      chatId,
      senderId: CHARLIE_UID,
      senderName: "Charlie",
      visibility: "private",
      memberUids: [ALICE_UID, BOB_UID, CHARLIE_UID],
      messageType: "text",
      text: "Intruder",
      reactions: {},
      readByUids: [CHARLIE_UID],
      edited: false,
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );
});

test("Public Channel: admin-only broadcast, subscriber join/leave, poll vote & reactions", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = pastTime(5000);
  const channelId = "chan_google_news";

  await assertSucceeds(
    alice.collection("chats").doc(channelId).set({
      ownerId: ALICE_UID,
      type: "channel",
      visibility: "public",
      title: "Exlgram News",
      description: "Official updates",
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      memberCount: 1,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Bob discovers public channels
  await assertSucceeds(bob.collection("chats").where("visibility", "==", "public").get());

  // Bob joins public channel (self-only membership delta)
  await assertSucceeds(
    bob.collection("chats").doc(channelId).update({
      memberUids: [ALICE_UID, BOB_UID],
      memberCount: 2,
      updatedAt: pastTime(2000),
    })
  );

  // Bob CANNOT promote himself to admin
  await assertFails(
    bob.collection("chats").doc(channelId).update({
      adminUids: [ALICE_UID, BOB_UID],
      updatedAt: pastTime(1500),
    })
  );

  // Alice (admin) posts a poll in the channel
  await assertSucceeds(
    alice.collection("chats").doc(channelId).collection("messages").doc("post_1").set({
      chatId: channelId,
      senderId: ALICE_UID,
      senderName: "Exlgram News",
      visibility: "public",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "poll",
      text: "Нравится дизайн Material 3?",
      pollQuestion: "Нравится дизайн Material 3?",
      pollOptions: ["Да, супер!", "Нормально"],
      pollVotes: {},
      reactions: {},
      readByUids: [ALICE_UID],
      edited: false,
      createdAt: pastTime(1000),
      updatedAt: pastTime(1000),
    })
  );

  // Bob (subscriber, non-admin) CANNOT post in channel
  await assertFails(
    bob.collection("chats").doc(channelId).collection("messages").doc("post_bob").set({
      chatId: channelId,
      senderId: BOB_UID,
      senderName: "Bob",
      visibility: "public",
      memberUids: [ALICE_UID, BOB_UID],
      messageType: "text",
      text: "Spam post",
      reactions: {},
      readByUids: [BOB_UID],
      edited: false,
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );

  // Bob CAN read channel posts & vote on the poll
  await assertSucceeds(
    bob.collection("chats").doc(channelId).collection("messages").where("visibility", "==", "public").get()
  );
  await assertSucceeds(
    bob.collection("chats").doc(channelId).collection("messages").doc("post_1").update({
      pollVotes: { "0": [BOB_UID] },
      reactions: { "🔥": [BOB_UID] },
      updatedAt: pastTime(200),
    })
  );

  // Bob CAN boost public channel (+1)
  await assertSucceeds(
    bob.collection("chats").doc(channelId).update({
      boostCount: 1,
      updatedAt: pastTime(100),
    })
  );
});

test("Exl premium wallet anti-cheat, Admin RBAC, and Email Spoofing test", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const spoofedFounder = testEnv.authenticatedContext("spoof_uid", {
    email: "roman.stream2026@gmail.com",
    email_verified: false,
  }).firestore();
  const verifiedFounder = testEnv.authenticatedContext("founder_uid", {
    email: "roman.stream2026@gmail.com",
    email_verified: true,
  }).firestore();
  const t = pastTime(5000);

  // Alice creates her profile
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice_g",
      online: true,
      roleBadge: "user",
      premiumActive: false,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Alice CANNOT self-escalate roleBadge to dev or admin
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      roleBadge: "dev",
      updatedAt: pastTime(1000),
    })
  );

  // Alice CANNOT create wallet with arbitrary inflated exlBalance
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("wallet").set({
      userId: ALICE_UID,
      exlBalance: 999999,
      vaultUnlocked: true,
      activePlan: "free",
      activeBadge: "sparkle",
      unlockedPerks: [],
      createdAt: t,
      updatedAt: t,
    })
  );

  // Alice CAN unlock her wallet once for the 500 starter bonus and spend downward
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("wallet").set({
      userId: ALICE_UID,
      exlBalance: 500,
      vaultUnlocked: true,
      activePlan: "free",
      activeBadge: "sparkle",
      unlockedPerks: [],
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("wallet").update({
      exlBalance: 400,
      activePlan: "exl_premium",
      updatedAt: pastTime(500),
    })
  );
  // Alice CANNOT inflate her own balance upward
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("wallet").update({
      exlBalance: 10000,
      updatedAt: pastTime(200),
    })
  );

  // Email spoofing test: unverified founder email MUST be denied admin listing/granting
  await assertFails(spoofedFounder.collection("users").get());
  await assertFails(
    spoofedFounder.collection("users").doc(ALICE_UID).collection("private").doc("wallet").update({
      exlBalance: 5000,
      updatedAt: pastTime(100),
    })
  );

  // Verified founder (roman.stream2026@gmail.com + email_verified: true) CAN list users and grant Exl premium
  await assertSucceeds(verifiedFounder.collection("users").get());
  await assertSucceeds(
    verifiedFounder.collection("users").doc(ALICE_UID).collection("private").doc("wallet").update({
      exlBalance: 1400,
      updatedAt: pastTime(50),
    })
  );
  await assertSucceeds(
    verifiedFounder.collection("users").doc(ALICE_UID).update({
      roleBadge: "admin",
      updatedAt: pastTime(50),
    })
  );
});

test("Phase 3: avatarBase64, emojiStatus, compact settings, and group management", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = pastTime(5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      username: "alice_g",
      online: true,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    alice.collection("handles").doc("alice_g").set({
      userId: ALICE_UID,
      username: "alice_g",
      displayName: "Alice",
      discoverable: true,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("settings").set({
      userId: ALICE_UID,
      themeMode: "system",
      dynamicColor: false,
      compactBubbles: true,
      compactMode: true,
      motionEffects: false,
      chatWallpaper: "google_aurora",
      blurLevel: "medium",
      showLastSeen: true,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Batch update avatarBase64 and emojiStatus on profile + handle
  const profileBatch = alice.batch();
  profileBatch.update(alice.collection("users").doc(ALICE_UID), {
    avatarBase64: "ZGF0YQ==",
    emojiStatus: "🚀",
    updatedAt: pastTime(1000),
  });
  profileBatch.update(alice.collection("handles").doc("alice_g"), {
    avatarBase64: "ZGF0YQ==",
    emojiStatus: "🚀",
    updatedAt: pastTime(1000),
  });
  await assertSucceeds(profileBatch.commit());

  // Update compactMode & motionEffects
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("settings").update({
      compactMode: false,
      motionEffects: true,
      updatedAt: pastTime(800),
    })
  );

  // Group management: Alice creates group, adds Bob, updates metadata; Bob (non-admin) cannot rename group
  const groupId = "grp_compact_test";
  await assertSucceeds(
    alice.collection("chats").doc(groupId).set({
      ownerId: ALICE_UID,
      type: "group",
      visibility: "private",
      title: "Команда Exlgram",
      memberUids: [ALICE_UID],
      adminUids: [ALICE_UID],
      memberNames: { [ALICE_UID]: "Alice" },
      memberCount: 1,
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    alice.collection("chats").doc(groupId).update({
      memberUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      memberCount: 2,
      updatedAt: pastTime(600),
    })
  );
  await assertFails(
    bob.collection("chats").doc(groupId).update({
      title: "Hacked Group",
      updatedAt: pastTime(400),
    })
  );
  await assertSucceeds(
    alice.collection("chats").doc(groupId).update({
      title: "Exlgram Devs",
      description: "Компактный рабочий чат",
      updatedAt: pastTime(300),
    })
  );
});

test("Phase 3: 24h Stories publish, view, react, and owner-only delete", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const t = pastTime(3000);
  const storyRef = alice.collection("stories").doc("story_1");

  await assertSucceeds(
    storyRef.set({
      userId: ALICE_UID,
      authorName: "Alice",
      authorUsername: "alice_g",
      caption: "Быстрый Material 3!",
      accentColor: "blue",
      viewedByUids: [ALICE_UID],
      reactions: {},
      createdAt: t,
    })
  );

  // Bob lists stories, marks viewed, and adds reaction
  await assertSucceeds(bob.collection("stories").get());
  await assertSucceeds(
    bob.collection("stories").doc("story_1").update({
      viewedByUids: [ALICE_UID, BOB_UID],
      reactions: { "🔥": [BOB_UID] },
    })
  );

  // Bob CANNOT tamper with Alice's story caption or delete it
  await assertFails(
    bob.collection("stories").doc("story_1").update({
      caption: "Hacked story",
    })
  );
  await assertFails(bob.collection("stories").doc("story_1").delete());

  // Alice CAN delete her story
  await assertSucceeds(storyRef.delete());
});

test("Phase 3: Exl premium gifts atomic send and claim, plus anti-minting protection", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlie = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const t = pastTime(5000);
  const chatId = `dm_${ALICE_UID}_${BOB_UID}`;

  // Setup Alice & Bob wallets + DM chat
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("private").doc("wallet").set({
      userId: ALICE_UID,
      exlBalance: 500,
      vaultUnlocked: true,
      activePlan: "free",
      activeBadge: "sparkle",
      unlockedPerks: [],
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    bob.collection("users").doc(BOB_UID).collection("private").doc("wallet").set({
      userId: BOB_UID,
      exlBalance: 0,
      vaultUnlocked: false,
      activePlan: "free",
      activeBadge: "sparkle",
      unlockedPerks: [],
      createdAt: t,
      updatedAt: t,
    })
  );
  await assertSucceeds(
    alice.collection("chats").doc(chatId).set({
      ownerId: ALICE_UID,
      type: "direct",
      visibility: "private",
      title: "Alice & Bob",
      memberUids: [ALICE_UID, BOB_UID],
      adminUids: [ALICE_UID, BOB_UID],
      memberNames: { [ALICE_UID]: "Alice", [BOB_UID]: "Bob" },
      memberCount: 2,
      createdAt: t,
      updatedAt: t,
    })
  );

  // Alice CANNOT mint a gift without deducting her wallet
  await assertFails(
    alice.collection("gifts").doc("fake_gift").set({
      chatId,
      senderUid: ALICE_UID,
      senderName: "Alice",
      recipientUid: BOB_UID,
      memberUids: [ALICE_UID, BOB_UID],
      amount: 100,
      claimed: false,
      createdAt: pastTime(2000),
    })
  );

  // Alice sends 150 Exl gift atomically via WriteBatch
  const giftRef = alice.collection("gifts").doc("gift_1");
  const msgRef = alice.collection("chats").doc(chatId).collection("messages").doc("gift_msg_1");
  const sendBatch = alice.batch();
  sendBatch.update(alice.collection("users").doc(ALICE_UID).collection("private").doc("wallet"), {
    exlBalance: 350,
    updatedAt: pastTime(1500),
  });
  sendBatch.set(giftRef, {
    chatId,
    senderUid: ALICE_UID,
    senderName: "Alice",
    recipientUid: BOB_UID,
    memberUids: [ALICE_UID, BOB_UID],
    amount: 150,
    note: "С праздником!",
    claimed: false,
    createdAt: pastTime(1500),
  });
  sendBatch.set(msgRef, {
    chatId,
    senderId: ALICE_UID,
    senderName: "Alice",
    visibility: "private",
    memberUids: [ALICE_UID, BOB_UID],
    messageType: "gift",
    text: "Подарок 150 Exl premium",
    giftId: "gift_1",
    giftAmount: 150,
    silent: false,
    reactions: {},
    readByUids: [ALICE_UID],
    edited: false,
    createdAt: pastTime(1500),
    updatedAt: pastTime(1500),
  });
  sendBatch.update(alice.collection("chats").doc(chatId), {
    lastMessageText: "🎁 Подарок: 150 Exl premium",
    lastMessageSenderId: ALICE_UID,
    lastMessageSenderName: "Alice",
    lastMessageAt: pastTime(1500),
    updatedAt: pastTime(1500),
  });
  await assertSucceeds(sendBatch.commit());

  // Charlie cannot read or claim the gift
  await assertFails(charlie.collection("gifts").doc("gift_1").get());
  await assertFails(
    charlie.collection("gifts").doc("gift_1").update({
      claimed: true,
      claimedAt: pastTime(1000),
    })
  );

  // Bob CANNOT inflate his wallet directly without claiming the gift
  await assertFails(
    bob.collection("users").doc(BOB_UID).collection("private").doc("wallet").update({
      exlBalance: 150,
      lastClaimedGiftId: "gift_1",
      updatedAt: pastTime(1000),
    })
  );

  // Bob claims the gift atomically via WriteBatch
  const claimBatch = bob.batch();
  claimBatch.update(bob.collection("gifts").doc("gift_1"), {
    claimed: true,
    claimedAt: pastTime(900),
  });
  claimBatch.update(bob.collection("users").doc(BOB_UID).collection("private").doc("wallet"), {
    exlBalance: 150,
    lastClaimedGiftId: "gift_1",
    updatedAt: pastTime(900),
  });
  await assertSucceeds(claimBatch.commit());

  // Bob CANNOT re-claim the already claimed gift
  const reclaimBatch = bob.batch();
  reclaimBatch.update(bob.collection("gifts").doc("gift_1"), {
    claimed: true,
    claimedAt: pastTime(500),
  });
  reclaimBatch.update(bob.collection("users").doc(BOB_UID).collection("private").doc("wallet"), {
    exlBalance: 300,
    lastClaimedGiftId: "gift_1",
    updatedAt: pastTime(500),
  });
  await assertFails(reclaimBatch.commit());
});


