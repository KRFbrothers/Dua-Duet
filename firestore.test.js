const {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";

const [emulatorHost, emulatorPortStr] = (
  process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085"
).split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

let testEnv;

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

function dbFor(uid) {
  return uid
    ? testEnv.authenticatedContext(uid).firestore()
    : testEnv.unauthenticatedContext().firestore();
}

test("unauthenticated access is denied across all paths", async () => {
  const db = dbFor(null);
  const now = new Date(Date.now() - 1000);
  await assertFails(db.collection("users").doc(ALICE_UID).get());
  await assertFails(db.collection("users").doc(ALICE_UID).collection("channels").limit(20).get());
  await assertFails(
    db.collection("users").doc(ALICE_UID).collection("channels").doc("ch1").set({
      name: "Everything",
      subtitle: "Your main channel",
      rootChannel: true,
      badgeColor: "brown",
      agentName: "",
      createdAt: now,
      updatedAt: now,
    })
  );
});

test("owner profile guards email immutability, collection listing, and temporal bounds", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set({
      displayName: "Fareed Ahmad",
      about: "Owner of Dua",
      username: "fareed",
      email: "fareed@example.com",
      taskAlertsEnabled: true,
      appearance: "light",
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users").limit(10).get());

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      appearance: "dark",
      accentColor: "violet",
      updatedAt: updated,
    })
  );

  // Invalid accentColor rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accentColor: "neon_invalid",
      updatedAt: updated,
    })
  );

  // Immutable email cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      email: "spoofed@example.com",
      updatedAt: updated,
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: updated,
    })
  );

  // updatedAt earlier than createdAt rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      appearance: "system",
      updatedAt: new Date(Date.now() - 20000),
    })
  );

  // Future timestamp rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      appearance: "system",
      updatedAt: new Date(Date.now() + 60000),
    })
  );
});

test("channels and messages enforce parent existence, batching, bounded queries, and isolation", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Invalid badgeColor rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("channels").doc("bad_ch").set({
      name: "Bad",
      subtitle: "",
      rootChannel: false,
      badgeColor: "neon_invalid",
      agentName: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Orphaned message without existing/batched parent channel rejected
  await assertFails(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("channels")
      .doc("missing_channel")
      .collection("messages")
      .doc("orphan_1")
      .set({
        role: "user",
        content: "Orphan message",
        thoughtSummary: "",
        channelTag: "",
        attachmentLabel: "",
        createdAt: created,
      })
  );

  // Batched channel + greeting message succeeds via existsAfter()
  const batch = aliceDb.batch();
  const chRef = aliceDb.collection("users").doc(ALICE_UID).collection("channels").doc("everything");
  const msgRef = chRef.collection("messages").doc("msg1");
  batch.set(chRef, {
    name: "Everything",
    subtitle: "Your main channel",
    rootChannel: true,
    badgeColor: "brown",
    agentName: "",
    createdAt: created,
    updatedAt: created,
  });
  batch.set(msgRef, {
    role: "user",
    content: "Multi agents ka kaam kya next step",
    thoughtSummary: "",
    channelTag: "#dua-gen-ai",
    attachmentLabel: "",
    createdAt: created,
  });
  await assertSucceeds(batch.commit());

  // Batched message creation + channel updatedAt sync succeeds
  const msgBatch = aliceDb.batch();
  msgBatch.set(chRef.collection("messages").doc("msg2"), {
    role: "assistant",
    content: "Here is the next step.",
    thoughtSummary: "Reasoning",
    channelTag: "Everything",
    attachmentLabel: "",
    createdAt: updated,
  });
  msgBatch.update(chRef, { updatedAt: updated });
  await assertSucceeds(msgBatch.commit());

  // Mutating rootChannel rejected
  await assertFails(chRef.update({ rootChannel: false, updatedAt: updated }));

  // Bounded list queries succeed; unbounded or > 100 fail
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("channels")
      .orderBy("rootChannel", "desc")
      .orderBy("updatedAt", "desc")
      .limit(50)
      .get()
  );
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("channels").get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("channels").limit(101).get());

  await assertSucceeds(chRef.collection("messages").orderBy("createdAt", "desc").limit(25).get());
  await assertFails(chRef.collection("messages").orderBy("createdAt", "desc").get());

  // Cross-user isolation
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("channels").limit(20).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("channels").doc("everything").collection("messages").limit(20).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("channels").doc("everything").delete());

  await assertSucceeds(chRef.collection("messages").doc("msg1").delete());
});

