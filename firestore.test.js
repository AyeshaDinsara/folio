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

test("Unauthenticated user: cannot read or write expenses, budgets, or preferences", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const pastTime = new Date(Date.now() - 1000);

  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertFails(
    unauthDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("exp_1")
      .set({
        userId: ALICE_UID,
        amountCents: 1250,
        merchant: "Trader Joe's",
        description: "Weekly groceries",
        category: "GROCERIES",
        autoCategorized: true,
        expenseDateMillis: Date.now(),
        monthKey: "2026-11",
        createdAt: pastTime,
        updatedAt: pastTime,
      })
  );
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("budgets").get()
  );
});

test("Owner: valid Kotlin-mirrored expense create, partial update, list, and delete succeed", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const expensesCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("expenses");

  // Create without `@DocumentId` id field and with optional autoCategoryReason
  await assertSucceeds(
    expensesCol.doc("exp_1").set({
      userId: ALICE_UID,
      amountCents: 2499,
      merchant: "Trader Joe's",
      description: "Organic produce and milk",
      category: "GROCERIES",
      autoCategorized: true,
      autoCategoryReason: "Supermarket food purchase",
      expenseDateMillis: Date.now(),
      monthKey: "2026-11",
      createdAt: created,
      updatedAt: created,
    })
  );

  // List subcollection (mirrors Kotlin repository query)
  await assertSucceeds(
    expensesCol.orderBy("expenseDateMillis", "desc").get()
  );

  // Partial update preserving userId and createdAt
  await assertSucceeds(
    expensesCol.doc("exp_1").update({
      amountCents: 2799,
      category: "DINING",
      autoCategorized: false,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Delete owned expense
  await assertSucceeds(expensesCol.doc("exp_1").delete());
});

test("Owner: rejects invalid expense payloads, @DocumentId leakage, future timestamps, and immutable field mutation", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const created = new Date(Date.now() - 5000);
  const expensesCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("expenses");

  // Reject `@DocumentId` id field on create
  await assertFails(
    expensesCol.doc("exp_bad_id").set({
      id: "exp_bad_id",
      userId: ALICE_UID,
      amountCents: 1000,
      merchant: "Cafe",
      description: "Coffee",
      category: "DINING",
      autoCategorized: true,
      expenseDateMillis: Date.now(),
      monthKey: "2026-11",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject non-positive amountCents
  await assertFails(
    expensesCol.doc("exp_zero").set({
      userId: ALICE_UID,
      amountCents: 0,
      merchant: "Cafe",
      description: "Coffee",
      category: "DINING",
      autoCategorized: true,
      expenseDateMillis: Date.now(),
      monthKey: "2026-11",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject unknown category enum
  await assertFails(
    expensesCol.doc("exp_bad_cat").set({
      userId: ALICE_UID,
      amountCents: 500,
      merchant: "Cafe",
      description: "Coffee",
      category: "CRYPTO",
      autoCategorized: true,
      expenseDateMillis: Date.now(),
      monthKey: "2026-11",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Reject future timestamp
  await assertFails(
    expensesCol.doc("exp_future").set({
      userId: ALICE_UID,
      amountCents: 500,
      merchant: "Cafe",
      description: "Coffee",
      category: "DINING",
      autoCategorized: true,
      expenseDateMillis: Date.now(),
      monthKey: "2026-11",
      createdAt: new Date(Date.now() + 60000),
      updatedAt: new Date(Date.now() + 60000),
    })
  );

  // Seed valid expense then attempt immutable createdAt change and ghost field injection
  await assertSucceeds(
    expensesCol.doc("exp_valid").set({
      userId: ALICE_UID,
      amountCents: 1500,
      merchant: "Metro",
      description: "Train ticket",
      category: "TRANSPORT",
      autoCategorized: true,
      expenseDateMillis: Date.now(),
      monthKey: "2026-11",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertFails(
    expensesCol.doc("exp_valid").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertFails(
    expensesCol.doc("exp_valid").update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Cross-user isolation: Bob cannot read or write Alice's expenses, budgets, or settings", async () => {
  const past = new Date(Date.now() - 5000);
  await testEnv.withSecurityRulesDisabled(async (context) => {
    const adminDb = context.firestore();
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("alice_exp")
      .set({
        userId: ALICE_UID,
        amountCents: 4200,
        merchant: "Whole Foods",
        description: "Groceries",
        category: "GROCERIES",
        autoCategorized: true,
        expenseDateMillis: Date.now(),
        monthKey: "2026-11",
        createdAt: past,
        updatedAt: past,
      });
    await adminDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("ENTERTAINMENT")
      .set({
        userId: ALICE_UID,
        category: "ENTERTAINMENT",
        monthlyLimitCents: 20000,
        warningThresholdPercent: 80,
        createdAt: past,
        updatedAt: past,
      });
  });

  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("expenses").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("expenses")
      .doc("alice_exp")
      .get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("budgets")
      .doc("ENTERTAINMENT")
      .update({ monthlyLimitCents: 99999, updatedAt: new Date(Date.now() - 500) })
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("settings")
      .doc("preferences")
      .set({
        userId: BOB_UID,
        currencyCode: "USD",
        createdAt: past,
        updatedAt: past,
      })
  );
});

test("Owner: category budgets & user preferences enforce strict schema and key parity", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const budgetsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("budgets");

  // Create budget where docId == category
  await assertSucceeds(
    budgetsCol.doc("SHOPPING").set({
      userId: ALICE_UID,
      category: "SHOPPING",
      monthlyLimitCents: 30000,
      warningThresholdPercent: 80,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject mismatched docId != category
  await assertFails(
    budgetsCol.doc("DINING").set({
      userId: ALICE_UID,
      category: "ENTERTAINMENT",
      monthlyLimitCents: 15000,
      warningThresholdPercent: 80,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject out-of-range threshold
  await assertFails(
    budgetsCol.doc("DINING").set({
      userId: ALICE_UID,
      category: "DINING",
      monthlyLimitCents: 15000,
      warningThresholdPercent: 100,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Partial update on budget
  await assertSucceeds(
    budgetsCol.doc("SHOPPING").update({
      monthlyLimitCents: 35000,
      warningThresholdPercent: 85,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // List budgets
  await assertSucceeds(budgetsCol.get());

  // Preferences docId == 'preferences'
  const settingsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings");

  await assertSucceeds(
    settingsCol.doc("preferences").set({
      userId: ALICE_UID,
      currencyCode: "USD",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    settingsCol.doc("preferences").update({
      currencyCode: "JPY",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  await assertSucceeds(
    settingsCol.doc("preferences").update({
      currencyCode: "SGD",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  for (const globalCode of ["CAD", "AUD", "CHF", "BRL", "NGN", "ZAR", "KZT", "NZD", "XAF", "ZWG"]) {
    await assertSucceeds(
      settingsCol.doc("preferences").update({
        currencyCode: globalCode,
        updatedAt: new Date(Date.now() - 350),
      })
    );
  }

  await assertFails(
    settingsCol.doc("preferences").update({
      currencyCode: "XYZ",
      updatedAt: new Date(Date.now() - 300),
    })
  );

  await assertFails(
    settingsCol.doc("other_doc").set({
      userId: ALICE_UID,
      currencyCode: "USD",
      createdAt: past,
      updatedAt: past,
    })
  );
});

test("Owner and isolation rules for permanent and month-specific salaryPlans", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 5000);

  const alicePlansCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("salaryPlans");

  // Unauthenticated access denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("salaryPlans").get()
  );

  // Create permanent plan
  await assertSucceeds(
    alicePlansCol.doc("permanent").set({
      userId: ALICE_UID,
      planScope: "permanent",
      salaryCents: 5000000,
      savingsGoalCents: 1000000,
      permanent: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Create month-specific plan
  await assertSucceeds(
    alicePlansCol.doc("2026-11").set({
      userId: ALICE_UID,
      planScope: "2026-11",
      salaryCents: 6000000,
      savingsGoalCents: 1500000,
      permanent: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // List plans
  await assertSucceeds(alicePlansCol.get());

  // Partial update on permanent plan
  await assertSucceeds(
    alicePlansCol.doc("permanent").update({
      salaryCents: 5500000,
      savingsGoalCents: 1200000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject savingsGoalCents > salaryCents
  await assertFails(
    alicePlansCol.doc("2026-12").set({
      userId: ALICE_UID,
      planScope: "2026-12",
      salaryCents: 100000,
      savingsGoalCents: 150000,
      permanent: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject invalid planId or mismatched permanent boolean
  await assertFails(
    alicePlansCol.doc("invalid_id").set({
      userId: ALICE_UID,
      planScope: "invalid_id",
      salaryCents: 100000,
      savingsGoalCents: 10000,
      permanent: false,
      createdAt: past,
      updatedAt: past,
    })
  );
  await assertFails(
    alicePlansCol.doc("2026-12").set({
      userId: ALICE_UID,
      planScope: "2026-12",
      salaryCents: 100000,
      savingsGoalCents: 10000,
      permanent: true,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject cross-user access by Bob
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("salaryPlans").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("salaryPlans")
      .doc("permanent")
      .update({ salaryCents: 1, updatedAt: new Date(Date.now() - 500) })
  );

  // Owner delete succeeds
  await assertSucceeds(alicePlansCol.doc("2026-11").delete());
});

test("Owner and isolation rules for workSchedules (working days, holidays, poya days, leaves, daily costs)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const past = new Date(Date.now() - 5000);

  const aliceSchedCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("workSchedules");

  // Unauthenticated denied
  await assertFails(
    unauthDb.collection("users").doc(ALICE_UID).collection("workSchedules").get()
  );

  // Valid create
  await assertSucceeds(
    aliceSchedCol.doc("2026-11").set({
      userId: ALICE_UID,
      monthKey: "2026-11",
      workDaysOfWeek: [1, 2, 3, 4, 5],
      extraWorkDates: [],
      offWorkDates: [20],
      holidayDates: [10],
      poyaDates: [24],
      leaveDates: [18],
      salaryDayOfMonth: 25,
      dailyTransportCostCents: 50000,
      dailyFixedCostCents: 30000,
      fixedCostOnWorkDaysOnly: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // List succeeds for owner
  await assertSucceeds(aliceSchedCol.get());

  // Partial update succeeds
  await assertSucceeds(
    aliceSchedCol.doc("2026-11").update({
      poyaDates: [24],
      leaveDates: [18, 19],
      salaryDayOfMonth: 28,
      dailyTransportCostCents: 65000,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject out-of-range salaryDayOfMonth or negative cost
  await assertFails(
    aliceSchedCol.doc("2026-12").set({
      userId: ALICE_UID,
      monthKey: "2026-12",
      workDaysOfWeek: [1, 2, 3, 4, 5],
      extraWorkDates: [],
      offWorkDates: [],
      holidayDates: [],
      poyaDates: [],
      leaveDates: [],
      salaryDayOfMonth: 35,
      dailyTransportCostCents: 0,
      dailyFixedCostCents: 0,
      fixedCostOnWorkDaysOnly: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject cross-user access by Bob
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("workSchedules").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("workSchedules")
      .doc("2026-11")
      .update({ salaryDayOfMonth: 1, updatedAt: new Date(Date.now() - 500) })
  );

  await assertSucceeds(aliceSchedCol.doc("2026-11").delete());
});

test("Owner and validation rules for residenceCountryCode on settings/preferences", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const prefRef = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("settings")
    .doc("preferences");

  await assertSucceeds(
    prefRef.set({
      userId: ALICE_UID,
      currencyCode: "LKR",
      residenceCountryCode: "LK",
      createdAt: past,
      updatedAt: past,
    })
  );

  await assertSucceeds(
    prefRef.update({
      residenceCountryCode: "IN",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid lowercase or 3-letter country code
  await assertFails(
    prefRef.update({
      residenceCountryCode: "lka",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

test("Owner and isolation rules for savingsGoals (car, dress, medicine, etc.)", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const past = new Date(Date.now() - 5000);
  const aliceGoalsCol = aliceDb
    .collection("users")
    .doc(ALICE_UID)
    .collection("savingsGoals");

  // Create valid savings goal
  await assertSucceeds(
    aliceGoalsCol.doc("goal_car").set({
      userId: ALICE_UID,
      title: "New Electric Car",
      targetAmountCents: 250000000,
      savedAmountCents: 50000000,
      categoryIconName: "car",
      isCompleted: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // List goals
  await assertSucceeds(
    aliceGoalsCol.orderBy("createdAt", "desc").get()
  );

  // Partial progress update
  await assertSucceeds(
    aliceGoalsCol.doc("goal_car").update({
      savedAmountCents: 250000000,
      isCompleted: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject negative saved amount
  await assertFails(
    aliceGoalsCol.doc("goal_car").update({
      savedAmountCents: -500,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Reject invalid target (0 or negative)
  await assertFails(
    aliceGoalsCol.doc("goal_bad").set({
      userId: ALICE_UID,
      title: "Dress",
      targetAmountCents: 0,
      savedAmountCents: 0,
      categoryIconName: "dress",
      isCompleted: false,
      createdAt: past,
      updatedAt: past,
    })
  );

  // Reject cross-user read and write by Bob
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("savingsGoals").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("savingsGoals")
      .doc("goal_car")
      .update({
        savedAmountCents: 100,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Delete owned goal
  await assertSucceeds(aliceGoalsCol.doc("goal_car").delete());
});

