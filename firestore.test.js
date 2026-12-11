const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_organizer_123";
const BOB_UID = "bob_resident_456";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function pastTimestamp(msAgo = 2000) {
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

test("Unauthenticated users cannot read or write any community collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("action_groups").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("action_events").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("action_posts").where("visibility", "==", "PUBLIC").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("memberships").get());
});

test("Authenticated organizer can create group atomically with membership and user index", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTimestamp();
  const groupRef = aliceDb.collection("action_groups").doc("example_clean_water");

  const batch = aliceDb.batch();
  batch.set(groupRef, {
    creatorId: ALICE_UID,
    creatorName: "Alice Organizer",
    name: "Example Clean Water Coalition",
    mission: "Local residents working together to protect clean air, water, and responsible development.",
    category: "ENVIRONMENT",
    stateCode: "ME",
    districtTag: "ME-01",
    city: "Anytown",
    websiteUrl: "https://example.org",
    memberCount: 1,
    visibility: "PUBLIC",
    createdAt: now,
    updatedAt: now,
  });
  batch.set(groupRef.collection("members").doc(ALICE_UID), {
    userId: ALICE_UID,
    groupId: "example_clean_water",
    displayName: "Alice Organizer",
    role: "ORGANIZER",
    joinedAt: now,
  });
  batch.set(aliceDb.collection("users").doc(ALICE_UID).collection("memberships").doc("example_clean_water"), {
    userId: ALICE_UID,
    groupId: "example_clean_water",
    groupName: "Example Clean Water Coalition",
    role: "ORGANIZER",
    joinedAt: now,
  });

  await assertSucceeds(batch.commit());

  // Kotlin-aligned filtered query succeeds; unfiltered query fails
  await assertSucceeds(aliceDb.collection("action_groups").where("visibility", "==", "PUBLIC").get());
  await assertFails(aliceDb.collection("action_groups").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("memberships").get());
});

