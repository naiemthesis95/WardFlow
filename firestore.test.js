const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_doc_123";
const BOB_UID = "bob_nurse_456";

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
  if (testEnv) await testEnv.cleanup();
});

beforeEach(async () => {
  if (testEnv) await testEnv.clearFirestore();
});

test("Unauthenticated user cannot read or write profiles or patients", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(unauth.collection("users").doc(ALICE_UID).collection("patients").get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("patients").doc("p1").set({
      userId: ALICE_UID,
      fullName: "Test Patient",
      bedNumber: 1,
      createdAt: new Date(Date.now() - 1000),
      updatedAt: new Date(Date.now() - 1000),
    })
  );
});

test("Owner can create and update staff profile with valid role", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const ts = new Date(Date.now() - 5000);
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Dr. A. Rahman",
      role: "DOCTOR",
      department: "Internal Medicine",
      staffId: "MD-102",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).update({
      role: "NURSE",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  // Reject invalid role
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      role: "SUPERADMIN",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject future timestamp
  await assertFails(
    alice.collection("users").doc(ALICE_UID).update({
      department: "ICU",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Owner can CRUD patients and clinical entries; cross-user access denied", async () => {
  const alice = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bob = testEnv.authenticatedContext(BOB_UID).firestore();
  const ts = new Date(Date.now() - 5000);

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("patients").doc("pt_01").set({
      userId: ALICE_UID,
      fullName: "Jane Doe",
      bedNumber: 3,
      mrn: "00123",
      age: "45",
      sex: "Female",
      createdAt: ts,
      updatedAt: ts,
    })
  );

  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("patients").get()
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("patients").doc("pt_01").update({
      aiSummary: "Summary generated",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost field & immutable createdAt mutation
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("patients").doc("pt_01").update({
      extraGhost: true,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("patients").doc("pt_01").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject cross-user access
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("patients").get());
  await assertFails(bob.collection("users").doc(ALICE_UID).collection("patients").doc("pt_01").get());
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("patients").doc("pt_01").update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Subcollection entry (messages, notes, orders, etc.)
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("messages").doc("msg_1").set({
      userId: ALICE_UID,
      patientId: "pt_01",
      channel: "ward-general",
      senderName: "Dr. A. Rahman",
      senderRole: "DOCTOR",
      priority: "URGENT",
      body: "Please check vitals on Bed 3.",
      timestampLabel: "04:30",
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertSucceeds(
    alice.collection("users").doc(ALICE_UID).collection("messages").get()
  );
  await assertFails(
    alice.collection("users").doc(ALICE_UID).collection("unauthorizedCol").doc("x").set({
      userId: ALICE_UID,
      createdAt: ts,
      updatedAt: ts,
    })
  );
  await assertFails(
    bob.collection("users").doc(ALICE_UID).collection("messages").get()
  );
});
