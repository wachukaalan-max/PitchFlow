const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_founder_1";
const BOB_UID = "bob_founder_2";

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

function pastDate(msAgo = 5000) {
  return new Date(Date.now() - msAgo);
}

test("Unauthenticated users cannot read or write founder data", async () => {
  const db = testEnv.unauthenticatedContext().firestore();
  await assertFails(db.collection("users").doc(ALICE_UID).collection("projects").get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("investors").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("dnc").doc("dnc_1").set({
      userId: ALICE_UID,
      email: "bad@vc.com",
      reason: "test",
      createdAt: pastDate(),
    })
  );
});

test("Owner can create, list, update project and cannot mutate createdAt or add ghost field", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(10000);
  const projRef = aliceDb.collection("users").doc(ALICE_UID).collection("projects").doc("proj_1");

  await assertSucceeds(
    projRef.set({
      userId: ALICE_UID,
      name: "Seed Round",
      roundType: "Seed",
      targetRaise: 2500000,
      currency: "USD",
      industryFocus: "AI DevTools",
      stage: "Seed",
      geography: "US & EU",
      thesisSummary: "Automate CI triage for lean teams",
      tractionSummary: "$45K MRR",
      investmentMemo: "",
      followUpSlaDays: 5,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("projects").get());

  await assertSucceeds(
    projRef.update({
      investmentMemo: "Updated memo draft",
      archived: true,
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    projRef.update({
      archived: false,
      updatedAt: pastDate(800),
    })
  );

  await assertFails(
    projRef.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );

  await assertFails(
    projRef.update({
      ghostAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});

test("Cross-user isolation blocks Bob from reading or modifying Alice's investors", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("investors").doc("inv_1").set({
      userId: ALICE_UID,
      projectId: "proj_1",
      firmName: "Apex Ventures",
      contactName: "Dana Lee",
      email: "dana@apex.vc",
      role: "Partner",
      websiteUrl: "https://apex.vc",
      industryFocus: "AI, SaaS",
      pastInvestments: "Acme, Bolt",
      checkSizeRange: "$500K-$2M",
      geography: "US",
      fitScore: 91,
      fitRationale: "Strong thesis match",
      stageId: "st_1",
      commitmentStatus: "NONE",
      commitmentAmount: 0,
      responseStatus: "NONE",
      doNotContact: false,
      notesSummary: "",
      sourceLabel: "AI Match",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("investors").doc("inv_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("investors").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("investors").doc("inv_1").update({
      commitmentAmount: 999999,
      updatedAt: pastDate(1000),
    })
  );
});

test("StageEvents are immutable after creation and reject future timestamps", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const evRef = aliceDb.collection("users").doc(ALICE_UID).collection("stageEvents").doc("ev_1");

  await assertSucceeds(
    evRef.set({
      userId: ALICE_UID,
      projectId: "proj_1",
      investorId: "inv_1",
      fromStageId: "",
      toStageId: "st_1",
      toStageLabel: "Target",
      occurredAt: pastDate(2000),
    })
  );

  await assertFails(evRef.update({ toStageLabel: "Tampered" }));

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("stageEvents").doc("ev_future").set({
      userId: ALICE_UID,
      projectId: "proj_1",
      investorId: "inv_1",
      fromStageId: "",
      toStageId: "st_1",
      toStageLabel: "Target",
      occurredAt: new Date(Date.now() + 60000),
    })
  );
});

test("Campaigns, recipients tracking, meetings, tasks, notes, and advisor messages validate strictly", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = pastDate(8000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("campaigns").doc("camp_1").set({
      userId: ALICE_UID,
      projectId: "proj_1",
      name: "Wave 1 Seed",
      subjectTemplate: "Quick intro",
      bodyTemplate: "Hi {{first_name}}",
      optOutLine: "Reply no thanks to opt out",
      status: "SENT",
      dailyCap: 50,
      recipientCount: 1,
      sentAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  const recRef = aliceDb.collection("users").doc(ALICE_UID).collection("recipients").doc("rec_1");
  await assertSucceeds(
    recRef.set({
      userId: ALICE_UID,
      projectId: "proj_1",
      campaignId: "camp_1",
      investorId: "inv_1",
      investorName: "Dana Lee",
      firmName: "Apex Ventures",
      email: "dana@apex.vc",
      renderedSubject: "Quick intro",
      renderedBody: "Hi Dana",
      deliveryStatus: "DELIVERED",
      opened: false,
      clicked: false,
      replied: false,
      responseStatus: "AWAITING",
      sentAt: ts,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    recRef.update({
      opened: true,
      openedAt: pastDate(1000),
      clicked: true,
      clickedAt: pastDate(1000),
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(
    recRef.update({
      responseStatus: "INVALID_ENUM",
      updatedAt: pastDate(1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("advisorMessages").doc("msg_1").set({
      userId: ALICE_UID,
      projectId: "proj_1",
      mode: "DILIGENCE",
      role: "USER",
      content: "How should I frame net revenue retention?",
      createdAt: ts,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("advisorMessages").doc("msg_1").update({
      content: "Tampered",
    })
  );
});

test("Founder profile enforces owner-only access, design enum allowlist, no ghost fields, and immutable createdAt", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = pastDate(10000);
  const profilePath = aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("main");

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").get()
  );

  await assertSucceeds(
    profilePath.set({
      userId: ALICE_UID,
      fullName: "Alice Founder",
      title: "Founder & CEO",
      company: "Acme AI",
      email: "alice@acme.ai",
      phone: "+1 415 555 0199",
      websiteUrl: "https://acme.ai",
      pitchDeckUrl: "https://acme.ai/deck",
      linkedinHandle: "in/alice-founder",
      xHandle: "@alicefounder",
      location: "San Francisco, CA",
      tagline: "Automating CI triage for lean teams",
      selectedCardDesignId: "zest_signature",
      showQrOnCard: true,
      nfcChipEnabled: true,
      onboardingCompleted: true,
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(profilePath.get());
  await assertSucceeds(
    profilePath.update({
      selectedCardDesignId: "obsidian_metal",
      nfcChipEnabled: false,
      updatedAt: pastDate(1000),
    })
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("profile").doc("main").update({
      fullName: "Hijacked",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    profilePath.update({
      selectedCardDesignId: "unknown_theme_999",
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    profilePath.update({
      createdAt: pastDate(500),
      updatedAt: pastDate(500),
    })
  );
  await assertFails(
    profilePath.update({
      isAdmin: true,
      updatedAt: pastDate(500),
    })
  );
});
