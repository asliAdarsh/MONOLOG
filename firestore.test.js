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

test("Unauthenticated user cannot read or write any MONOLOG collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("mediaStates").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("playlists").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_1")
      .set({
        userId: ALICE_UID,
        mediaId: "mov_1",
        statusTag: "Watching",
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("Owner can create and partially update profile, mediaState, playlist, discussion, and comments", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // User profile & prefs
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Elena Vance",
      handle: "@elenavance",
      bio: "Noir cinema & slow-burn sci-fi.",
      favoriteMedium: "Movie",
      theme: "DARK",
      viewMode: "GRID",
      grayscaleArtwork: true,
      compactDensity: false,
      defaultSort: "DEFAULT",
      reduceMotion: false,
      fontScale: 1.0,
      blurSpoilers: true,
      hideRatingsOnCards: false,
      aiMatchThreshold: 40,
      aiIncludePlanToWatch: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      theme: "OLED",
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      theme: "LAVENDER",
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      theme: "BEIGE",
      updatedAt: updated,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      theme: "NEON_INVALID",
      updatedAt: updated,
    })
  );

  // MediaState create & partial update (omitting null fields)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_stalker")
      .set({
        userId: ALICE_UID,
        mediaId: "mov_stalker",
        statusTag: "Watching",
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_stalker")
      .update({
        statusTag: "Finished",
        rating: 9,
        reviewText: "Hypnotic pacing and unforgettable framing.",
        updatedAt: updated,
      })
  );

  // Playlist create & reorder update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_late_night")
      .set({
        userId: ALICE_UID,
        name: "Late Night Thrillers",
        sortMode: "CUSTOM",
        mediaIds: ["mov_stalker", "ani_monster"],
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("playlists")
      .doc("pl_late_night")
      .update({
        mediaIds: ["ani_monster", "mov_stalker"],
        updatedAt: updated,
      })
  );

  // Discussion & nested comment
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("discussions")
      .doc("disc_1")
      .set({
        userId: ALICE_UID,
        mediaId: "mov_stalker",
        mediaType: "Movie",
        title: "The Room as an emotional mirror",
        body: "How does the Zone reflect desire vs intent?",
        authorName: "Elena Vance",
        hasSpoiler: false,
        upvoteCount: 1,
        upvotedByUser: true,
        replyCount: 0,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("discussions")
      .doc("disc_1")
      .collection("comments")
      .doc("c_1")
      .set({
        userId: ALICE_UID,
        mediaId: "mov_stalker",
        authorName: "Elena Vance",
        body: "The monochrome prologue sets the entire thesis.",
        hasSpoiler: false,
        likeCount: 0,
        likedByUser: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Snapshot
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("snapshots")
      .doc("snap_1")
      .set({
        userId: ALICE_UID,
        label: "Manual Snapshot",
        payloadJson: "{}",
        itemCount: 1,
        playlistCount: 1,
        createdAt: created,
      })
  );
});

test("Rejects cross-user reads/writes, ghost fields, immutable createdAt edits, and invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 10000);

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_1")
      .set({
        userId: ALICE_UID,
        mediaId: "mov_1",
        statusTag: "Watching",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user denial
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_1")
      .get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("mediaStates").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_1")
      .update({ statusTag: "Dropped", updatedAt: new Date(Date.now() - 500) })
  );

  // Ghost field & @DocumentId `id` injection rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_2")
      .set({
        id: "mov_2",
        userId: ALICE_UID,
        mediaId: "mov_2",
        statusTag: "Watching",
        createdAt: created,
        updatedAt: created,
      })
  );

  // Invalid rating (> 10) rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_1")
      .update({
        rating: 11,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_1")
      .update({
        createdAt: new Date(Date.now() - 500),
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("mediaStates")
      .doc("mov_3")
      .set({
        userId: ALICE_UID,
        mediaId: "mov_3",
        statusTag: "Plan to Watch",
        createdAt: new Date(Date.now() + 60000),
        updatedAt: new Date(Date.now() + 60000),
      })
  );
});

test("Username lookup prevents enumeration and protects ownership", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Alice claims unique handle
  await assertSucceeds(
    aliceDb.collection("usernames").doc("elenavance").set({
      userId: ALICE_UID,
      handle: "elenavance",
      email: "elena@example.com",
      updatedAt: now,
    })
  );

  // Single-doc get allowed for username login; list/enumeration strictly denied
  await assertSucceeds(unauthDb.collection("usernames").doc("elenavance").get());
  await assertFails(unauthDb.collection("usernames").get());
  await assertFails(aliceDb.collection("usernames").get());

  // Cross-user overwrite & delete denied
  await assertFails(
    bobDb.collection("usernames").doc("elenavance").set({
      userId: BOB_UID,
      handle: "elenavance",
      email: "bob@example.com",
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("usernames").doc("elenavance").delete());

  // Unauthenticated write denied
  await assertFails(
    unauthDb.collection("usernames").doc("ghost").set({
      userId: ALICE_UID,
      handle: "ghost",
      email: "ghost@example.com",
      updatedAt: now,
    })
  );

  // Owner delete allowed
  await assertSucceeds(aliceDb.collection("usernames").doc("elenavance").delete());
});

test("Public profiles support preset banners and enforce ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Elena Vance",
      handle: "@elenavance",
      bio: "Archivist",
      favoriteMedium: "Movie",
      avatarDataOrUrl: "",
      bannerDataOrUrl: "preset:noir",
      profileFrameStyle: "CINEMA",
      publicCollectionCount: 1,
      reviewCount: 2,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Invalid banner preset rejected
  await assertFails(
    aliceDb.collection("publicProfiles").doc(ALICE_UID).update({
      bannerDataOrUrl: "preset:rainbow",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Signed-in Bob can read, cannot edit
  await assertSucceeds(bobDb.collection("publicProfiles").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("publicProfiles").doc(ALICE_UID).update({
      displayName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(unauthDb.collection("publicProfiles").get());
});

test("Public collections and reviews allow signed-in reads and enforce owner writes", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = new Date(Date.now() - 1000);

  // Public Collection
  await assertSucceeds(
    aliceDb.collection("publicCollections").doc("pl_noir").set({
      userId: ALICE_UID,
      ownerName: "Elena Vance",
      ownerHandle: "@elenavance",
      name: "Midnight Noir",
      description: "Rain, neon, and existential detective work.",
      sortMode: "CUSTOM",
      mediaIds: ["tmdb_movie_78"],
      posterUrls: ["https://image.tmdb.org/t/p/w500/test.jpg"],
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("publicCollections").get());
  await assertFails(
    bobDb.collection("publicCollections").doc("pl_noir").update({
      name: "Stolen",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    bobDb.collection("publicCollections").doc("pl_noir").update({
      saveCount: 1,
    })
  );
  await assertSucceeds(
    bobDb.collection("publicCollections").doc("pl_noir").update({
      saveCount: 2,
    })
  );
  await assertFails(
    bobDb.collection("publicCollections").doc("pl_noir").update({
      saveCount: 4,
    })
  );
  await assertFails(
    bobDb.collection("publicCollections").doc("pl_noir").update({
      saveCount: -1,
    })
  );
  await assertSucceeds(
    bobDb.collection("publicCollections").doc("pl_noir").update({
      saveCount: 1,
    })
  );
  await assertFails(
    bobDb.collection("publicCollections").doc("pl_noir").update({
      name: "Stolen",
      saveCount: 2,
    })
  );
  await assertSucceeds(
    aliceDb.collection("publicCollections").doc("pl_noir").update({
      name: "Midnight Noir — Director's Cut",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("publicCollections").doc("pl_noir").delete());

  // Public Review
  await assertSucceeds(
    aliceDb.collection("publicReviews").doc("alice_123_tmdb_movie_78").set({
      userId: ALICE_UID,
      authorName: "Elena Vance",
      authorHandle: "@elenavance",
      authorAvatar: "",
      mediaId: "tmdb_movie_78",
      mediaTitle: "Blade Runner",
      mediaType: "Movie",
      mediaPosterUrl: "https://image.tmdb.org/t/p/w500/test.jpg",
      releaseYear: 1982,
      rating: 10,
      reviewText: "Essential cinema.",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertSucceeds(bobDb.collection("publicReviews").get());
  await assertFails(
    bobDb.collection("publicReviews").doc("alice_123_tmdb_movie_78").delete()
  );
  // Out-of-bounds rating rejected
  await assertFails(
    aliceDb.collection("publicReviews").doc("alice_123_tmdb_movie_78").update({
      rating: 12,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Community posts and GIF comments enforce +/-1 vote bounds and post/comment author delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();
  const now = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("communityPosts").doc("post_1").set({
      userId: ALICE_UID,
      mediaId: "tmdb_movie_78",
      mediaTitle: "Blade Runner",
      mediaType: "Movie",
      title: "Final Cut vs Theatrical",
      body: "Which ending lands harder?",
      authorName: "Elena Vance",
      authorHandle: "@elenavance",
      authorAvatar: "",
      mediaAttachmentType: "IMAGE",
      mediaAttachmentUrl: "https://image.tmdb.org/t/p/w500/test.jpg",
      hasSpoiler: false,
      upvoteCount: 1,
      upvotedByUser: false,
      replyCount: 0,
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob can upvote (+1) and increment replyCount (+1)
  await assertSucceeds(
    bobDb.collection("communityPosts").doc("post_1").update({
      upvoteCount: 2,
      replyCount: 1,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Bob cannot jump upvoteCount by +5 or edit body
  await assertFails(
    bobDb.collection("communityPosts").doc("post_1").update({
      upvoteCount: 7,
      replyCount: 1,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    bobDb.collection("communityPosts").doc("post_1").update({
      title: "Hijacked title",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Bob can post a GIF-only comment
  await assertSucceeds(
    bobDb
      .collection("communityPosts")
      .doc("post_1")
      .collection("comments")
      .doc("cmt_gif")
      .set({
        userId: BOB_UID,
        mediaId: "tmdb_movie_78",
        authorName: "Bob",
        authorHandle: "@bob",
        authorAvatar: "",
        body: "",
        gifUrl: "https://media.giphy.com/media/abc/giphy.gif",
        hasSpoiler: false,
        likeCount: 0,
        likedByUser: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Empty body AND empty GIF rejected
  await assertFails(
    bobDb
      .collection("communityPosts")
      .doc("post_1")
      .collection("comments")
      .doc("cmt_empty")
      .set({
        userId: BOB_UID,
        mediaId: "tmdb_movie_78",
        authorName: "Bob",
        authorHandle: "@bob",
        authorAvatar: "",
        body: "",
        gifUrl: "",
        hasSpoiler: false,
        likeCount: 0,
        likedByUser: false,
        createdAt: now,
        updatedAt: now,
      })
  );

  // Alice can like Bob's comment (+1)
  await assertSucceeds(
    aliceDb
      .collection("communityPosts")
      .doc("post_1")
      .collection("comments")
      .doc("cmt_gif")
      .update({
        likeCount: 1,
        updatedAt: new Date(Date.now() - 300),
      })
  );

  // A third user who is neither post owner nor comment author cannot delete Bob's comment
  await assertFails(
    charlieDb
      .collection("communityPosts")
      .doc("post_1")
      .collection("comments")
      .doc("cmt_gif")
      .delete()
  );

  // Comment author (Bob) can delete his own comment
  await assertSucceeds(
    bobDb
      .collection("communityPosts")
      .doc("post_1")
      .collection("comments")
      .doc("cmt_gif")
      .delete()
  );

  // Post owner (Alice) can delete another user's comment
  await assertSucceeds(
    bobDb
      .collection("communityPosts")
      .doc("post_1")
      .collection("comments")
      .doc("cmt_gif_2")
      .set({
        userId: BOB_UID,
        mediaId: "tmdb_movie_78",
        authorName: "Bob",
        authorHandle: "@bob",
        authorAvatar: "",
        body: "",
        gifUrl: "https://media.giphy.com/media/abc/giphy.gif",
        hasSpoiler: false,
        likeCount: 0,
        likedByUser: false,
        createdAt: now,
        updatedAt: now,
      })
  );
  await assertSucceeds(
    aliceDb
      .collection("communityPosts")
      .doc("post_1")
      .collection("comments")
      .doc("cmt_gif_2")
      .delete()
  );

  // Bob cannot delete Alice's post; Alice can
  await assertFails(
    bobDb.collection("communityPosts").doc("post_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("communityPosts").doc("post_1").delete()
  );
});

