const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const { describe, it, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const RULES_PATH = "firestore.rules";

function validTimestamp() {
  return new Date(Date.now() - 1000);
}

function futureTimestamp() {
  return new Date(Date.now() + 60_000);
}

describe("Daily Hisab Firestore Security Rules", () => {
  let testEnv;

  before(async () => {
    testEnv = await initializeTestEnvironment({
      projectId: PROJECT_ID,
      firestore: {
        host: "127.0.0.1",
        port: 8085,
        rules: fs.readFileSync(RULES_PATH, "utf8"),
      },
    });
  });

  beforeEach(async () => {
    await testEnv.clearFirestore();
  });

  after(async () => {
    if (testEnv) {
      await testEnv.cleanup();
    }
  });

  it("denies all unauthenticated reads and writes across all collections", async () => {
    const anonDb = testEnv.unauthenticatedContext().firestore();
    await assertFails(anonDb.collection("users").doc("alice").get());
    await assertFails(anonDb.collection("users").get());
    await assertFails(anonDb.collection("users").doc("alice").collection("accounts").get());
    await assertFails(
      anonDb.collection("users").doc("alice").set({
        userId: "alice",
        displayName: "Alice",
        languageCode: "en",
        currencyCode: "PKR",
        accountCount: 1,
        transactionCount: 0,
        lastSyncedAt: Date.now(),
        createdAt: validTimestamp(),
        updatedAt: validTimestamp(),
      })
    );
  });

  it("allows owner to create, read, and update UserCloudProfile while blocking list and cross-user access", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();
    const ts = validTimestamp();

    const profileRef = aliceDb.collection("users").doc("alice");
    await assertSucceeds(
      profileRef.set({
        userId: "alice",
        displayName: "Alice",
        email: "alice@example.com",
        languageCode: "en",
        currencyCode: "PKR",
        accountCount: 2,
        transactionCount: 5,
        lastSyncedAt: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
    );

    await assertSucceeds(profileRef.get());
    await assertFails(aliceDb.collection("users").get());
    await assertFails(bobDb.collection("users").doc("alice").get());

    // Valid update preserving immutable userId & createdAt
    await assertSucceeds(
      profileRef.update({
        displayName: "Alice Khan",
        languageCode: "ur",
        accountCount: 3,
        updatedAt: validTimestamp(),
      })
    );

    // Rejects tampering immutable createdAt or userId
    await assertFails(
      profileRef.update({
        createdAt: new Date(Date.now() - 5000),
        updatedAt: validTimestamp(),
      })
    );
    await assertFails(
      profileRef.update({
        userId: "bob",
        updatedAt: validTimestamp(),
      })
    );

    // Rejects unknown/ghost fields (like serialized Kotlin "id")
    await assertFails(
      aliceDb.collection("users").doc("alice").update({
        id: "alice",
        updatedAt: validTimestamp(),
      })
    );

    // Rejects future timestamp
    await assertFails(
      profileRef.update({
        displayName: "Future Alice",
        updatedAt: futureTimestamp(),
      })
    );
  });

  it("validates CloudAccount create/update/list and enforces owner isolation", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();
    const ts = validTimestamp();
    const accRef = aliceDb.collection("users").doc("alice").collection("accounts").doc("acc_cash_PKR");

    await assertSucceeds(
      accRef.set({
        userId: "alice",
        name: "Cash in Hand",
        accountType: "ASSET",
        subtype: "CASH",
        currencyCode: "PKR",
        openingBalanceMinor: 500000,
        systemAccount: false,
        archived: false,
        localCreatedAt: Date.now() - 10000,
        localUpdatedAt: Date.now() - 5000,
        version: 1,
        createdAt: ts,
        updatedAt: ts,
      })
    );

    await assertSucceeds(aliceDb.collection("users").doc("alice").collection("accounts").get());
    await assertFails(bobDb.collection("users").doc("alice").collection("accounts").get());
    await assertFails(bobDb.collection("users").doc("alice").collection("accounts").doc("acc_cash_PKR").get());

    // Valid update
    await assertSucceeds(
      accRef.update({
        name: "Wallet Cash",
        archived: true,
        localUpdatedAt: Date.now(),
        version: 2,
        updatedAt: validTimestamp(),
      })
    );

    // Invalid accountType rejected
    await assertFails(
      accRef.update({
        accountType: "INVALID_TYPE",
        updatedAt: validTimestamp(),
      })
    );

    // Ghost field "isArchived" rejected
    await assertFails(
      aliceDb.collection("users").doc("alice").collection("accounts").doc("acc_bad").set({
        userId: "alice",
        name: "Bad",
        accountType: "ASSET",
        subtype: "CASH",
        currencyCode: "PKR",
        openingBalanceMinor: 0,
        systemAccount: false,
        archived: false,
        isArchived: false,
        localCreatedAt: 100,
        localUpdatedAt: 100,
        version: 1,
        createdAt: ts,
        updatedAt: ts,
      })
    );
  });

  it("validates CloudTransaction with native entries array and optional fields", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();
    const ts = validTimestamp();
    const txRef = aliceDb.collection("users").doc("alice").collection("transactions").doc("tx_001");

    await assertSucceeds(
      txRef.set({
        userId: "alice",
        type: "EXPENSE",
        categoryId: "cat_food",
        description: "Groceries",
        transactionDate: Date.now() - 2000,
        currencyCode: "PKR",
        status: "POSTED",
        entries: [
          { id: "le_1", accountId: "acc_sys_expense_PKR", debitMinor: 150000, creditMinor: 0 },
          { id: "le_2", accountId: "acc_cash_PKR", debitMinor: 0, creditMinor: 150000 },
        ],
        localCreatedAt: Date.now() - 2000,
        localUpdatedAt: Date.now() - 2000,
        version: 1,
        createdAt: ts,
        updatedAt: ts,
      })
    );

    await assertSucceeds(aliceDb.collection("users").doc("alice").collection("transactions").get());
    await assertFails(bobDb.collection("users").doc("alice").collection("transactions").get());

    // Reversal update succeeds
    await assertSucceeds(
      txRef.update({
        status: "REVERSED",
        localUpdatedAt: Date.now(),
        version: 2,
        updatedAt: validTimestamp(),
      })
    );

    // Empty entries list rejected
    await assertFails(
      aliceDb.collection("users").doc("alice").collection("transactions").doc("tx_empty").set({
        userId: "alice",
        type: "EXPENSE",
        transactionDate: Date.now(),
        currencyCode: "PKR",
        status: "POSTED",
        entries: [],
        localCreatedAt: Date.now(),
        localUpdatedAt: Date.now(),
        version: 1,
        createdAt: ts,
        updatedAt: ts,
      })
    );
  });

  it("validates CloudLoan and CloudReminder owner-only CRUD and bounds", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();
    const ts = validTimestamp();

    const loanRef = aliceDb.collection("users").doc("alice").collection("loans").doc("loan_01");
    await assertSucceeds(
      loanRef.set({
        userId: "alice",
        personName: "Bilal",
        direction: "LENT",
        currencyCode: "PKR",
        principalMinor: 500000,
        notes: "Short-term loan",
        status: "ACTIVE",
        accountId: "acc_cash_PKR",
        initialTransactionId: "tx_loan_01",
        localCreatedAt: Date.now(),
        localUpdatedAt: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertFails(bobDb.collection("users").doc("alice").collection("loans").get());

    // Zero principal rejected
    await assertFails(
      aliceDb.collection("users").doc("alice").collection("loans").doc("loan_bad").set({
        userId: "alice",
        personName: "Bilal",
        direction: "LENT",
        currencyCode: "PKR",
        principalMinor: 0,
        status: "ACTIVE",
        accountId: "acc_cash_PKR",
        initialTransactionId: "tx_loan_02",
        localCreatedAt: Date.now(),
        localUpdatedAt: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
    );

    const remRef = aliceDb.collection("users").doc("alice").collection("reminders").doc("rem_01");
    await assertSucceeds(
      remRef.set({
        userId: "alice",
        title: "Pay electricity bill",
        amountMinor: 1200000,
        currencyCode: "PKR",
        dueDate: Date.now() + 86400000,
        status: "PENDING",
        localCreatedAt: Date.now(),
        localUpdatedAt: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertSucceeds(
      remRef.update({
        status: "DONE",
        localUpdatedAt: Date.now(),
        updatedAt: validTimestamp(),
      })
    );
    await assertFails(bobDb.collection("users").doc("alice").collection("reminders").doc("rem_01").delete());
  });

  it("validates CloudCategory, CloudCustodyPerson, CloudSavingsGoal, CloudBudget, and CloudRecurringRule", async () => {
    const aliceDb = testEnv.authenticatedContext("alice").firestore();
    const bobDb = testEnv.authenticatedContext("bob").firestore();
    const ts = validTimestamp();

    const catRef = aliceDb.collection("users").doc("alice").collection("categories").doc("cat_custom_1");
    await assertSucceeds(
      catRef.set({
        userId: "alice",
        name: "Coffee",
        type: "EXPENSE",
        iconKey: "category",
        systemCategory: false,
        localCreatedAt: Date.now(),
        localUpdatedAt: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertFails(bobDb.collection("users").doc("alice").collection("categories").get());

    const custodyRef = aliceDb.collection("users").doc("alice").collection("custody_people").doc("cust_1");
    await assertSucceeds(
      custodyRef.set({
        userId: "alice",
        name: "Uncle Tariq",
        currencyCode: "PKR",
        operations: [
          {
            id: "cop_1",
            type: "RECEIVED",
            amountMinor: 2500000,
            accountId: "acc_cash_PKR",
            transactionId: "tx_c1",
            date: Date.now(),
            createdAt: Date.now(),
          },
        ],
        localCreatedAt: Date.now(),
        localUpdatedAt: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertFails(bobDb.collection("users").doc("alice").collection("custody_people").get());

    const goalRef = aliceDb.collection("users").doc("alice").collection("savings_goals").doc("goal_1");
    await assertSucceeds(
      goalRef.set({
        userId: "alice",
        name: "Hajj Fund",
        targetMinor: 150000000,
        currencyCode: "PKR",
        priority: "HIGH",
        status: "ACTIVE",
        allocations: [],
        localCreatedAt: Date.now(),
        localUpdatedAt: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertFails(bobDb.collection("users").doc("alice").collection("savings_goals").get());

    const budgetRef = aliceDb.collection("users").doc("alice").collection("budgets").doc("bud_1");
    await assertSucceeds(
      budgetRef.set({
        userId: "alice",
        categoryId: "cat_food",
        amountMinor: 3000000,
        currencyCode: "PKR",
        period: "MONTHLY",
        localCreatedAt: Date.now(),
        localUpdatedAt: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertFails(bobDb.collection("users").doc("alice").collection("budgets").get());

    const ruleRef = aliceDb.collection("users").doc("alice").collection("recurring_rules").doc("rule_1");
    await assertSucceeds(
      ruleRef.set({
        userId: "alice",
        type: "INCOME",
        title: "Monthly Salary",
        amountMinor: 15000000,
        accountId: "acc_bank_PKR",
        categoryId: "cat_salary",
        frequency: "MONTHLY",
        nextDate: Date.now() + 86400000,
        active: true,
        localCreatedAt: Date.now(),
        createdAt: ts,
        updatedAt: ts,
      })
    );
    await assertSucceeds(
      ruleRef.update({
        active: false,
        updatedAt: validTimestamp(),
      })
    );
    await assertFails(bobDb.collection("users").doc("alice").collection("recurring_rules").get());
  });
});