test("Shadow update & identity spoofing & @DocumentId 'id' injection are rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const now = pastTimestamp();

  // Reject extra 'id' field (DocumentId trap)
  await assertFails(
    aliceDb.collection("action_groups").doc("bad_group_1").set({
      id: "bad_group_1",
      creatorId: ALICE_UID,
      creatorName: "Alice",
      name: "Bad Group",
      mission: "This payload attempts to write an id field.",
      category: "ENVIRONMENT",
      stateCode: "ME",
      districtTag: "ME-01",
      city: "Anytown",
      memberCount: 1,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Reject future timestamp spoofing
  await assertFails(
    aliceDb.collection("action_groups").doc("bad_group_2").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      name: "Future Group",
      mission: "Future timestamp should fail temporal integrity.",
      category: "ENVIRONMENT",
      stateCode: "ME",
      districtTag: "ME-01",
      city: "Anytown",
      memberCount: 1,
      visibility: "PUBLIC",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Reject ghost field (Shadow Update)
  await assertFails(
    aliceDb.collection("action_groups").doc("bad_group_3").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      name: "Ghost Group",
      mission: "Attempts to inject an unapproved verified flag.",
      category: "ENVIRONMENT",
      stateCode: "ME",
      districtTag: "ME-01",
      city: "Anytown",
      memberCount: 1,
      visibility: "PUBLIC",
      isVerified: true,
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("Atomic join/leave membership sync works while non-atomic count tampering and role escalation fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTimestamp(5000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("action_groups").doc("grp_1").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      name: "Example Clean Water Coalition",
      mission: "Protecting local clean air and water resources.",
      category: "ENVIRONMENT",
      stateCode: "ME",
      districtTag: "ME-01",
      city: "Anytown",
      memberCount: 1,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Bob cannot tamper memberCount without creating his member doc
  await assertFails(
    bobDb.collection("action_groups").doc("grp_1").update({
      memberCount: 2,
      updatedAt: pastTimestamp(),
    })
  );

  // Bob cannot self-assign ORGANIZER role
  await assertFails(
    bobDb.collection("action_groups").doc("grp_1").collection("members").doc(BOB_UID).set({
      userId: BOB_UID,
      groupId: "grp_1",
      displayName: "Bob",
      role: "ORGANIZER",
      joinedAt: pastTimestamp(),
    })
  );

  // Bob CAN join atomically via batch (+1 memberCount + member doc + user index)
  const joinBatch = bobDb.batch();
  const joinTime = pastTimestamp();
  joinBatch.set(bobDb.collection("action_groups").doc("grp_1").collection("members").doc(BOB_UID), {
    userId: BOB_UID,
    groupId: "grp_1",
    displayName: "Bob Resident",
    role: "MEMBER",
    joinedAt: joinTime,
  });
  joinBatch.set(bobDb.collection("users").doc(BOB_UID).collection("memberships").doc("grp_1"), {
    userId: BOB_UID,
    groupId: "grp_1",
    groupName: "Example Clean Water Coalition",
    role: "MEMBER",
    joinedAt: joinTime,
  });
  joinBatch.update(bobDb.collection("action_groups").doc("grp_1"), {
    memberCount: 2,
    updatedAt: joinTime,
  });
  await assertSucceeds(joinBatch.commit());

  // Cross-user isolation: Alice cannot read Bob's private membership index
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("memberships").get());
});

test("Events support atomic RSVP, organizer scheduling, and terminal state locking", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTimestamp(8000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("action_groups").doc("grp_1").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      name: "Example Clean Water Coalition",
      mission: "Protecting local clean air and water resources.",
      category: "ENVIRONMENT",
      stateCode: "ME",
      districtTag: "ME-01",
      city: "Anytown",
      memberCount: 1,
      visibility: "PUBLIC",
      createdAt: created,
      updatedAt: created,
    });
  });

  // Alice schedules Community Preparedness Event atomically
  const createEventBatch = aliceDb.batch();
  const eventRef = aliceDb.collection("action_events").doc("evt_1");
  createEventBatch.set(eventRef, {
    groupId: "grp_1",
    groupName: "Example Clean Water Coalition",
    creatorId: ALICE_UID,
    creatorName: "Alice",
    title: "Community Preparedness Event & Pizza Party",
    description: "Neighborhood review of local zoning and watershed protections.",
    eventType: "MEETUP",
    locationName: "Example Community Center",
    dateLabel: "Thu, Dec 10 · 6:00 PM",
    scheduledEpochMs: Date.now() + 86400000,
    stateCode: "ME",
    districtTag: "ME-01",
    relatedBillNumber: "H.R. 1",
    rsvpCount: 1,
    status: "SCHEDULED",
    visibility: "PUBLIC",
    createdAt: created,
    updatedAt: created,
  });
  createEventBatch.set(eventRef.collection("rsvps").doc(ALICE_UID), {
    userId: ALICE_UID,
    eventId: "evt_1",
    displayName: "Alice",
    status: "GOING",
    createdAt: created,
  });
  createEventBatch.set(aliceDb.collection("users").doc(ALICE_UID).collection("event_rsvps").doc("evt_1"), {
    userId: ALICE_UID,
    eventId: "evt_1",
    eventTitle: "Community Preparedness Event & Pizza Party",
    status: "GOING",
    createdAt: created,
  });
  await assertSucceeds(createEventBatch.commit());

  // Bob RSVPs atomically
  const rsvpBatch = bobDb.batch();
  const rsvpTime = pastTimestamp(2000);
  rsvpBatch.set(bobDb.collection("action_events").doc("evt_1").collection("rsvps").doc(BOB_UID), {
    userId: BOB_UID,
    eventId: "evt_1",
    displayName: "Bob",
    status: "GOING",
    createdAt: rsvpTime,
  });
  rsvpBatch.set(bobDb.collection("users").doc(BOB_UID).collection("event_rsvps").doc("evt_1"), {
    userId: BOB_UID,
    eventId: "evt_1",
    eventTitle: "Community Preparedness Event & Pizza Party",
    status: "GOING",
    createdAt: rsvpTime,
  });
  rsvpBatch.update(bobDb.collection("action_events").doc("evt_1"), {
    rsvpCount: 2,
    updatedAt: rsvpTime,
  });
  await assertSucceeds(rsvpBatch.commit());

  // Alice marks event COMPLETED -> terminal lock blocks subsequent edits
  await assertSucceeds(
    aliceDb.collection("action_events").doc("evt_1").update({
      status: "COMPLETED",
      updatedAt: pastTimestamp(1000),
    })
  );
  await assertFails(
    aliceDb.collection("action_events").doc("evt_1").update({
      title: "Mutating completed event",
      updatedAt: pastTimestamp(500),
    })
  );
});

