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
const ADMIN_UID = "admin_uid_789";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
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

test("Unauthenticated users cannot read or write any TASK FREE collection", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const now = pastTime();

  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").get());
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      appUserId: "USR-DEMO-02",
      fullName: "Shurabil Suleiman",
      preferredLanguage: "ha",
      lowDataMode: false,
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("bankAccounts").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("submissions").get()
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("withdrawals").get()
  );
});

test("User profile: owner create/update works; cross-user read, list, shadow fields, and future timestamps fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  // Valid Kotlin-aligned profile payload (NO @DocumentId id field)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      ownerId: ALICE_UID,
      appUserId: "USR-DEMO-02",
      fullName: "Shurabil Suleiman",
      email: "user@taskfree.ng",
      phone: "08087654321",
      referralCode: "TF-SHURAB",
      preferredLanguage: "ha",
      lowDataMode: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "en",
      lowDataMode: false,
      updatedAt: pastTime(1000),
    })
  );

  // Cross-user read & write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      fullName: "Hijacked Name",
      updatedAt: pastTime(500),
    })
  );

  // Immutable createdAt mutation rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: pastTime(500),
      updatedAt: pastTime(500),
    })
  );

  // Shadow field injection (e.g. role / isAdmin) rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      role: "superadmin",
      updatedAt: pastTime(500),
    })
  );

  // Invalid language code rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      preferredLanguage: "fr",
      updatedAt: pastTime(500),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      lowDataMode: true,
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("Bank accounts: owner CRUD & list succeed; @DocumentId field injection and cross-user access fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bankAccounts").doc("BNK_001").set({
      ownerId: ALICE_UID,
      bankName: "Kuda Bank",
      bankCode: "50211",
      accountNumberMasked: "******4321",
      accountName: "Shurabil Suleiman",
      preferred: true,
      verified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Empty & populated subcollection list succeeds for owner
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bankAccounts").get()
  );

  // Update preferred destination
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bankAccounts").doc("BNK_001").update({
      preferred: false,
      updatedAt: pastTime(1000),
    })
  );

  // Injecting extra @DocumentId 'id' key fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("bankAccounts").doc("BNK_002").set({
      id: "BNK_002",
      ownerId: ALICE_UID,
      bankName: "OPay",
      bankCode: "999992",
      accountNumberMasked: "******1111",
      accountName: "Shurabil Suleiman",
      preferred: false,
      verified: true,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Cross-user read/list/delete denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bankAccounts").doc("BNK_001").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bankAccounts").get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("bankAccounts").doc("BNK_001").delete()
  );

  // Owner can delete saved bank account
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("bankAccounts").doc("BNK_001").delete()
  );
});

test("Submissions: prevents real non-sandbox self-approval; allows sandbox testing and admin approval", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const created = pastTime(10000);

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("admins").doc(ADMIN_UID).set({ role: "superadmin" });
  });

  // Real submission as 'Under Review' succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("submissions").doc("SUB_REAL_1").set({
      ownerId: ALICE_UID,
      taskId: "TSK-01",
      taskTitle: "Watch Hausa Safety Video",
      rewardAmount: 500,
      status: "Under Review",
      sandbox: false,
      submissionReference: "TF-SUB-1001",
      textAnswer: "Completed quiz",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Self-approving a REAL non-sandbox submission fails
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("submissions").doc("SUB_REAL_2").set({
      ownerId: ALICE_UID,
      taskId: "TSK-01",
      taskTitle: "Watch Hausa Safety Video",
      rewardAmount: 500,
      status: "Approved",
      sandbox: false,
      submissionReference: "TF-SUB-1002",
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("submissions").doc("SUB_REAL_1").update({
      status: "Approved",
      updatedAt: pastTime(1000),
    })
  );

  // Sandbox submission may carry simulated status clearly flagged sandbox: true
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("submissions").doc("SUB_SBX_1").set({
      ownerId: ALICE_UID,
      taskId: "TSK-DEMO",
      taskTitle: "Demo Voice Task",
      rewardAmount: 300,
      status: "Approved",
      sandbox: true,
      submissionReference: "TF-SBX-1001",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Admin can approve real submission
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("submissions").doc("SUB_REAL_1").update({
      status: "Approved",
      updatedAt: pastTime(500),
    })
  );
});

test("Withdrawals: blocks client 'Paid' forgery on real payouts, blocks deletes, allows admin settlement", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext(ADMIN_UID).firestore();
  const created = pastTime(10000);

  await testEnv.withSecurityRulesDisabled(async (context) => {
    await context.firestore().collection("admins").doc(ADMIN_UID).set({ role: "admin" });
  });

  // Real pending withdrawal succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("WD_REAL_1").set({
      ownerId: ALICE_UID,
      bankName: "Access Bank",
      bankCode: "044",
      accountNumberMasked: "******7890",
      accountName: "Shurabil Suleiman",
      amount: 5000,
      fee: 50,
      netAmount: 4950,
      status: "Pending",
      sandbox: false,
      reference: "TF-WD-1001",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Forged real 'Paid' withdrawal rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("WD_REAL_FAKE").set({
      ownerId: ALICE_UID,
      bankName: "Access Bank",
      bankCode: "044",
      accountNumberMasked: "******7890",
      accountName: "Shurabil Suleiman",
      amount: 5000,
      fee: 0,
      netAmount: 5000,
      status: "Paid",
      sandbox: false,
      reference: "TF-WD-FAKE",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Owner cannot mark real withdrawal as Paid or delete audit history
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("WD_REAL_1").update({
      status: "Paid",
      updatedAt: pastTime(1000),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("WD_REAL_1").delete()
  );

  // Admin can mark real withdrawal Paid
  await assertSucceeds(
    adminDb.collection("users").doc(ALICE_UID).collection("withdrawals").doc("WD_REAL_1").update({
      status: "Paid",
      updatedAt: pastTime(500),
    })
  );
});

test("Wallet snapshot: only 'summary' doc allowed for owner; list/delete/negative balances denied", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = pastTime(10000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("walletSnapshot").doc("summary").set({
      ownerId: ALICE_UID,
      availableBalance: 2500.0,
      pendingBalance: 500.0,
      totalEarned: 3000.0,
      totalWithdrawn: 0.0,
      sandboxAvailableBalance: 1500.0,
      sandboxPendingBalance: 0.0,
      sandboxTotalEarned: 1500.0,
      sandboxTotalWithdrawn: 0.0,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("walletSnapshot").doc("other").set({
      ownerId: ALICE_UID,
      availableBalance: 0,
      pendingBalance: 0,
      totalEarned: 0,
      totalWithdrawn: 0,
      sandboxAvailableBalance: 0,
      sandboxPendingBalance: 0,
      sandboxTotalEarned: 0,
      sandboxTotalWithdrawn: 0,
      createdAt: created,
      updatedAt: created,
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("walletSnapshot").doc("summary").update({
      availableBalance: -10,
      updatedAt: pastTime(500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("walletSnapshot").doc("summary").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("walletSnapshot").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("walletSnapshot").doc("summary").delete());
});