test("artifacts, memories, automations, and agents validate minimal updates, filtered queries, and user isolation", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("artifacts").doc("art1").set({
      title: "Design System Creation",
      kind: "Agent",
      sourceTag: "My chats",
      summary: "Dua Warm Android tokens",
      bookmarked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Minimal boolean partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("artifacts").doc("art1").update({
      bookmarked: true,
      updatedAt: updated,
    })
  );

  // Filtered + ordered bounded query succeeds; unbounded fails
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("artifacts")
      .where("kind", "==", "Agent")
      .orderBy("updatedAt", "desc")
      .limit(20)
      .get()
  );
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("artifacts").get());

  // @DocumentId `id` field rejected in write payload
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("artifacts").doc("artExtra").set({
      id: "artExtra",
      title: "Extra ID",
      kind: "Agent",
      sourceTag: "",
      summary: "",
      bookmarked: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem1").set({
      title: "Adopt warm-toned color palette",
      hub: "actions",
      category: "NEXT ACTIONS",
      body: "Adopt a warm-toned color palette for personal projects.",
      tags: "#dua #warm",
      highlightedNew: true,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem1").update({
      completed: true,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .where("hub", "==", "actions")
      .orderBy("updatedAt", "desc")
      .limit(20)
      .get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("automations").doc("auto1").set({
      title: "Weekly AI techniques & design review",
      schedule: "Weekly at 10:00 · 2 steps · Content Creator",
      category: "my",
      agentName: "Content Creator",
      enabled: true,
      triggerType: "schedule",
      triggerConfig: "Weekly at 10:00",
      stepsJson: JSON.stringify([
        { id: "step_1", stepType: "agent_prompt", title: "Gather AI notes", agentName: "Content Creator", targetChannel: "dua-gen-ai", instruction: "Summarize trends" },
        { id: "step_2", stepType: "channel_post", title: "Post digest", agentName: "Dua Assistant", targetChannel: "Everything", instruction: "Publish digest" }
      ]),
      stepCount: 2,
      lastRunStatus: "Idle",
      lastRunSummary: "",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid triggerType rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("automations").doc("auto1").update({
      triggerType: "webhook_unapproved",
      updatedAt: updated,
    })
  );

  // stepCount above 10 rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("automations").doc("auto1").update({
      stepCount: 15,
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("automations").doc("auto1").update({
      enabled: false,
      lastRunStatus: "Success",
      lastRunSummary: "Completed 2 workflow steps.",
      updatedAt: updated,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("automations")
      .where("category", "==", "my")
      .where("enabled", "==", false)
      .orderBy("createdAt", "desc")
      .limit(20)
      .get()
  );

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("agents").doc("ag1").set({
      name: "Dua Architect",
      description: "Kotlin & Compose specialist",
      systemPrompt: "Design Material 3 screens.",
      teamAgent: false,
      department: "ENGINEERING",
      tags: "compose,m3",
      memberCount: 1,
      createdAt: created,
    })
  );

  // Immutable teamAgent cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("agents").doc("ag1").update({
      teamAgent: true,
    })
  );

  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agents")
      .where("teamAgent", "==", false)
      .orderBy("createdAt", "asc")
      .limit(20)
      .get()
  );

  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("agents").doc("ag2").set({
      name: "Intruder",
      description: "",
      systemPrompt: "",
      teamAgent: false,
      department: "",
      tags: "",
      memberCount: 1,
      createdAt: created,
    })
  );

  await assertFails(aliceDb.collection("randomCollection").doc("doc1").get());
});

test("document embeddings enforce owner isolation, immutable source fields, bounded queries, and valid status", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("embeddings").doc("emb_1").set({
      title: "Dua Warm Design Spec",
      sourceType: "Document",
      sourceRefId: "art_design_system",
      contentPreview: "Tokens, typography, and frosted capsule surfaces.",
      embeddingModel: "gemini-embedding-001",
      vectorDimensions: 768,
      chunkCount: 4,
      tokenCount: 520,
      status: "Indexed",
      includedInGraph: true,
      semanticTags: "#dua-warm #tokens #design-system",
      linkedHub: "topic",
      clusterCategory: "DESIGN SYSTEM",
      chunkSummaries: "Color tokens & contrast\nAnthropic Serif + Sans scale",
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("embeddings").doc("emb_1").update({
      includedInGraph: false,
      status: "Paused",
      updatedAt: updated,
    })
  );

  // Invalid status rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("embeddings").doc("emb_1").update({
      status: "BrokenStatus",
      updatedAt: updated,
    })
  );

  // Immutable sourceType cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("embeddings").doc("emb_1").update({
      sourceType: "Upload",
      updatedAt: updated,
    })
  );

  // Bounded filtered query succeeds; unbounded fails
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("embeddings")
      .where("status", "==", "Paused")
      .orderBy("updatedAt", "desc")
      .limit(20)
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("embeddings").get()
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("embeddings").limit(20).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("embeddings").doc("emb_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("embeddings").doc("emb_1").delete()
  );
});

