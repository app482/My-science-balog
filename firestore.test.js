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

test("Unauthenticated user: cannot read or write posts or bookmarks", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 2000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("posts").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("posts").doc("post_1").set({
      userId: ALICE_UID,
      title: "जल चक्र",
      content: "पानी भाप बनकर बादल बनाता है।",
      category: "EARTH",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());
});

test("Owner: valid Kotlin post create, ordered list, partial update, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const postsRef = aliceDb.collection("users").doc(ALICE_UID).collection("posts");
  const created = new Date(Date.now() - 10000);

  // Empty subcollection list must succeed
  await assertSucceeds(postsRef.orderBy("createdAt", "desc").get());

  // Mirror ScienceBlogRepository.publishPost payload (no @DocumentId `id` key)
  await assertSucceeds(
    postsRef.doc("post_1").set({
      userId: ALICE_UID,
      title: "अंतरिक्ष के बारे में",
      content: "अंतरिक्ष में अनेक ग्रह, तारे और आकाशगंगाएँ मौजूद हैं।",
      category: "SPACE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Mirror ScienceBlogRepository.observeUserPosts query
  await assertSucceeds(postsRef.orderBy("createdAt", "desc").get());

  // Mirror ScienceBlogRepository.updatePost partial update
  await assertSucceeds(
    postsRef.doc("post_1").update({
      title: "अंतरिक्ष और सौरमंडल",
      content: "सूर्य के चारों ओर आठ ग्रह परिक्रमा करते हैं।",
      category: "SPACE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Mirror ScienceBlogRepository.deletePost
  await assertSucceeds(postsRef.doc("post_1").delete());
});

test("Validation & immutability: rejects extra id field, invalid category, oversized title, future timestamp, and createdAt mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const postsRef = aliceDb.collection("users").doc(ALICE_UID).collection("posts");
  const created = new Date(Date.now() - 10000);

  // Reject `@DocumentId` id field inside document payload
  await assertFails(
    postsRef.doc("post_with_id").set({
      id: "post_with_id",
      userId: ALICE_UID,
      title: "Valid Title",
      content: "Valid Content",
      category: "GENERAL",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject invalid category enum
  await assertFails(
    postsRef.doc("post_bad_cat").set({
      userId: ALICE_UID,
      title: "Valid Title",
      content: "Valid Content",
      category: "UNKNOWN_CATEGORY",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject oversized title (> 120 chars)
  await assertFails(
    postsRef.doc("post_long_title").set({
      userId: ALICE_UID,
      title: "a".repeat(121),
      content: "Valid Content",
      category: "PHYSICS",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp (> request.time)
  await assertFails(
    postsRef.doc("post_future").set({
      userId: ALICE_UID,
      title: "Future Post",
      content: "Valid Content",
      category: "PHYSICS",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Create valid post then reject createdAt / userId mutation on update
  await assertSucceeds(
    postsRef.doc("post_imm").set({
      userId: ALICE_UID,
      title: "Initial",
      content: "Initial body",
      category: "BIOLOGY",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    postsRef.doc("post_imm").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    postsRef.doc("post_imm").update({
      userId: BOB_UID,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read, list, create, update, or delete Alice's posts", async () => {
  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("users").doc(ALICE_UID).collection("posts").doc("alice_post").set({
      userId: ALICE_UID,
      title: "Alice Science Blog",
      content: "Alice private draft",
      category: "EARTH",
      createdAt: new Date(Date.now() - 10000),
      updatedAt: new Date(Date.now() - 10000),
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const alicePostsAsBob = bobDb.collection("users").doc(ALICE_UID).collection("posts");

  await assertFails(alicePostsAsBob.get());
  await assertFails(alicePostsAsBob.doc("alice_post").get());
  await assertFails(
    alicePostsAsBob.doc("alice_post").update({
      title: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(alicePostsAsBob.doc("alice_post").delete());
  await assertFails(
    alicePostsAsBob.doc("bob_injected").set({
      userId: BOB_UID,
      title: "Injected",
      content: "Injected body",
      category: "SPACE",
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Fact bookmarks: owner create, list, delete succeed; update and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 2000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("fact_sun").set({
      userId: ALICE_UID,
      factId: "fact_sun",
      createdAt: past,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").get());

  // Mismatched factId vs doc ID fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("fact_water").set({
      userId: ALICE_UID,
      factId: "fact_sun",
      createdAt: past,
    })
  );

  // Update is forbidden on bookmarks
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("fact_sun").update({
      factId: "fact_water",
    })
  );

  // Bob cannot read or delete Alice's bookmark
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("fact_sun").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("fact_sun").delete());

  // Owner delete succeeds
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("bookmarks").doc("fact_sun").delete());
});