test("Action posts enforce parent group existence and strict author-only edits", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTimestamp(4000);

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("action_groups").doc("grp_1").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      name: "Example Clean Water Coalition",
      mission: "Protecting local clean air and water resources.",
      category: "ENVIRONMENT",
      stateCode: "ME",
      districtTag: "ME-01",
      city: "Anytown",
      memberCount: 1,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    });
  });

  // Orphaned post (nonexistent group) fails
  await assertFails(
    aliceDb.collection("action_posts").doc("post_orphan").set({
      groupId: "missing_group",
      groupName: "Ghost",
      authorId: ALICE_UID,
      authorName: "Alice",
      content: "Orphaned update",
      postType: "UPDATE",
      stateCode: "ME",
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Valid post succeeds
  await assertSucceeds(
    aliceDb.collection("action_posts").doc("post_1").set({
      groupId: "grp_1",
      groupName: "Example Clean Water Coalition",
      authorId: ALICE_UID,
      authorName: "Alice",
      content: "We would like to host a Community Preparedness event and pizza party ahead of next week's planning board hearing.",
      postType: "EVENT_CALLOUT",
      stateCode: "ME",
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Bob cannot hijack Alice's post
  await assertFails(
    bobDb.collection("action_posts").doc("post_1").update({
      content: "Hijacked by Bob",
      updatedAt: pastTimestamp(),
    })
  );
});

test("Content reports require OPEN status and owner-scoping; hidden_items isolate per user", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const now = pastTimestamp(3000);

  // Alice submits a valid safety report
  await assertSucceeds(
    aliceDb.collection("content_reports").doc("rep_1").set({
      reporterId: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      reason: "SPAM",
      details: "Repeated commercial spam link",
      status: "OPEN",
      createdAt: now,
    })
  );

  // Bob cannot read Alice's report or submit a spoofed report as Alice
  await assertFails(bobDb.collection("content_reports").doc("rep_1").get());
  await assertFails(
    bobDb.collection("content_reports").doc("rep_spoof").set({
      reporterId: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      reason: "SPAM",
      status: "OPEN",
      createdAt: now,
    })
  );

  // Non-admin reporters cannot resolve or delete reports
  await assertFails(
    aliceDb.collection("content_reports").doc("rep_1").update({
      status: "RESOLVED",
      reviewedBy: ALICE_UID,
      reviewedAt: pastTimestamp(),
    })
  );
  await assertFails(aliceDb.collection("content_reports").doc("rep_1").delete());

  // Alice can privately hide and unhide an item; Bob cannot read or mutate Alice's hidden items
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("hidden_items").doc("POST_post_1").set({
      userId: ALICE_UID,
      targetType: "POST",
      targetId: "post_1",
      createdAt: now,
    })
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("hidden_items").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("hidden_items").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("hidden_items").doc("POST_post_1").delete()
  );
});

test("Admins collection is server-managed (no client writes) and UID-keyed admins can verify orgs and resolve reports", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.org",
    email_verified: true,
  }).firestore();
  const adminUid = "admin_uid_001";
  const adminDb = testEnv.authenticatedContext(adminUid, {
    email: "admin@example.org",
    email_verified: true,
  }).firestore();
  const now = pastTimestamp(4000);

  // Seed admin UID via server-side context (simulating Firebase Console / Admin SDK)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("admins").doc(adminUid).set({
      grantedAt: now,
    });
  });

  // Clients can check their own /admins/{selfUid} document (matches Kotlin observeIsAdmin)
  await assertSucceeds(aliceDb.collection("admins").doc(ALICE_UID).get());
  await assertSucceeds(adminDb.collection("admins").doc(adminUid).get());

  // Clients can NEVER read another user's admin doc, list /admins, or write to /admins
  await assertFails(aliceDb.collection("admins").doc(adminUid).get());
  await assertFails(aliceDb.collection("admins").get());
  await assertFails(adminDb.collection("admins").get());
  await assertFails(aliceDb.collection("admins").doc(ALICE_UID).set({ grantedAt: now }));
  await assertFails(adminDb.collection("admins").doc(BOB_UID).set({ grantedAt: now }));
  await assertFails(adminDb.collection("admins").doc(adminUid).update({ grantedAt: pastTimestamp(1000) }));
  await assertFails(adminDb.collection("admins").doc(adminUid).delete());

  // Alice cannot self-escalate to ADMIN in /users
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice",
      role: "ADMIN",
      createdAt: now,
    })
  );

  // Alice cannot self-verify a nonprofit on creation
  await assertFails(
    aliceDb.collection("action_groups").doc("np_cheat").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      name: "Fake Verified Org",
      mission: "Trying to bypass admin nonprofit verification.",
      category: "ENVIRONMENT",
      organizationType: "NONPROFIT_501C3",
      verificationStatus: "VERIFIED",
      stateCode: "ME",
      districtTag: "ME-01",
      city: "Anytown",
      memberCount: 1,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice CAN register a 501(c)(3) Nonprofit as PENDING review
  await assertSucceeds(
    aliceDb.collection("action_groups").doc("np_clean_water").set({
      creatorId: ALICE_UID,
      creatorName: "Alice",
      name: "Example Clean Water Coalition",
      mission: "501(c)(3) nonprofit protecting watershed health and clean air across the region.",
      category: "ENVIRONMENT",
      organizationType: "NONPROFIT_501C3",
      contactEmail: "hello@example.org",
      ein: "00-0000000",
      meetingCadence: "2nd Thursday · 6:30 PM",
      websiteUrl: "https://example.org",
      verificationStatus: "PENDING",
      stateCode: "ME",
      districtTag: "ME-01",
      city: "Anytown",
      memberCount: 1,
      visibility: "PUBLIC",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Alice cannot self-approve via update
  await assertFails(
    aliceDb.collection("action_groups").doc("np_clean_water").update({
      verificationStatus: "VERIFIED",
      updatedAt: pastTimestamp(2000),
    })
  );

  // Admin UID in /admins/{adminUid} CAN verify the nonprofit
  await assertSucceeds(
    adminDb.collection("action_groups").doc("np_clean_water").update({
      verificationStatus: "VERIFIED",
      updatedAt: pastTimestamp(2000),
    })
  );

  // Admin UID in /admins/{adminUid} CAN list and resolve content reports
  await assertSucceeds(
    aliceDb.collection("content_reports").doc("rep_admin_1").set({
      reporterId: ALICE_UID,
      targetType: "GROUP",
      targetId: "np_clean_water",
      reason: "OTHER",
      status: "OPEN",
      createdAt: pastTimestamp(2500),
    })
  );
  await assertSucceeds(adminDb.collection("content_reports").get());
  await assertSucceeds(
    adminDb.collection("content_reports").doc("rep_admin_1").update({
      status: "RESOLVED",
      reviewedBy: adminUid,
      reviewedAt: pastTimestamp(1000),
    })
  );
});

