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

function validSettings(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    activeProfileId: "primary",
    parentalEnabled: false,
    parentalPinHash: "",
    parentalPinSalt: "",
    defaultClock24h: false,
    screensaverMinutes: 15,
    quickSwitcherEnabled: true,
    ambientEffects: true,
    familyNote: "Movie night at 8 PM!",
    createdAt: now,
    updatedAt: now,
  };
}

function validProfile(uid, now = new Date(Date.now() - 1000)) {
  return {
    userId: uid,
    name: "Living Room",
    avatarColor: "#F59E0B",
    avatarIcon: "tv",
    profileType: "ADULT",
    themeId: "OBSIDIAN",
    wallpaperId: "AURORA",
    gridColumns: 4,
    cardDensity: "STANDARD",
    tileStyle: "BANNER",
    maxRating: "TVMA",
    dailyLimitMinutes: 240,
    showLabels: true,
    showContinueWatching: true,
    showWidgets: true,
    pinnedApps: ["com.android.settings"],
    blockedApps: [],
    recentApps: ["com.android.settings"],
    enabledWidgets: ["CLOCK", "SYSTEM", "NOTE", "CONTROLS"],
    createdAt: now,
    updatedAt: now,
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
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user cannot read or write settings or profiles", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("settings").doc("global").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profiles").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("global")
      .set(validSettings(ALICE_UID))
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("profiles")
      .doc("primary")
      .set(validProfile(ALICE_UID))
  );
});

test("Owner can create, read, list, and partially update settings", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ref = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("global");

  await assertSucceeds(ref.set(validSettings(ALICE_UID)));
  await assertSucceeds(ref.get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("settings").get()
  );

  // Partial update matching Kotlin repository
  await assertSucceeds(
    ref.update({
      familyNote: "Updated family note",
      parentalEnabled: true,
      weatherCity: "Dubai",
      weatherCountry: "UAE",
      tempUnitC: true,
      prayerMethod: 4,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range prayerMethod
  await assertFails(
    ref.update({
      prayerMethod: 99,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject immutable createdAt modification
  await assertFails(
    ref.update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject ghost field
  await assertFails(
    ref.update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner can create, list, update, and delete profiles with bounds enforced", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const col = aliceDb.collection("users").doc(ALICE_UID).collection("profiles");
  const ref = col.doc("primary");

  // Empty subcollection list must succeed
  await assertSucceeds(col.get());

  await assertSucceeds(ref.set(validProfile(ALICE_UID)));
  await assertSucceeds(col.get());

  await assertSucceeds(
    ref.update({
      themeId: "LIQUID_GLASS",
      gridColumns: 5,
      enabledWidgets: ["WEATHER", "PRAYER", "CLOCK", "SYSTEM", "NOTE", "CONTROLS"],
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    ref.update({
      themeId: "FROST_LIGHT",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range gridColumns
  await assertFails(
    ref.update({
      gridColumns: 9,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid themeId enum
  await assertFails(
    ref.update({
      themeId: "NEON_SLOP",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject extra @DocumentId 'id' key on create
  const bad = validProfile(ALICE_UID);
  bad.id = "bad_id";
  await assertFails(col.doc("bad_id").set(bad));

  // Reject future timestamp
  const future = validProfile(ALICE_UID, new Date(Date.now() + 60000));
  await assertFails(col.doc("future_id").set(future));

  // Owner can delete profile
  await assertSucceeds(ref.delete());
});

test("Cross-user access is strictly denied for settings and profiles", async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("settings")
      .doc("global")
      .set(validSettings(BOB_UID));
    await db
      .collection("users")
      .doc(BOB_UID)
      .collection("profiles")
      .doc("primary")
      .set(validProfile(BOB_UID));
  });

  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("settings").doc("global").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("profiles").doc("primary").get()
  );
  await assertFails(
    aliceDb.collection("users").doc(BOB_UID).collection("profiles").get()
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(BOB_UID)
      .collection("profiles")
      .doc("primary")
      .update({ name: "Hijacked", updatedAt: new Date(Date.now() - 500) })
  );
});