test("agent metrics enforce owner isolation, immutable records, bounded queries, and valid bounds", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const created = new Date(Date.now() - 5000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("agentMetrics").doc("met_1").set({
      agentName: "Full-Stack Delivery Guild",
      teamAgent: true,
      sourceKind: "workflow",
      channelName: "dua-gen-ai",
      modelUsed: "gemini-4-carbon",
      executionMs: 1840,
      promptTokens: 420,
      outputTokens: 310,
      totalTokens: 730,
      success: true,
      errorSummary: "",
      createdAt: created,
    })
  );

  // Immutable telemetry records reject updates
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("agentMetrics").doc("met_1").update({
      success: false,
    })
  );

  // Invalid sourceKind rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("agentMetrics").doc("met_bad_kind").set({
      agentName: "Content Creator",
      teamAgent: false,
      sourceKind: "unknown_source",
      channelName: "Everything",
      modelUsed: "gemini-4-carbon",
      executionMs: 920,
      promptTokens: 120,
      outputTokens: 95,
      totalTokens: 215,
      success: true,
      errorSummary: "",
      createdAt: created,
    })
  );

  // Negative executionMs rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("agentMetrics").doc("met_neg").set({
      agentName: "Content Creator",
      teamAgent: false,
      sourceKind: "chat",
      channelName: "Everything",
      modelUsed: "gemini-4-carbon",
      executionMs: -50,
      promptTokens: 120,
      outputTokens: 95,
      totalTokens: 215,
      success: true,
      errorSummary: "",
      createdAt: created,
    })
  );

  // Bounded query succeeds; unbounded fails
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("agentMetrics")
      .orderBy("createdAt", "desc")
      .limit(50)
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("agentMetrics").get()
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("agentMetrics").limit(20).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("agentMetrics").doc("met_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("agentMetrics").doc("met_1").delete()
  );
});

test("workspace tasks enforce owner isolation, status/priority enum validation, immutable createdAt, and bounded queries", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").set({
      title: "Add backend safety fixes to Dua",
      summary: "The safety patch handles token refresh",
      status: "ready_for_review",
      priority: "high",
      channelId: "dua_gen_ai",
      channelTag: "dua-gen-ai",
      assignedAgentName: "Full-Stack Delivery Guild",
      assignedTeamAgent: true,
      attachmentTitle: "Dua deploy steps, 15 Dec 2026",
      attachmentMeta: "Dec 15, 2026",
      attachmentBody: "TL;DR: Verify main commits before release.",
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial update succeeds
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      status: "completed",
      priority: "urgent",
      assignedAgentName: "Product Launch War Room",
      assignedTeamAgent: true,
      completed: true,
      updatedAt: updated,
    })
  );

  // Invalid status rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      status: "invalid_status",
      updatedAt: updated,
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: updated,
    })
  );

  // Bounded query succeeds; unbounded fails
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("tasks")
      .orderBy("updatedAt", "desc")
      .limit(50)
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").get()
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").limit(20).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("tasks").doc("task_1").delete()
  );
});

test("memory space snippets, context, and knowledge items enforce kind enum, pinnedContext, immutable createdAt, and bounded queries", async () => {
  const aliceDb = dbFor(ALICE_UID);
  const bobDb = dbFor(BOB_UID);
  const created = new Date(Date.now() - 10000);
  const updated = new Date(Date.now() - 1000);

  // Create a snippet memory item
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_snip_1").set({
      title: "Firestore Bounded Flow Helper",
      hub: "topic",
      kind: "snippet",
      category: "ENGINEERING",
      body: "snapshots().map { it.toObjects(Model::class.java) }",
      tags: "#kotlin #firestore",
      pinnedContext: true,
      sourceChannel: "dua-gen-ai",
      highlightedNew: true,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Create a context memory item
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_ctx_1").set({
      title: "Dua Warm Design Guardrails",
      hub: "profile",
      kind: "context",
      category: "DESIGN SYSTEM",
      body: "Always use Warm Paper #FAF9F5 and 48dp touch targets.",
      tags: "#dua-warm #accessibility",
      pinnedContext: true,
      sourceChannel: "Everything",
      highlightedNew: false,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Invalid kind rejected
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_bad_kind").set({
      title: "Invalid kind",
      hub: "topic",
      kind: "secret_admin_kind",
      category: "WORKSPACE",
      body: "Body",
      tags: "#bad",
      pinnedContext: false,
      sourceChannel: "",
      highlightedNew: true,
      completed: false,
      createdAt: created,
      updatedAt: created,
    })
  );

  // Valid partial updates: toggle pinnedContext and re-organize category/kind
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_snip_1").update({
      pinnedContext: false,
      kind: "knowledge",
      category: "ARCHITECTURE",
      updatedAt: updated,
    })
  );

  // Immutable createdAt cannot change
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_snip_1").update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: updated,
    })
  );

  // Bounded all-memories query & pinnedContext query succeed; unbounded fails
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .orderBy("updatedAt", "desc")
      .limit(60)
      .get()
  );
  await assertSucceeds(
    aliceDb
      .collection("users")
      .doc(ALICE_UID)
      .collection("memories")
      .where("pinnedContext", "==", true)
      .limit(25)
      .get()
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").get()
  );

  // Cross-user isolation
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").limit(20).get()
  );
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_snip_1").delete()
  );
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("memories").doc("mem_snip_1").delete()
  );
});

