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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

function baseProfilePayload(uid, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    displayName: "Alex Rivera",
    email: "alex@example.com",
    onboardingDone: true,
    favoriteHero: "Iron Man",
    favoriteCharacter: "Spider-Man",
    favoriteColorHex: "#C76342",
    favoriteMovieOrSeries: "Interstellar",
    hobbies: "Sketching, Coding, Chess",
    musicGenre: "Lo-Fi",
    studyEnvironment: "Quiet & Sunlit",
    roomTheme: "MODERN",
    mainPurpose: "University & Projects",
    notePreference: "Torn Paper",
    decorations: ["Plants", "Posters", "LEDs"],
    lightingPreference: "GOLDEN_HOUR",
    wallColorHex: "#E8E3D9",
    wallTexture: "PLASTER",
    floorStyle: "OAK_WOOD",
    deskStyle: "OAK_MODERN",
    chairStyle: "ERGONOMIC_CREAM",
    bookshelfStyle: "WALNUT_TALL",
    curtainStyle: "SHEER_LINEN",
    ledColorHex: "#F4B860",
    ledEnabled: true,
    ceilingLightEnabled: true,
    pinboardBackground: "CORK",
    posterStyle: "MODERN",
    deskOffsetX: 0.0,
    deskOffsetZ: 0.0,
    chairOffsetX: 0.0,
    plantOffsetX: 0.0,
    plantOffsetZ: 0.0,
    bookshelfScale: 1.0,
    plantScale: 1.0,
    deskScale: 1.0,
    cameraYaw: 24.0,
    cameraPitch: 18.0,
    cameraZoom: 1.0,
    studyStreakDays: 3,
    createdAt,
    updatedAt: createdAt,
  };
}

function baseNotePayload(uid, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    title: "Python Functions",
    body: "- def greet(name): return f'Hi {name}'\n- Use docstrings",
    paperType: "WHITE_RULED",
    paperColorHex: "#FAF8F2",
    tornEdgeStyle: "BOTTOM",
    foldedCorner: true,
    fontStyle: "HANDWRITTEN",
    fontSizeSp: 16.0,
    highlights: ["docstrings"],
    paperSize: "AUTO",
    pinned: true,
    archived: false,
    trashed: false,
    pinX: 0.35,
    pinY: 0.42,
    pinScale: 1.0,
    pinRotation: -3.5,
    pinStyle: "PUSHPIN",
    pinColorHex: "#C76342",
    imageScale: 0.85,
    imagesBase64: [],
    createdAt,
    updatedAt: createdAt,
  };
}

function baseTaskPayload(uid, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    title: "Revise Data Structures",
    description: "Trees, Graphs, and BFS/DFS",
    dueDateMillis: Date.now() + 86400000,
    priority: "HIGH",
    category: "Exams",
    status: "PENDING",
    completedAtMillis: 0,
    createdAt,
    updatedAt: createdAt,
  };
}

function baseResourcePayload(uid, createdAt = new Date(Date.now() - 5000)) {
  return {
    userId: uid,
    title: "Kotlin Coroutines Guide",
    subject: "Programming",
    notes: "Flow, StateFlow, structured concurrency",
    resourceType: "CHEAT_SHEET",
    url: "https://kotlinlang.org/docs/coroutines-overview.html",
    colorHex: "#5B7A67",
    createdAt,
    updatedAt: createdAt,
  };
}

test("Unauthenticated users cannot read or write any MySpace data", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(baseProfilePayload(ALICE_UID)));
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("tasks").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).collection("resources").get());
});

test("Owner can create, read, and partially update profile; ghost field & cross-user rejected", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(baseProfilePayload(ALICE_UID))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());

  // Partial update on allowed fields succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      roomTheme: "NATURE",
      cameraYaw: -15.0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject immutable createdAt mutation
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject future timestamp
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      roomTheme: "DARK",
      updatedAt: new Date(Date.now() + 120000),
    })
  );

  // Cross-user read/write blocked
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      roomTheme: "GAMING",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject listing users root
  await assertFails(aliceDb.collection("users").get());
});

test("Notes CRUD, pinboard repositioning, extra id field rejection, and isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const noteRef = aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1");

  await assertSucceeds(noteRef.set(baseNotePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("notes").get());

  // Move note on pinboard (partial update)
  await assertSucceeds(
    noteRef.update({
      pinX: 0.72,
      pinY: 0.28,
      pinRotation: 4.0,
      pinScale: 1.2,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject @DocumentId "id" key inside document body
  const badNote = baseNotePayload(ALICE_UID);
  badNote.id = "note_2";
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_2").set(badNote)
  );

  // Reject out-of-range pinX
  await assertFails(
    noteRef.update({
      pinX: 2.5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject cross-user list/get/update/delete
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("notes").doc("note_1").delete()
  );
});

test("Tasks lifecycle (pending -> completed -> trashed -> restored -> deleted) and validation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const taskRef = aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1");

  await assertSucceeds(taskRef.set(baseTaskPayload(ALICE_UID)));
  await assertSucceeds(
    taskRef.update({
      status: "COMPLETED",
      completedAtMillis: Date.now() - 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    taskRef.update({
      status: "TRASHED",
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertSucceeds(
    taskRef.update({
      status: "PENDING",
      completedAtMillis: 0,
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Invalid priority rejected
  await assertFails(
    taskRef.update({
      priority: "INVALID",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Cross-user denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("tasks").get());

  await assertSucceeds(taskRef.delete());
});

test("Bookshelf resources CRUD and cross-user isolation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const resRef = aliceDb.collection("users").doc(ALICE_UID).collection("resources").doc("res_1");

  await assertSucceeds(resRef.set(baseResourcePayload(ALICE_UID)));
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("resources").get());
  await assertSucceeds(
    resRef.update({
      notes: "Updated study notes",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("resources").get());
  await assertSucceeds(resRef.delete());
});
