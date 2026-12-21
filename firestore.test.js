const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_owner_1";
const BOB_UID = "bob_owner_2";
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
  const db = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).collection("members").get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("profile").doc("main").set({
      gymName: "Rogue Gym",
      currencySymbol: "$",
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("payments").get()
  );
});

test("Cross-owner isolation blocks Bob from reading or modifying Alice's gym", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const adminDb = ctx.firestore();
    await adminDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").set({
      fullName: "Maya Patel",
      phone: "+15551234567",
      planName: "Monthly Pro",
      startDateMillis: Date.now() - 864000000,
      expiryDateMillis: Date.now() + 864000000,
      amountPaid: 59.0,
      createdAt: past,
      updatedAt: past,
    });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("members").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").update({
      fullName: "Hijacked",
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1").delete()
  );
});

test("GymProfile create, partial update, sync metadata update, and invalid bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const profileRef = aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("main");

  await assertSucceeds(
    profileRef.set({
      gymName: "Ironworks Studio",
      tagline: "Train Smart. Lift Strong.",
      phone: "+15550001111",
      address: "100 Main St",
      city: "Austin",
      currencySymbol: "$",
      instagramHandle: "@ironworks",
      websiteUrl: "https://ironworks.example.com",
      webhookUrl: "https://ironworks.example.com/api/sync",
      webhookSecret: "sec_123",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Sync status update (partial)
  await assertSucceeds(
    profileRef.update({
      lastWebsiteSyncAt: Date.now() - 1000,
      lastSyncStatus: "Synced (HTTP 200)",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject wrong profile doc ID
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("profile").doc("other").set({
      gymName: "Hack",
      currencySymbol: "$",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    profileRef.update({
      gymName: "Future Gym",
      updatedAt: new Date(Date.now() + 120000),
    })
  );
});

test("Members, Plans, Payments, Expenses, and Attendance Kotlin-aligned flows", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const nowMs = Date.now() - 2000;

  // Plan create & partial update (no 'is' prefix boolean)
  const planRef = aliceDb.collection("users").doc(ALICE_UID).collection("plans").doc("plan_monthly");
  await assertSucceeds(
    planRef.set({
      name: "Monthly Unlimited",
      price: 49.99,
      durationDays: 30,
      description: "Full gym access",
      active: true,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertSucceeds(
    planRef.update({
      price: 54.99,
      active: false,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Shadow field rejected
  await assertFails(
    planRef.update({
      extraField: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Member create (no @DocumentId `id` field)
  const memRef = aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_1");
  await assertSucceeds(
    memRef.set({
      fullName: "Jordan Brooks",
      phone: "+15559998888",
      email: "jordan@example.com",
      planId: "plan_monthly",
      planName: "Monthly Unlimited",
      startDateMillis: nowMs,
      expiryDateMillis: nowMs + 30 * 86400000,
      amountPaid: 49.99,
      notes: "Morning lifter",
      createdAt: created,
      updatedAt: created,
    })
  );
  // Reject @DocumentId `id` in payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("members").doc("mem_bad").set({
      id: "mem_bad",
      fullName: "Bad Member",
      startDateMillis: nowMs,
      expiryDateMillis: nowMs + 86400000,
      amountPaid: 20,
      createdAt: created,
      updatedAt: created,
    })
  );
  // Partial renewal update preserving createdAt
  await assertSucceeds(
    memRef.update({
      expiryDateMillis: nowMs + 60 * 86400000,
      amountPaid: 99.98,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Reject immutable createdAt tamper
  await assertFails(
    memRef.update({
      createdAt: new Date(Date.now() - 100),
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Payment create & enum check
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_1").set({
      memberId: "mem_1",
      memberName: "Jordan Brooks",
      planName: "Monthly Unlimited",
      amount: 49.99,
      method: "UPI",
      note: "Renewal",
      paidAtMillis: nowMs,
      createdAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("payments").doc("pay_bad").set({
      memberName: "Jordan Brooks",
      amount: 49.99,
      method: "CRYPTO",
      paidAtMillis: nowMs,
      createdAt: created,
    })
  );

  // Expense create & category check
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("expenses").doc("exp_1").set({
      title: "Studio Rent",
      category: "RENT",
      amount: 1500,
      incurredAtMillis: nowMs,
      notes: "December rent",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Attendance create, immutability, delete
  const attRef = aliceDb.collection("users").doc(ALICE_UID).collection("attendance").doc("att_1");
  await assertSucceeds(
    attRef.set({
      memberId: "mem_1",
      memberName: "Jordan Brooks",
      dateKey: "2026-12-21",
      checkedInAtMillis: nowMs,
      createdAt: created,
    })
  );
  await assertFails(attRef.update({ memberName: "Tampered" }));
  await assertSucceeds(attRef.delete());

  // Owner list queries succeed (even empty)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("members").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("attendance").get());
});
