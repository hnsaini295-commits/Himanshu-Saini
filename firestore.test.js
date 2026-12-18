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

function validJobPayload(posterId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    posterId,
    posterName: "SunGrid Energy",
    title: "Solar Microgrid Technician",
    company: "SunGrid Energy",
    sector: "SOLAR_WIND",
    workMode: "ON_SITE",
    location: "Austin, TX",
    salaryRange: "$68k - $88k/yr",
    experienceLevel: "MID",
    impactTag: "Clean Energy Grid",
    description: "Install, commission, and maintain commercial rooftop solar microgrids and battery storage.",
    skills: ["Solar PV", "NABCEP", "Battery Storage"],
    status: "OPEN",
    applicantCount: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validUserProfile(userId, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId,
    displayName: "Alice Verma",
    email: "alice@greencollar.org",
    headline: "Solar Systems Engineer",
    preferredSector: "SOLAR_WIND",
    location: "Bengaluru, IN",
    experienceYears: 4,
    bio: "Passionate about decentralized solar microgrids and rural electrification.",
    skills: ["Solar PV", "AutoCAD", "Battery Storage"],
    rolePreference: "BOTH",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Unauthenticated users cannot read or write any collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauthDb.collection("jobs").where("status", "==", "OPEN").get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("applications").where("applicantId", "==", ALICE_UID).get());
  await assertFails(unauthDb.collection("jobs").doc("job_1").set(validJobPayload(ALICE_UID)));
});

test("UserProfile: owner can create and partially update, cross-user access denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID))
  );

  // Partial update preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      headline: "Lead Solar Architect",
      experienceYears: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Cross-user PII read/write must fail
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ bio: "Hacked" }));

  // Reject ghost field / shadow update
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("GreenJob: poster create, filtered browse, unfiltered query rejection, and poster edit", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("jobs").doc("job_solar_1").set(validJobPayload(ALICE_UID))
  );

  // Reject including @DocumentId `id` field
  await assertFails(
    aliceDb.collection("jobs").doc("job_bad").set(validJobPayload(ALICE_UID, { id: "job_bad" }))
  );

  // Bob can browse OPEN jobs using aligned query
  await assertSucceeds(
    bobDb.collection("jobs").where("status", "==", "OPEN").get()
  );

  // Unfiltered list query must fail
  await assertFails(bobDb.collection("jobs").get());

  // Alice can query her own posted jobs
  await assertSucceeds(
    aliceDb.collection("jobs").where("posterId", "==", ALICE_UID).get()
  );

  // Bob cannot edit or delete Alice's job
  await assertFails(
    bobDb.collection("jobs").doc("job_solar_1").update({
      title: "Hijacked Role",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("jobs").doc("job_solar_1").delete());

  // Alice can close her job
  await assertSucceeds(
    aliceDb.collection("jobs").doc("job_solar_1").update({
      status: "CLOSED",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Closed job cannot be read by Bob
  await assertFails(bobDb.collection("jobs").doc("job_solar_1").get());
});

test("SavedJobs subcollection: owner can save existing job, list, and delete; cross-user denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  await assertSucceeds(
    aliceDb.collection("jobs").doc("job_ev_1").set(validJobPayload(ALICE_UID, { sector: "CLEAN_TECH_EV" }))
  );

  // Bob saves Alice's job
  await assertSucceeds(
    bobDb.collection("users").doc(BOB_UID).collection("saved_jobs").doc("job_ev_1").set({
      userId: BOB_UID,
      jobId: "job_ev_1",
      title: "Solar Microgrid Technician",
      company: "SunGrid Energy",
      sector: "CLEAN_TECH_EV",
      workMode: "ON_SITE",
      location: "Austin, TX",
      salaryRange: "$68k - $88k/yr",
      impactTag: "Clean Energy Grid",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Saving a non-existent job must fail
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).collection("saved_jobs").doc("missing_job").set({
      userId: BOB_UID,
      jobId: "missing_job",
      title: "Fake Job",
      company: "None",
      sector: "SOLAR_WIND",
      workMode: "REMOTE",
      location: "Remote",
      salaryRange: "$50k",
      impactTag: "Clean",
      createdAt: new Date(Date.now() - 1000),
    })
  );

  // Bob can list his saved jobs; Alice cannot
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).collection("saved_jobs").get());
  await assertFails(aliceDb.collection("users").doc(BOB_UID).collection("saved_jobs").get());
});

test("JobApplication: atomic batch apply, employer review, terminal lock, and privacy", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext("charlie_789").firestore();

  await assertSucceeds(
    aliceDb.collection("jobs").doc("job_1").set(validJobPayload(ALICE_UID))
  );

  // Standalone applicantCount bump without creating application must fail (existsAfter guard)
  await assertFails(
    bobDb.collection("jobs").doc("job_1").update({
      applicantCount: 1,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Atomic WriteBatch: create application + increment applicantCount
  const appId = `job_1_${BOB_UID}`;
  const now = new Date(Date.now() - 1000);
  const batch = bobDb.batch();
  batch.set(bobDb.collection("applications").doc(appId), {
    jobId: "job_1",
    jobTitle: "Solar Microgrid Technician",
    company: "SunGrid Energy",
    sector: "SOLAR_WIND",
    posterId: ALICE_UID,
    applicantId: BOB_UID,
    applicantName: "Bob Singh",
    applicantEmail: "bob@example.com",
    applicantPhone: "+1-555-0102",
    experienceYears: 3,
    coverNote: "3 years commissioning commercial solar inverters and battery banks.",
    status: "SUBMITTED",
    createdAt: now,
    updatedAt: now,
  });
  batch.update(bobDb.collection("jobs").doc("job_1"), {
    applicantCount: 1,
    updatedAt: now,
  });
  await assertSucceeds(batch.commit());

  // Applicant and Poster can query their scoped applications; third party cannot
  await assertSucceeds(bobDb.collection("applications").where("applicantId", "==", BOB_UID).get());
  await assertSucceeds(aliceDb.collection("applications").where("posterId", "==", ALICE_UID).get());
  await assertFails(charlieDb.collection("applications").doc(appId).get());
  await assertFails(charlieDb.collection("applications").get());

  // Employer moves application to INTERVIEW -> ACCEPTED
  await assertSucceeds(
    aliceDb.collection("applications").doc(appId).update({
      status: "INTERVIEW",
      employerNote: "Great solar field experience! Let's schedule a call.",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertSucceeds(
    aliceDb.collection("applications").doc(appId).update({
      status: "ACCEPTED",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  // Terminal state locking: cannot modify after ACCEPTED
  await assertFails(
    bobDb.collection("applications").doc(appId).update({
      status: "WITHDRAWN",
      updatedAt: new Date(Date.now() - 100),
    })
  );
});
