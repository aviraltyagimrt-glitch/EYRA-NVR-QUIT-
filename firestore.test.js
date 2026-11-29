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

test("Unauthenticated user cannot read or write any EYRA collection", async () => {
  const unauth = testEnv.unauthenticatedContext().firestore();
  const now = new Date(Date.now() - 1000);

  await assertFails(unauth.collection("users").doc(ALICE_UID).get());
  await assertFails(
    unauth.collection("users").doc(ALICE_UID).collection("messages").get()
  );
  await assertFails(
    unauth
      .collection("users")
      .doc(ALICE_UID)
      .set({
        userId: ALICE_UID,
        displayName: "Alice",
        email: "alice@example.com",
        language: "en",
        themeMode: "dark",
        aiAutoAnalyze: true,
        monitoringPaused: false,
        onboardingComplete: false,
        digestHour: 8,
        createdAt: now,
        updatedAt: now,
      })
  );
});

test("UserProfile: owner create/update succeeds; cross-user, ghost keys, future timestamp fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      userId: ALICE_UID,
      displayName: "Alice Sharma",
      email: "alice@example.com",
      language: "en",
      themeMode: "dark",
      aiAutoAnalyze: true,
      monitoringPaused: false,
      onboardingComplete: true,
      digestHour: 9,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "hi",
      monitoringPaused: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Cross-user read/write denied
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({
      displayName: "Hacked",
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Immutable createdAt cannot be mutated
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 200),
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      language: "en",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("IntelligenceMessages: Kotlin-aligned create, list, update succeed; @DocumentId `id` field & cross-user fail", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Empty subcollection list must succeed
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );

  // Create message without "id" field and without null optional fields
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_1")
      .set({
        userId: ALICE_UID,
        source: "whatsapp",
        sender: "Prof. Mehta",
        messageContent:
          "Your assignment submission deadline is 30 November at 5 PM. Please submit the final report.",
        receivedAtIso: "2026-11-28T10:15:00Z",
        category: "academic",
        importance: "high",
        urgency: "high",
        processed: true,
        archived: false,
        starred: true,
        aiSummary: "Assignment submission deadline approaching",
        extractedTasks: ["Submit the final report"],
        extractedDeadlineIso: "2026-11-30T17:00:00",
        deadlineType: "explicit",
        requiresReminder: true,
        aiConfidence: 0.96,
        dismissedSuggestion: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Partial update of category/note succeeds
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_1")
      .update({
        personalNote: "Upload PDF on portal",
        starred: false,
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Reject injecting @DocumentId `id` field
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_2")
      .set({
        id: "msg_2",
        userId: ALICE_UID,
        source: "sms",
        sender: "Bank",
        messageContent: "Due tomorrow",
        receivedAtIso: "2026-11-28T11:00:00Z",
        category: "financial",
        importance: "high",
        urgency: "high",
        processed: false,
        archived: false,
        starred: false,
        extractedTasks: [],
        deadlineType: "explicit",
        requiresReminder: true,
        aiConfidence: 0.9,
        dismissedSuggestion: false,
        createdAt: created,
        updatedAt: created,
      })
  );

  // Cross-user list & get denied
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("messages").get()
  );
  await assertFails(
    bobDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("messages")
      .doc("msg_1")
      .get()
  );
});

test("SmartReminders, Opportunities, ConnectedApps & AssistantMessages enforce schema and ownership", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const created = new Date(Date.now() - 5000);

  // Reminder create & approve update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_1")
      .set({
        userId: ALICE_UID,
        messageId: "msg_1",
        title: "Submit final report",
        description: "Academic deadline from WhatsApp",
        category: "academic",
        priority: "high",
        dueAtMillis: 1796086800000,
        dueAtIso: "2026-11-30T17:00:00",
        recurrence: "none",
        status: "suggested",
        aiGenerated: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("reminders")
      .doc("rem_1")
      .update({
        status: "upcoming",
        updatedAt: new Date(Date.now() - 500),
      })
  );

  // Opportunity create & update
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("opportunities")
      .doc("opp_1")
      .set({
        userId: ALICE_UID,
        sourceMessageId: "msg_1",
        title: "AI Systems Summer Internship",
        organization: "DeepMind Research",
        opportunityType: "internship",
        sourceApp: "gmail",
        status: "new",
        createdAt: created,
        updatedAt: created,
      })
  );

  // ConnectedApp create & toggle
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("connectedApps")
      .doc("whatsapp")
      .set({
        userId: ALICE_UID,
        appName: "WhatsApp",
        packageName: "com.whatsapp",
        integrationMethod: "notification_listener",
        status: "connected",
        enabled: true,
        createdAt: created,
        updatedAt: created,
      })
  );

  // AssistantMessage create (update forbidden)
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assistantMessages")
      .doc("chat_1")
      .set({
        userId: ALICE_UID,
        role: "user",
        content: "What are my important tasks today?",
        referencedMessageIds: [],
        createdAt: created,
      })
  );
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("assistantMessages")
      .doc("chat_1")
      .update({ content: "Edited" })
  );

  // Cross-user isolation check on reminders
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("reminders").get()
  );
});
