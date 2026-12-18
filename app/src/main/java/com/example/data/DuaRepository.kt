package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write"),
}

fun handleFirestoreError(exception: Throwable, operationType: OperationType, path: String?): String {
    val causes = generateSequence(exception) { it.cause }
    val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
        ?: causes.firstOrNull { it !is CancellationException }
        ?: exception

    val currentUser = Firebase.auth.currentUser
    val providerInfoList = currentUser?.providerData?.map { provider ->
        JSONObject().apply {
            put("providerId", provider.providerId)
            put("email", provider.email)
        }
    } ?: emptyList()

    val authInfoJson = JSONObject().apply {
        put("userId", currentUser?.uid)
        put("email", currentUser?.email)
        put("emailVerified", currentUser?.isEmailVerified)
        put("tenantId", currentUser?.tenantId)
        put("providerInfo", JSONArray(providerInfoList))
    }

    val errorInfoJson = JSONObject().apply {
        put("error", rootError.message ?: rootError.toString())
        put("operationType", operationType.value)
        put("path", path)
        put("authInfo", authInfoJson)
    }

    val jsonString = errorInfoJson.toString()
    Log.e("FirestoreError", "Firestore Error: $jsonString")
    return jsonString
}

class DuaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId).snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeChannels(
        userId: String,
        limit: Int = CHANNEL_PAGE_SIZE,
    ): Flow<List<Channel>> = flow {
        val path = "users/$userId/channels"
        emitAll(
            userDoc(userId).collection("channels")
                .orderBy("rootChannel", Query.Direction.DESCENDING)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1, MAX_RULE_QUERY_LIMIT).toLong())
                .snapshots()
                .map { snap ->
                    snap.toObjects(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeLatestMessages(
        userId: String,
        channelId: String,
        pageSize: Int = MESSAGE_PAGE_SIZE,
    ): Flow<PagedSlice<ChatMessage>> = flow {
        val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val path = "users/$userId/channels/$channelId/messages"
        emitAll(
            userDoc(userId).collection("channels").document(channelId).collection("messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(safeLimit.toLong())
                .snapshots()
                .map { snap ->
                    val chronological = snap
                        .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .asReversed()
                    PagedSlice(
                        items = chronological,
                        lastSnapshot = snap.documents.lastOrNull(),
                        hasMore = snap.size() >= safeLimit,
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun loadOlderMessages(
        userId: String,
        channelId: String,
        beforeSnapshot: DocumentSnapshot,
        pageSize: Int = MESSAGE_PAGE_SIZE,
    ): Result<PagedSlice<ChatMessage>> {
        val path = "users/$userId/channels/$channelId/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val snap = userDoc(userId).collection("channels").document(channelId).collection("messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .startAfter(beforeSnapshot)
                .limit(safeLimit.toLong())
                .get()
                .await()
            val chronological = snap
                .toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                .asReversed()
            Result.success(
                PagedSlice(
                    items = chronological,
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.size() >= safeLimit,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun getRecentMessages(
        userId: String,
        channelId: String,
        limit: Int = 15,
    ): List<ChatMessage> {
        val path = "users/$userId/channels/$channelId/messages"
        return try {
            val safeLimit = limit.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val snap = userDoc(userId).collection("channels").document(channelId).collection("messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(safeLimit.toLong())
                .get()
                .await()
            snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).asReversed()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    private fun buildArtifactsQuery(
        userId: String,
        kindFilter: String?,
        sourceTagFilter: String?,
    ): Query {
        var q: Query = userDoc(userId).collection("artifacts")
        if (!kindFilter.isNullOrBlank()) {
            q = q.whereEqualTo("kind", kindFilter)
        } else if (!sourceTagFilter.isNullOrBlank()) {
            q = q.whereEqualTo("sourceTag", sourceTagFilter)
        }
        return q.orderBy("updatedAt", Query.Direction.DESCENDING)
    }

    fun observeArtifacts(
        userId: String,
        kindFilter: String? = null,
        sourceTagFilter: String? = null,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Flow<PagedSlice<SpaceArtifact>> = flow {
        val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val path = "users/$userId/artifacts"
        emitAll(
            buildArtifactsQuery(userId, kindFilter, sourceTagFilter)
                .limit(safeLimit.toLong())
                .snapshots()
                .map { snap ->
                    PagedSlice(
                        items = snap.toObjects(SpaceArtifact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        lastSnapshot = snap.documents.lastOrNull(),
                        hasMore = snap.size() >= safeLimit,
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun loadMoreArtifacts(
        userId: String,
        kindFilter: String?,
        sourceTagFilter: String?,
        afterSnapshot: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Result<PagedSlice<SpaceArtifact>> {
        val path = "users/$userId/artifacts"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val snap = buildArtifactsQuery(userId, kindFilter, sourceTagFilter)
                .startAfter(afterSnapshot)
                .limit(safeLimit.toLong())
                .get()
                .await()
            Result.success(
                PagedSlice(
                    items = snap.toObjects(SpaceArtifact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.size() >= safeLimit,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeMemoriesByHub(
        userId: String,
        hub: String,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Flow<PagedSlice<MemoryItem>> = flow {
        val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val path = "users/$userId/memories"
        emitAll(
            userDoc(userId).collection("memories")
                .whereEqualTo("hub", hub)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(safeLimit.toLong())
                .snapshots()
                .map { snap ->
                    PagedSlice(
                        items = snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        lastSnapshot = snap.documents.lastOrNull(),
                        hasMore = snap.size() >= safeLimit,
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun loadMoreMemoriesByHub(
        userId: String,
        hub: String,
        afterSnapshot: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Result<PagedSlice<MemoryItem>> {
        val path = "users/$userId/memories"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val snap = userDoc(userId).collection("memories")
                .whereEqualTo("hub", hub)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .startAfter(afterSnapshot)
                .limit(safeLimit.toLong())
                .get()
                .await()
            Result.success(
                PagedSlice(
                    items = snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.size() >= safeLimit,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeAllMemories(
        userId: String,
        pageSize: Int = ALL_MEMORIES_PAGE_SIZE,
    ): Flow<PagedSlice<MemoryItem>> = flow {
        val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val path = "users/$userId/memories"
        emitAll(
            userDoc(userId).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(safeLimit.toLong())
                .snapshots()
                .map { snap ->
                    PagedSlice(
                        items = snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        lastSnapshot = snap.documents.lastOrNull(),
                        hasMore = snap.size() >= safeLimit,
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun loadMoreAllMemories(
        userId: String,
        afterSnapshot: DocumentSnapshot,
        pageSize: Int = ALL_MEMORIES_PAGE_SIZE,
    ): Result<PagedSlice<MemoryItem>> {
        val path = "users/$userId/memories"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val snap = userDoc(userId).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .startAfter(afterSnapshot)
                .limit(safeLimit.toLong())
                .get()
                .await()
            Result.success(
                PagedSlice(
                    items = snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.size() >= safeLimit,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun getPinnedContextMemories(userId: String, limit: Int = 20): List<MemoryItem> {
        val path = "users/$userId/memories"
        return try {
            val snap = userDoc(userId).collection("memories")
                .whereEqualTo("pinnedContext", true)
                .limit(limit.coerceIn(1, MAX_RULE_QUERY_LIMIT).toLong())
                .get()
                .await()
            snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun getGroundingMemories(userId: String, limit: Int = 80): List<MemoryItem> {
        val path = "users/$userId/memories"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLimit = limit.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val pinnedSnap = userDoc(userId).collection("memories")
                .whereEqualTo("pinnedContext", true)
                .limit(30L)
                .get()
                .await()
            val recentSnap = userDoc(userId).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(safeLimit.toLong())
                .get()
                .await()
            val pinned = pinnedSnap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            val recent = recentSnap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            (pinned + recent).distinctBy { it.id }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun getRecentTopicsPreview(userId: String, limit: Int = 10): List<String> {
        val path = "users/$userId/memories"
        return try {
            val snap = userDoc(userId).collection("memories")
                .whereEqualTo("hub", "topic")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(limit.coerceIn(1, MAX_RULE_QUERY_LIMIT).toLong())
                .get()
                .await()
            snap.documents.mapNotNull { it.getString("title") }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    private fun buildAutomationsQuery(
        userId: String,
        category: String,
        onlyEnabled: Boolean,
    ): Query {
        var q = userDoc(userId).collection("automations")
            .whereEqualTo("category", category)
        if (onlyEnabled) {
            q = q.whereEqualTo("enabled", true)
        }
        return q.orderBy("createdAt", Query.Direction.DESCENDING)
    }

    fun observeAutomations(
        userId: String,
        category: String,
        onlyEnabled: Boolean = false,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Flow<PagedSlice<AutomationRule>> = flow {
        val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val path = "users/$userId/automations"
        emitAll(
            buildAutomationsQuery(userId, category, onlyEnabled)
                .limit(safeLimit.toLong())
                .snapshots()
                .map { snap ->
                    PagedSlice(
                        items = snap.toObjects(AutomationRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        lastSnapshot = snap.documents.lastOrNull(),
                        hasMore = snap.size() >= safeLimit,
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun loadMoreAutomations(
        userId: String,
        category: String,
        onlyEnabled: Boolean,
        afterSnapshot: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Result<PagedSlice<AutomationRule>> {
        val path = "users/$userId/automations"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val snap = buildAutomationsQuery(userId, category, onlyEnabled)
                .startAfter(afterSnapshot)
                .limit(safeLimit.toLong())
                .get()
                .await()
            Result.success(
                PagedSlice(
                    items = snap.toObjects(AutomationRule::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.size() >= safeLimit,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeAgents(
        userId: String,
        teamAgent: Boolean,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Flow<PagedSlice<CustomAgent>> = flow {
        val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val path = "users/$userId/agents"
        emitAll(
            userDoc(userId).collection("agents")
                .whereEqualTo("teamAgent", teamAgent)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(safeLimit.toLong())
                .snapshots()
                .map { snap ->
                    PagedSlice(
                        items = snap.toObjects(CustomAgent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        lastSnapshot = snap.documents.lastOrNull(),
                        hasMore = snap.size() >= safeLimit,
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun loadMoreAgents(
        userId: String,
        teamAgent: Boolean,
        afterSnapshot: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Result<PagedSlice<CustomAgent>> {
        val path = "users/$userId/agents"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val snap = userDoc(userId).collection("agents")
                .whereEqualTo("teamAgent", teamAgent)
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .startAfter(afterSnapshot)
                .limit(safeLimit.toLong())
                .get()
                .await()
            Result.success(
                PagedSlice(
                    items = snap.toObjects(CustomAgent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.size() >= safeLimit,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    suspend fun findAgentByName(userId: String, agentName: String): CustomAgent? {
        if (agentName.isBlank()) return null
        val path = "users/$userId/agents"
        return try {
            val snap = userDoc(userId).collection("agents")
                .whereEqualTo("name", agentName)
                .limit(1)
                .get()
                .await()
            snap.documents.firstOrNull()
                ?.toObject(CustomAgent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            null
        }
    }

    private fun buildEmbeddingsQuery(
        userId: String,
        statusFilter: String?,
    ): Query {
        var q: Query = userDoc(userId).collection("embeddings")
        if (!statusFilter.isNullOrBlank() && statusFilter != "All") {
            q = q.whereEqualTo("status", statusFilter)
        }
        return q.orderBy("updatedAt", Query.Direction.DESCENDING)
    }

    fun observeEmbeddings(
        userId: String,
        statusFilter: String? = null,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Flow<PagedSlice<DocumentEmbedding>> = flow {
        val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val path = "users/$userId/embeddings"
        emitAll(
            buildEmbeddingsQuery(userId, statusFilter)
                .limit(safeLimit.toLong())
                .snapshots()
                .map { snap ->
                    PagedSlice(
                        items = snap.toObjects(DocumentEmbedding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                        lastSnapshot = snap.documents.lastOrNull(),
                        hasMore = snap.size() >= safeLimit,
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun getGraphEmbeddingsForGrounding(userId: String, limit: Int = 40): List<DocumentEmbedding> {
        val path = "users/$userId/embeddings"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLimit = limit.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val snap = userDoc(userId).collection("embeddings")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(safeLimit.toLong())
                .get()
                .await()
            snap.toObjects(DocumentEmbedding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            emptyList()
        }
    }

    suspend fun loadMoreEmbeddings(
        userId: String,
        statusFilter: String?,
        afterSnapshot: DocumentSnapshot,
        pageSize: Int = DEFAULT_PAGE_SIZE,
    ): Result<PagedSlice<DocumentEmbedding>> {
        val path = "users/$userId/embeddings"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
            val snap = buildEmbeddingsQuery(userId, statusFilter)
                .startAfter(afterSnapshot)
                .limit(safeLimit.toLong())
                .get()
                .await()
            Result.success(
                PagedSlice(
                    items = snap.toObjects(DocumentEmbedding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
                    lastSnapshot = snap.documents.lastOrNull(),
                    hasMore = snap.size() >= safeLimit,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }

    fun observeAgentMetrics(
        userId: String,
        limit: Int = METRICS_PAGE_SIZE,
    ): Flow<List<AgentExecutionMetric>> = flow {
        val safeLimit = limit.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val path = "users/$userId/agentMetrics"
        emitAll(
            userDoc(userId).collection("agentMetrics")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(safeLimit.toLong())
                .snapshots()
                .map { snap ->
                    snap.toObjects(AgentExecutionMetric::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeTasks(
        userId: String,
        limit: Int = METRICS_PAGE_SIZE,
    ): Flow<List<WorkspaceTask>> = flow {
        val safeLimit = limit.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val path = "users/$userId/tasks"
        emitAll(
            userDoc(userId).collection("tasks")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .limit(safeLimit.toLong())
                .snapshots()
                .map { snap ->
                    snap.toObjects(WorkspaceTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun handleFlowError(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    suspend fun ensureSeededWorkspace(userId: String): Result<Unit> {
        val userRef = userDoc(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val userSnap = userRef.get().await()
            val channelsCol = userRef.collection("channels")
            val artifactsCol = userRef.collection("artifacts")
            val memoriesCol = userRef.collection("memories")
            val automationsCol = userRef.collection("automations")
            val agentsCol = userRef.collection("agents")
            val embeddingsCol = userRef.collection("embeddings")
            val agentMetricsCol = userRef.collection("agentMetrics")
            val tasksCol = userRef.collection("tasks")

            val needChannels = channelsCol.limit(1).get().await().isEmpty
            val needArtifacts = artifactsCol.limit(1).get().await().isEmpty
            val needMemories = memoriesCol.limit(1).get().await().isEmpty
            val needAutomations = automationsCol.limit(1).get().await().isEmpty
            val needAgents = agentsCol.limit(1).get().await().isEmpty
            val needEmbeddings = embeddingsCol.limit(1).get().await().isEmpty
            val needMetrics = agentMetricsCol.limit(1).get().await().isEmpty
            val needTasks = tasksCol.limit(1).get().await().isEmpty

            if (userSnap.exists() && !needChannels && !needArtifacts && !needMemories && !needAutomations && !needAgents && !needEmbeddings && !needMetrics && !needTasks) {
                return Result.success(Unit)
            }

            val batch = db.batch()
            val firebaseUser = auth.currentUser
            if (!userSnap.exists()) {
                val rawName = firebaseUser?.displayName?.takeIf { it.isNotBlank() } ?: "Fareed Ahmad"
                val safeEmail = firebaseUser?.email.orEmpty().take(120)
                val handle = rawName.lowercase().replace(Regex("[^a-z0-9]"), "").take(20).ifBlank { "duauser" }
                batch.set(
                    userRef,
                    mapOf(
                        "displayName" to rawName.take(80),
                        "about" to "Owner/developer of Dua Gen AI workspace.",
                        "username" to "@$handle",
                        "email" to safeEmail,
                        "taskAlertsEnabled" to true,
                        "appearance" to "system",
                        "accentColor" to "clay",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            if (needChannels) {
                val starterChannels = listOf(
                    "everything" to mapOf(
                        "name" to "Everything",
                        "subtitle" to "Your main channel",
                        "rootChannel" to true,
                        "badgeColor" to "brown",
                        "agentName" to "",
                    ),
                    "dua_langgraph" to mapOf(
                        "name" to "dua-langgraph",
                        "subtitle" to "Multi super power",
                        "rootChannel" to false,
                        "badgeColor" to "yellow",
                        "agentName" to "",
                    ),
                    "dua_adk" to mapOf(
                        "name" to "dua-adk",
                        "subtitle" to "Agent toolkit & workflows",
                        "rootChannel" to false,
                        "badgeColor" to "pink",
                        "agentName" to "",
                    ),
                    "dua_gen_ai" to mapOf(
                        "name" to "dua-gen-ai",
                        "subtitle" to "Dua Warm Android tokens",
                        "rootChannel" to false,
                        "badgeColor" to "clay",
                        "agentName" to "",
                    ),
                    "duet" to mapOf(
                        "name" to "duet",
                        "subtitle" to "Design Dua Warm",
                        "rootChannel" to false,
                        "badgeColor" to "mint",
                        "agentName" to "",
                    ),
                )
                starterChannels.forEach { (id, fields) ->
                    batch.set(
                        channelsCol.document(id),
                        fields + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
                val genAiMsgs = channelsCol.document("dua_gen_ai").collection("messages")
                batch.set(
                    genAiMsgs.document("msg_welcome_1"),
                    mapOf(
                        "role" to "assistant",
                        "content" to "Dua Gen AI canvas has an open question: two screens diverged from the approved design — should we keep or refine them?",
                        "thoughtSummary" to "Context check across #dua-gen-ai workspace notes",
                        "channelTag" to "dua-gen-ai",
                        "attachmentLabel" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
                batch.set(
                    genAiMsgs.document("msg_welcome_2"),
                    mapOf(
                        "role" to "assistant",
                        "content" to "Next step: route multi-agent handoff behind DUA_TEAM_RUN while preserving the single-agent stream fallback.",
                        "thoughtSummary" to "gemini-4-carbon · Thinking High",
                        "channelTag" to "dua-gen-ai",
                        "attachmentLabel" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            if (needArtifacts) {
                listOf(
                    "art_design_system" to mapOf(
                        "title" to "Design System Creation",
                        "kind" to "Agent",
                        "sourceTag" to "My chats",
                        "summary" to "Dua Warm tokens, frosted capsule chrome, Anthropic Serif + Anthropic Sans hierarchy, and AA contrast roles.",
                        "bookmarked" to true,
                    ),
                    "art_duet_whiteboard" to mapOf(
                        "title" to "Claude Duet Chat Screen - Whiteboard",
                        "kind" to "Whiteboard",
                        "sourceTag" to "My chats",
                        "summary" to "Spatial flow for the 1+1 chat dock, Thinking Mode indicator, and #dua-gen-ai reference chips.",
                        "bookmarked" to false,
                    ),
                    "art_space_guideline" to mapOf(
                        "title" to "space-design-guideline_v13",
                        "kind" to "Web Page",
                        "sourceTag" to "My chats",
                        "summary" to "Artifact and Memory tabs, list, grid, and graph views with verified Dua Warm surfaces.",
                        "bookmarked" to false,
                    ),
                    "art_phase8_pg" to mapOf(
                        "title" to "space-guideline-phase8-pg-verify",
                        "kind" to "Document",
                        "sourceTag" to "Groups",
                        "summary" to "Cursor pagination migration and schema verification notes — 12/12 checks PASS.",
                        "bookmarked" to false,
                    ),
                ).forEach { (id, fields) ->
                    batch.set(
                        artifactsCol.document(id),
                        fields + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }

            if (needMemories) {
                listOf(
                    "mem_profile_1" to mapOf(
                        "title" to "Life & personality",
                        "hub" to "profile",
                        "kind" to "context",
                        "category" to "LIFE & PERSONALITY",
                        "body" to "Synthesized across 1-on-1 assistant conversations: prefers calm warm-paper interfaces, frosted capsule chrome, and direct concise responses.",
                        "tags" to "#accessibility #dua-warm #android",
                        "pinnedContext" to true,
                        "sourceChannel" to "Everything",
                        "highlightedNew" to false,
                        "completed" to false,
                    ),
                    "mem_profile_2" to mapOf(
                        "title" to "Project — Dua Gen AI",
                        "hub" to "profile",
                        "kind" to "context",
                        "category" to "PROJECT",
                        "body" to "Owner/developer of Dua Gen AI workspace (Kotlin, Jetpack Compose, Material 3) with aligned Dua Warm theme tokens.",
                        "tags" to "#dua-gen-ai #compose #material3",
                        "pinnedContext" to true,
                        "sourceChannel" to "dua-gen-ai",
                        "highlightedNew" to false,
                        "completed" to false,
                    ),
                    "mem_context_1" to mapOf(
                        "title" to "Dua Warm Visual & Touch Contract",
                        "hub" to "topic",
                        "kind" to "context",
                        "category" to "DESIGN SYSTEM",
                        "body" to "Always follow Warm Paper (#FAF9F5) and Brand Clay (#D97757) surfaces, 22.dp rounded cards, 8.dp spacing rhythm, and 48.dp minimum interactive touch targets.",
                        "tags" to "#dua-warm #design-system #accessibility",
                        "pinnedContext" to true,
                        "sourceChannel" to "duet",
                        "highlightedNew" to true,
                        "completed" to false,
                    ),
                    "mem_snippet_1" to mapOf(
                        "title" to "Firestore Bounded Snapshot Flow",
                        "hub" to "topic",
                        "kind" to "snippet",
                        "category" to "ENGINEERING",
                        "body" to "collection(\"memories\").orderBy(\"updatedAt\", Query.Direction.DESCENDING).limit(60L).snapshots().map { snap -> snap.toObjects(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }",
                        "tags" to "#firestore #kotlin #flow",
                        "pinnedContext" to true,
                        "sourceChannel" to "dua-gen-ai",
                        "highlightedNew" to true,
                        "completed" to false,
                    ),
                    "mem_snippet_2" to mapOf(
                        "title" to "Code Review & Safety Audit Prompt",
                        "hub" to "topic",
                        "kind" to "snippet",
                        "category" to "PROMPTING",
                        "body" to "Audit this diff concisely for: 1) CancellationException & error handling, 2) Firestore rule/model parity, 3) 48.dp touch target and dark-mode contrast regressions.",
                        "tags" to "#prompt #review #checklist",
                        "pinnedContext" to false,
                        "sourceChannel" to "Everything",
                        "highlightedNew" to false,
                        "completed" to false,
                    ),
                    "mem_action_1" to mapOf(
                        "title" to "Adopt a warm-toned color palette for personal projects over the next month",
                        "hub" to "actions",
                        "kind" to "knowledge",
                        "category" to "NEXT ACTIONS",
                        "body" to "Apply Warm Paper (#FAF9F5) and Brand Clay (#D97757) consistently across primary flows.",
                        "tags" to "#design-system",
                        "pinnedContext" to false,
                        "sourceChannel" to "duet",
                        "highlightedNew" to true,
                        "completed" to false,
                    ),
                    "mem_action_2" to mapOf(
                        "title" to "Keep workspace runtime credentials and session folders synced across devices",
                        "hub" to "actions",
                        "kind" to "knowledge",
                        "category" to "NEXT ACTIONS",
                        "body" to "Verify DESKTOP-680FEAH and Dua's cloud computer session connectivity.",
                        "tags" to "#sessions #security",
                        "pinnedContext" to false,
                        "sourceChannel" to "Everything",
                        "highlightedNew" to false,
                        "completed" to false,
                    ),
                    "mem_topic_1" to mapOf(
                        "title" to "Aibo Android assets clean design evolution",
                        "hub" to "topic",
                        "kind" to "knowledge",
                        "category" to "DESIGN SYSTEM",
                        "body" to "Dua Warm v3 -> v10 evolution: frosted capsule navigation, 8dp spacing grid, and AA borders.",
                        "tags" to "#accessibility #aibo #android",
                        "pinnedContext" to false,
                        "sourceChannel" to "duet",
                        "highlightedNew" to true,
                        "completed" to false,
                    ),
                    "mem_topic_2" to mapOf(
                        "title" to "Dua Android UI — Thinking Mode",
                        "hub" to "topic",
                        "kind" to "knowledge",
                        "category" to "ENGINEERING",
                        "body" to "Gemini 4 Carbon with High reasoning budget and live streaming thought status in chat.",
                        "tags" to "#gemini #thinking",
                        "pinnedContext" to true,
                        "sourceChannel" to "dua-gen-ai",
                        "highlightedNew" to false,
                        "completed" to false,
                    ),
                ).forEach { (id, fields) ->
                    batch.set(
                        memoriesCol.document(id),
                        fields + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }

            if (needAutomations) {
                val weeklySteps = listOf(
                    WorkflowStep(
                        id = "step_1",
                        stepType = WorkflowStepType.AGENT_PROMPT.key,
                        title = "Gather latest AI & token notes",
                        agentName = "Content Creator",
                        targetChannel = "dua-gen-ai",
                        instruction = "Collect recent AI design patterns and UI notes from {{trigger.context}}.",
                    ),
                    WorkflowStep(
                        id = "step_2",
                        stepType = WorkflowStepType.ARTIFACT_CREATE.key,
                        title = "Publish weekly design brief",
                        agentName = "Visual Storyteller",
                        targetChannel = "Everything",
                        instruction = "Format {{prev.output}} into a concise weekly Space digest.",
                    ),
                )
                val prepSteps = listOf(
                    WorkflowStep(
                        id = "step_1",
                        stepType = WorkflowStepType.AGENT_PROMPT.key,
                        title = "Pull recent meeting context",
                        agentName = "Visual Storyteller",
                        targetChannel = "dua-adk",
                        instruction = "Extract agenda decisions and open blockers for {{trigger.context}}.",
                    ),
                    WorkflowStep(
                        id = "step_2",
                        stepType = WorkflowStepType.MEMORY_SAVE.key,
                        title = "Log prep Next Actions",
                        agentName = "Dua Assistant",
                        targetChannel = "Everything",
                        instruction = "Create 3 crisp meeting prep action items from {{prev.output}}.",
                    ),
                    WorkflowStep(
                        id = "step_3",
                        stepType = WorkflowStepType.CHANNEL_POST.key,
                        title = "Post prep summary to #Everything",
                        agentName = "Visual Storyteller",
                        targetChannel = "Everything",
                        instruction = "Post a 3-bullet readiness brief from {{prev.output}}.",
                    ),
                )
                val dailySteps = listOf(
                    WorkflowStep(
                        id = "step_1",
                        stepType = WorkflowStepType.TEAM_HANDOFF.key,
                        title = "Synthesize sprint progress & risks",
                        agentName = "Full-Stack Delivery Guild",
                        targetChannel = "dua-gen-ai",
                        instruction = "Summarize progress, to-dos, and blockers from {{trigger.context}}.",
                    ),
                    WorkflowStep(
                        id = "step_2",
                        stepType = WorkflowStepType.CHANNEL_POST.key,
                        title = "Deliver morning brief",
                        agentName = "Content Creator",
                        targetChannel = "Everything",
                        instruction = "Deliver morning risk & action brief from {{prev.output}}.",
                    ),
                )
                val habitSteps = listOf(
                    WorkflowStep(
                        id = "step_1",
                        stepType = WorkflowStepType.MEMORY_SAVE.key,
                        title = "Log daily wellness check-in",
                        agentName = "Short-Video Editing Coach",
                        targetChannel = "Everything",
                        instruction = "Create an encouraging 1-line focus & wellness habit nudge.",
                    ),
                )
                listOf(
                    "auto_weekly_ai" to mapOf(
                        "title" to "Weekly AI techniques brief",
                        "schedule" to WorkflowSerializer.buildScheduleSummary("schedule", "Weekly at 10:00", weeklySteps),
                        "category" to "my",
                        "agentName" to "Content Creator",
                        "enabled" to true,
                        "triggerType" to WorkflowTriggerType.SCHEDULE.key,
                        "triggerConfig" to "Weekly at 10:00",
                        "stepsJson" to WorkflowSerializer.encodeSteps(weeklySteps),
                        "stepCount" to weeklySteps.size,
                        "lastRunStatus" to "Idle",
                        "lastRunSummary" to "",
                    ),
                    "auto_work_prep" to mapOf(
                        "title" to "Meeting reminder + prep",
                        "schedule" to WorkflowSerializer.buildScheduleSummary("memory_added", "Before scheduled meetings", prepSteps),
                        "category" to "work",
                        "agentName" to "Visual Storyteller",
                        "enabled" to true,
                        "triggerType" to WorkflowTriggerType.MEMORY_ADDED.key,
                        "triggerConfig" to "Before scheduled meetings",
                        "stepsJson" to WorkflowSerializer.encodeSteps(prepSteps),
                        "stepCount" to prepSteps.size,
                        "lastRunStatus" to "Idle",
                        "lastRunSummary" to "",
                    ),
                    "auto_work_brief" to mapOf(
                        "title" to "Daily work brief",
                        "schedule" to WorkflowSerializer.buildScheduleSummary("schedule", "Weekdays at 08:30", dailySteps),
                        "category" to "work",
                        "agentName" to "Full-Stack Delivery Guild",
                        "enabled" to false,
                        "triggerType" to WorkflowTriggerType.SCHEDULE.key,
                        "triggerConfig" to "Weekdays at 08:30",
                        "stepsJson" to WorkflowSerializer.encodeSteps(dailySteps),
                        "stepCount" to dailySteps.size,
                        "lastRunStatus" to "Idle",
                        "lastRunSummary" to "",
                    ),
                    "auto_life_habit" to mapOf(
                        "title" to "Health / habit reminder",
                        "schedule" to WorkflowSerializer.buildScheduleSummary("schedule", "Daily at 19:30", habitSteps),
                        "category" to "life",
                        "agentName" to "Short-Video Editing Coach",
                        "enabled" to true,
                        "triggerType" to WorkflowTriggerType.SCHEDULE.key,
                        "triggerConfig" to "Daily at 19:30",
                        "stepsJson" to WorkflowSerializer.encodeSteps(habitSteps),
                        "stepCount" to habitSteps.size,
                        "lastRunStatus" to "Idle",
                        "lastRunSummary" to "",
                    ),
                ).forEach { (id, fields) ->
                    batch.set(
                        automationsCol.document(id),
                        fields + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }

            if (needAgents) {
                listOf(
                    "agent_content_creator" to mapOf(
                        "name" to "Content Creator",
                        "description" to "Expert content strategist and creator for multi-platform campaigns and product narratives.",
                        "systemPrompt" to "You are Content Creator, an expert multi-platform strategist. Craft clear, engaging, audience-aware copy.",
                        "teamAgent" to false,
                        "department" to "CREATIVE",
                        "tags" to "copy,strategy,campaigns",
                        "memberCount" to 1,
                    ),
                    "agent_image_prompt" to mapOf(
                        "name" to "Image Prompt Engineer",
                        "description" to "Expert photography prompt engineer specializing in lighting, composition, and warm editorial direction.",
                        "systemPrompt" to "You are Image Prompt Engineer. Produce vivid, technically precise photography and visual prompts.",
                        "teamAgent" to false,
                        "department" to "DESIGN",
                        "tags" to "prompts,photography,art",
                        "memberCount" to 1,
                    ),
                    "agent_visual_storyteller" to mapOf(
                        "name" to "Visual Storyteller",
                        "description" to "Expert visual communication specialist turning complex specs into narrative storyboards.",
                        "systemPrompt" to "You are Visual Storyteller. Translate ideas into structured visual beats and clear UX stories.",
                        "teamAgent" to false,
                        "department" to "DESIGN",
                        "tags" to "storyboards,ux,visual",
                        "memberCount" to 1,
                    ),
                    "agent_video_coach" to mapOf(
                        "name" to "Short-Video Editing Coach",
                        "description" to "Hands-on short-video editing coach covering pacing, hooks, captions, and sound rhythm.",
                        "systemPrompt" to "You are Short-Video Editing Coach. Give actionable cut-by-cut pacing and hook improvements.",
                        "teamAgent" to false,
                        "department" to "MEDIA",
                        "tags" to "video,pacing,hooks",
                        "memberCount" to 1,
                    ),
                    "team_fullstack_guild" to mapOf(
                        "name" to "Full-Stack Delivery Guild",
                        "description" to "A recurring Engineering & AI Delivery workflow — the collaboration room behind Full-Stack Delivery.",
                        "systemPrompt" to "Coordinate as Full-Stack Delivery Guild across architecture, Kotlin UI, API contracts, and QA verification.",
                        "teamAgent" to true,
                        "department" to "ENGINEERING",
                        "tags" to "engineering-ai,full,stack,delivery",
                        "memberCount" to 5,
                    ),
                    "team_launch_warroom" to mapOf(
                        "name" to "Product Launch War Room",
                        "description" to "A recurring Product & Launch workflow — the collaboration room behind Product Launch readiness.",
                        "systemPrompt" to "Coordinate as Product Launch War Room covering positioning, release notes, launch checklist, and risk mitigation.",
                        "teamAgent" to true,
                        "department" to "PRODUCT",
                        "tags" to "product-launch,product,launch,war",
                        "memberCount" to 5,
                    ),
                ).forEach { (id, fields) ->
                    batch.set(
                        agentsCol.document(id),
                        fields + mapOf("createdAt" to FieldValue.serverTimestamp())
                    )
                }
            }

            if (needEmbeddings) {
                listOf(
                    "emb_design_system" to mapOf(
                        "title" to "Dua Warm Tokens & Typography Spec",
                        "sourceType" to "Artifact",
                        "sourceRefId" to "art_design_system",
                        "contentPreview" to "Anthropic Serif display titles paired with Anthropic Sans body scales, JetBrains Mono code blocks, 8dp spacing grid, and AA contrast roles across light & dark surfaces.",
                        "embeddingModel" to "gemini-embedding-001",
                        "vectorDimensions" to 768,
                        "chunkCount" to 4,
                        "tokenCount" to 640,
                        "status" to "Indexed",
                        "includedInGraph" to true,
                        "semanticTags" to "#dua-warm #accessibility #aibo #android",
                        "linkedHub" to "topic",
                        "clusterCategory" to "DESIGN SYSTEM",
                        "chunkSummaries" to "Color system: Warm Paper #FAF9F5, Brand Clay #D97757, AA surface ink contrast\nTypography scale: Anthropic Serif display headlines & Anthropic Sans UI labels\nSpacing & chrome: Frosted capsule navigation bars and 22dp organic card radii\nComponent tokens: Badge tone mapping, semantic skeleton shimmer, and touch target rules",
                    ),
                    "emb_thinking_mode" to mapOf(
                        "title" to "Thinking Mode & Gemini 4 Architecture",
                        "sourceType" to "Document",
                        "sourceRefId" to "",
                        "contentPreview" to "Streaming Firebase AI Logic inference with ThinkingLevel.HIGH for deep reasoning, split-timeout failover to gemini-3.5-flash-lite, and App Check token binding.",
                        "embeddingModel" to "gemini-embedding-001",
                        "vectorDimensions" to 768,
                        "chunkCount" to 3,
                        "tokenCount" to 490,
                        "status" to "Indexed",
                        "includedInGraph" to true,
                        "semanticTags" to "#gemini #thinking #dua-gen-ai #compose",
                        "linkedHub" to "profile",
                        "clusterCategory" to "ENGINEERING",
                        "chunkSummaries" to "Model selection: Primary reasoning stream with transient 429/503/timeout failover\nApp Check lifecycle: Synchronous token registration in MainActivity.onCreate()\nUI telemetry: Live reasoning duration timer and expandable thought summary drawers",
                    ),
                    "emb_space_guideline" to mapOf(
                        "title" to "space-design-guideline_v13.md",
                        "sourceType" to "Markdown",
                        "sourceRefId" to "art_space_guideline",
                        "contentPreview" to "Unified Space specification covering Artifacts (List/Grid), Memory hubs, Knowledge Graph cluster topology, and cursor-paginated Firestore queries.",
                        "embeddingModel" to "gemini-embedding-001",
                        "vectorDimensions" to 768,
                        "chunkCount" to 5,
                        "tokenCount" to 810,
                        "status" to "Indexed",
                        "includedInGraph" to true,
                        "semanticTags" to "#design-system #dua-warm #android",
                        "linkedHub" to "artifacts",
                        "clusterCategory" to "DESIGN SYSTEM",
                        "chunkSummaries" to "Mode switcher: Segmented pill transitions across Artifacts, Memory, and Embeddings\nGraph visualization: Tag-linked semantic edges, cluster colors, and node inspector\nPagination contract: Cursor-based startAfter queries capped by security rules",
                    ),
                    "emb_multi_agent_protocol" to mapOf(
                        "title" to "Multi-Agent Handoff & Sessions Protocol",
                        "sourceType" to "Note",
                        "sourceRefId" to "",
                        "contentPreview" to "Orchestration guide for DUA_TEAM_RUN multi-agent squads, DESKTOP-680FEAH folder mounts, and recurring workspace automations.",
                        "embeddingModel" to "gemini-embedding-001",
                        "vectorDimensions" to 768,
                        "chunkCount" to 3,
                        "tokenCount" to 415,
                        "status" to "Needs Re-index",
                        "includedInGraph" to true,
                        "semanticTags" to "#sessions #security #gemini",
                        "linkedHub" to "actions",
                        "clusterCategory" to "ENGINEERING",
                        "chunkSummaries" to "Squad topology: Lead orchestrator -> Specialist -> Reviewer -> Delivery room\nDevice sync: DESKTOP-680FEAH and Cloud Session permission boundaries\nAutomation hooks: Recurring morning briefs and action synthesis",
                    ),
                ).forEach { (id, fields) ->
                    batch.set(
                        embeddingsCol.document(id),
                        fields + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }

            if (needMetrics) {
                listOf(
                    "met_seed_1" to mapOf(
                        "agentName" to "Full-Stack Delivery Guild",
                        "teamAgent" to true,
                        "sourceKind" to "workflow",
                        "channelName" to "dua-gen-ai",
                        "modelUsed" to "gemini-4-carbon",
                        "executionMs" to 2420L,
                        "promptTokens" to 640,
                        "outputTokens" to 510,
                        "totalTokens" to 1150,
                        "success" to true,
                        "errorSummary" to "",
                    ),
                    "met_seed_2" to mapOf(
                        "agentName" to "Product Launch War Room",
                        "teamAgent" to true,
                        "sourceKind" to "workflow",
                        "channelName" to "Everything",
                        "modelUsed" to "gemini-4-carbon",
                        "executionMs" to 2180L,
                        "promptTokens" to 580,
                        "outputTokens" to 460,
                        "totalTokens" to 1040,
                        "success" to true,
                        "errorSummary" to "",
                    ),
                    "met_seed_3" to mapOf(
                        "agentName" to "Content Creator",
                        "teamAgent" to false,
                        "sourceKind" to "chat",
                        "channelName" to "dua-gen-ai",
                        "modelUsed" to "gemini-4-carbon",
                        "executionMs" to 1390L,
                        "promptTokens" to 320,
                        "outputTokens" to 290,
                        "totalTokens" to 610,
                        "success" to true,
                        "errorSummary" to "",
                    ),
                    "met_seed_4" to mapOf(
                        "agentName" to "Visual Storyteller",
                        "teamAgent" to false,
                        "sourceKind" to "workflow",
                        "channelName" to "duet",
                        "modelUsed" to "gemini-4-carbon",
                        "executionMs" to 1760L,
                        "promptTokens" to 410,
                        "outputTokens" to 380,
                        "totalTokens" to 790,
                        "success" to true,
                        "errorSummary" to "",
                    ),
                    "met_seed_5" to mapOf(
                        "agentName" to "Image Prompt Engineer",
                        "teamAgent" to false,
                        "sourceKind" to "chat",
                        "channelName" to "duet",
                        "modelUsed" to "gemini-4-carbon",
                        "executionMs" to 1180L,
                        "promptTokens" to 250,
                        "outputTokens" to 215,
                        "totalTokens" to 465,
                        "success" to true,
                        "errorSummary" to "",
                    ),
                    "met_seed_6" to mapOf(
                        "agentName" to "Full-Stack Delivery Guild",
                        "teamAgent" to true,
                        "sourceKind" to "chat",
                        "channelName" to "dua-adk",
                        "modelUsed" to "gemini-4-carbon",
                        "executionMs" to 1940L,
                        "promptTokens" to 520,
                        "outputTokens" to 430,
                        "totalTokens" to 950,
                        "success" to true,
                        "errorSummary" to "",
                    ),
                    "met_seed_7" to mapOf(
                        "agentName" to "Short-Video Editing Coach",
                        "teamAgent" to false,
                        "sourceKind" to "workflow",
                        "channelName" to "Everything",
                        "modelUsed" to "gemini-3.5-flash-lite",
                        "executionMs" to 940L,
                        "promptTokens" to 190,
                        "outputTokens" to 160,
                        "totalTokens" to 350,
                        "success" to true,
                        "errorSummary" to "",
                    ),
                    "met_seed_8" to mapOf(
                        "agentName" to "Product Launch War Room",
                        "teamAgent" to true,
                        "sourceKind" to "workflow",
                        "channelName" to "dua-langgraph",
                        "modelUsed" to "gemini-4-carbon",
                        "executionMs" to 3850L,
                        "promptTokens" to 490,
                        "outputTokens" to 0,
                        "totalTokens" to 490,
                        "success" to false,
                        "errorSummary" to "Transient step timeout during multi-team handoff",
                    ),
                    "met_seed_9" to mapOf(
                        "agentName" to "Dua Memory Dreamer",
                        "teamAgent" to false,
                        "sourceKind" to "dream",
                        "channelName" to "Next Actions",
                        "modelUsed" to "gemini-4-carbon",
                        "executionMs" to 1620L,
                        "promptTokens" to 360,
                        "outputTokens" to 275,
                        "totalTokens" to 635,
                        "success" to true,
                        "errorSummary" to "",
                    ),
                    "met_seed_10" to mapOf(
                        "agentName" to "Dua Vector Indexer",
                        "teamAgent" to false,
                        "sourceKind" to "embedding",
                        "channelName" to "Space",
                        "modelUsed" to "gemini-4-hydrogen",
                        "executionMs" to 1120L,
                        "promptTokens" to 440,
                        "outputTokens" to 180,
                        "totalTokens" to 620,
                        "success" to true,
                        "errorSummary" to "",
                    ),
                ).forEach { (id, fields) ->
                    batch.set(
                        agentMetricsCol.document(id),
                        fields + mapOf("createdAt" to FieldValue.serverTimestamp())
                    )
                }
            }

            if (needTasks) {
                listOf(
                    "task_backend_safety" to mapOf(
                        "title" to "Add backend safety fixes to Dua",
                        "summary" to "The safety checks and bounded rules are passing",
                        "status" to TaskStatus.READY_FOR_REVIEW.key,
                        "priority" to TaskPriority.URGENT.key,
                        "channelId" to "dua_gen_ai",
                        "channelTag" to "dua-gen-ai",
                        "assignedAgentName" to "Full-Stack Delivery Guild",
                        "assignedTeamAgent" to true,
                        "attachmentTitle" to "",
                        "attachmentMeta" to "",
                        "attachmentBody" to "",
                        "completed" to false,
                    ),
                    "task_ui_polish" to mapOf(
                        "title" to "Polish theme & adaptive layouts in Dua",
                        "summary" to "Token verification for Warm Paper is complete",
                        "status" to TaskStatus.READY_FOR_REVIEW.key,
                        "priority" to TaskPriority.HIGH.key,
                        "channelId" to "dua_gen_ai",
                        "channelTag" to "dua-gen-ai",
                        "assignedAgentName" to "Visual Storyteller",
                        "assignedTeamAgent" to false,
                        "attachmentTitle" to "",
                        "attachmentMeta" to "",
                        "attachmentBody" to "",
                        "completed" to false,
                    ),
                    "task_agent_cleanup" to mapOf(
                        "title" to "Finalize agent room handoff & cleanup",
                        "summary" to "Agent squads isolated in dedicated channels",
                        "status" to TaskStatus.WORKING.key,
                        "priority" to TaskPriority.HIGH.key,
                        "channelId" to "dua_gen_ai",
                        "channelTag" to "dua-gen-ai",
                        "assignedAgentName" to "Product Launch War Room",
                        "assignedTeamAgent" to true,
                        "attachmentTitle" to "Dua: agent room cleanup plan",
                        "attachmentMeta" to "Dec 16, 2026",
                        "attachmentBody" to "TL;DR: Keep solo agents and team squads isolated cleanly across channels with bounded queries.",
                        "completed" to false,
                    ),
                    "task_app_audit" to mapOf(
                        "title" to "Audit the Dua app and verify deploy steps",
                        "summary" to "Rules parity & schema checks look ready",
                        "status" to TaskStatus.READY_FOR_REVIEW.key,
                        "priority" to TaskPriority.CAN_WAIT.key,
                        "channelId" to "dua_gen_ai",
                        "channelTag" to "dua-gen-ai",
                        "assignedAgentName" to "Full-Stack Delivery Guild",
                        "assignedTeamAgent" to true,
                        "attachmentTitle" to "Dua deploy steps, 15 Dec 2026",
                        "attachmentMeta" to "Dec 15, 2026",
                        "attachmentBody" to "TL;DR: Verify backend rules, Space embeddings index, and release build checks before shipping.",
                        "completed" to false,
                    ),
                    "task_workflow_inputs" to mapOf(
                        "title" to "Confirm morning automation trigger inputs",
                        "summary" to "Needs channel tag selection before scheduling",
                        "status" to TaskStatus.NEEDS_INPUT.key,
                        "priority" to TaskPriority.CAN_WAIT.key,
                        "channelId" to "dua_adk",
                        "channelTag" to "dua-adk",
                        "assignedAgentName" to "",
                        "assignedTeamAgent" to false,
                        "attachmentTitle" to "",
                        "attachmentMeta" to "",
                        "attachmentBody" to "",
                        "completed" to false,
                    ),
                ).forEach { (id, fields) ->
                    batch.set(
                        tasksCol.document(id),
                        fields + mapOf(
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateProfile(
        userId: String,
        displayName: String,
        about: String,
        username: String,
        taskAlertsEnabled: Boolean,
        appearance: String,
        accentColor: String? = null,
    ): Result<Unit> {
        val docRef = userDoc(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = displayName.trim().take(80)
            require(safeName.isNotEmpty()) { "Display name must not be empty." }
            val safeAppearance = if (appearance in listOf("light", "dark", "system")) appearance else "system"
            val payload = mutableMapOf<String, Any>(
                "displayName" to safeName,
                "about" to about.trim().take(300),
                "username" to username.trim().take(50),
                "taskAlertsEnabled" to taskAlertsEnabled,
                "appearance" to safeAppearance,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (accentColor != null) {
                payload["accentColor"] = accentColor.lowercase().takeIf { it in ALLOWED_ACCENT_COLORS } ?: "clay"
            }
            docRef.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAccentColor(
        userId: String,
        accentColor: String,
    ): Result<Unit> {
        val docRef = userDoc(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeAccent = accentColor.lowercase().takeIf { it in ALLOWED_ACCENT_COLORS } ?: "clay"
            docRef.update(
                mapOf(
                    "accentColor" to safeAccent,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createChannel(
        userId: String,
        name: String,
        subtitle: String,
        badgeColor: String = "blush",
        agentName: String = "",
        iconKey: String = "check",
    ): Result<String> {
        val colRef = userDoc(userId).collection("channels")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = name.trim().take(60)
            require(safeName.isNotEmpty()) { "Channel name must not be empty." }
            val safeBadge = badgeColor.trim().take(30).takeIf { it in ALLOWED_BADGE_COLORS } ?: "blush"
            val safeIcon = iconKey.trim().lowercase().take(32).ifBlank { "check" }
            val docRef = colRef.document()
            docRef.set(
                mapOf(
                    "name" to safeName,
                    "subtitle" to subtitle.trim().take(120),
                    "rootChannel" to false,
                    "badgeColor" to safeBadge,
                    "agentName" to agentName.trim().take(60),
                    "iconKey" to safeIcon,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateChannel(
        userId: String,
        channelId: String,
        name: String,
        subtitle: String,
        badgeColor: String,
        iconKey: String,
        agentName: String = "",
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("channels").document(channelId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = name.trim().take(60)
            require(safeName.isNotEmpty()) { "Channel name must not be empty." }
            val safeBadge = badgeColor.trim().take(30).takeIf { it in ALLOWED_BADGE_COLORS } ?: "blush"
            val safeIcon = iconKey.trim().lowercase().take(32)
            docRef.update(
                mapOf(
                    "name" to safeName,
                    "subtitle" to subtitle.trim().take(120),
                    "badgeColor" to safeBadge,
                    "iconKey" to safeIcon,
                    "agentName" to agentName.trim().take(60),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteChannel(
        userId: String,
        channelId: String,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("channels").document(channelId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createAgentChannelWithGreeting(
        userId: String,
        agent: CustomAgent,
    ): Result<String> {
        val channelsCol = userDoc(userId).collection("channels")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = agent.name.trim().take(60)
            require(safeName.isNotEmpty()) { "Agent name must not be empty." }
            val channelRef = channelsCol.document()
            val msgRef = channelRef.collection("messages").document()
            val safeBadge = if (agent.teamAgent) "violet" else "yellow"
            val subtitle = if (agent.teamAgent) {
                "${agent.department} team".trim().take(120)
            } else {
                "Agent channel"
            }

            val batch = db.batch()
            batch.set(
                channelRef,
                mapOf(
                    "name" to safeName,
                    "subtitle" to subtitle,
                    "rootChannel" to false,
                    "badgeColor" to safeBadge,
                    "agentName" to safeName,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.set(
                msgRef,
                mapOf(
                    "role" to "assistant",
                    "content" to "Ready in $safeName. ${agent.description} What would you like to work on?".trim().take(20000),
                    "thoughtSummary" to "Initialized $safeName workspace context".take(10000),
                    "channelTag" to safeName,
                    "attachmentLabel" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(channelRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, channelsCol.path)
            Result.failure(e)
        }
    }

    suspend fun addMessage(
        userId: String,
        channelId: String,
        role: String,
        content: String,
        thoughtSummary: String = "",
        channelTag: String = "",
        attachmentLabel: String = "",
    ): Result<String> {
        val channelRef = userDoc(userId).collection("channels").document(channelId)
        val colRef = channelRef.collection("messages")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeRole = if (role == "assistant") "assistant" else "user"
            val safeContent = content.trim().take(20000)
            require(safeContent.isNotEmpty()) { "Message content must not be empty." }
            val docRef = colRef.document()

            val batch = db.batch()
            batch.set(
                docRef,
                mapOf(
                    "role" to safeRole,
                    "content" to safeContent,
                    "thoughtSummary" to thoughtSummary.trim().take(10000),
                    "channelTag" to channelTag.trim().take(60),
                    "attachmentLabel" to attachmentLabel.trim().take(120),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                channelRef,
                mapOf("updatedAt" to FieldValue.serverTimestamp())
            )
            batch.commit().await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(
        userId: String,
        channelId: String,
        messageId: String,
    ): Result<Unit> {
        val docRef = userDoc(userId)
            .collection("channels")
            .document(channelId)
            .collection("messages")
            .document(messageId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(channelId.isNotBlank() && messageId.isNotBlank())
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createArtifact(
        userId: String,
        title: String,
        kind: String,
        sourceTag: String = "My chats",
        summary: String = "",
    ): Result<String> {
        val colRef = userDoc(userId).collection("artifacts")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Artifact title must not be empty." }
            val allowedKinds = setOf("Agent", "Whiteboard", "Web Page", "Document", "Upload")
            val safeKind = if (kind in allowedKinds) kind else "Document"
            val docRef = colRef.document()
            docRef.set(
                mapOf(
                    "title" to safeTitle,
                    "kind" to safeKind,
                    "sourceTag" to sourceTag.trim().take(60),
                    "summary" to summary.trim().take(2000),
                    "bookmarked" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleArtifactBookmark(userId: String, artifact: SpaceArtifact): Result<Unit> {
        val docRef = userDoc(userId).collection("artifacts").document(artifact.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(artifact.id.isNotBlank())
            docRef.update(
                mapOf(
                    "bookmarked" to !artifact.bookmarked,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createMemory(
        userId: String,
        title: String,
        hub: String,
        category: String,
        body: String,
        tags: String = "",
        highlightedNew: Boolean = true,
        kind: String = MemoryKind.KNOWLEDGE.key,
        pinnedContext: Boolean = false,
        sourceChannel: String = "",
    ): Result<String> {
        val colRef = userDoc(userId).collection("memories")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Memory title must not be empty." }
            val safeHub = if (hub in ALLOWED_HUBS) hub else "topic"
            val normalizedKind = kind.trim().lowercase()
            val safeKind = if (normalizedKind in ALLOWED_MEMORY_KINDS) normalizedKind else MemoryKind.KNOWLEDGE.key
            val docRef = colRef.document()
            docRef.set(
                mapOf(
                    "title" to safeTitle,
                    "hub" to safeHub,
                    "kind" to safeKind,
                    "category" to category.trim().take(60),
                    "body" to body.trim().take(10000),
                    "tags" to tags.trim().take(200),
                    "pinnedContext" to pinnedContext,
                    "sourceChannel" to sourceChannel.trim().take(80),
                    "highlightedNew" to highlightedNew,
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        userId: String,
        memory: MemoryItem,
        title: String = memory.title,
        hub: String = memory.hub,
        kind: String = memory.kind,
        category: String = memory.category,
        body: String = memory.body,
        tags: String = memory.tags,
        pinnedContext: Boolean = memory.pinnedContext,
        sourceChannel: String = memory.sourceChannel,
        highlightedNew: Boolean = false,
        completed: Boolean = memory.completed,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("memories").document(memory.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(memory.id.isNotBlank())
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Memory title must not be empty." }
            val safeHub = if (hub in ALLOWED_HUBS) hub else memory.hub.takeIf { it in ALLOWED_HUBS } ?: "topic"
            val normalizedKind = kind.trim().lowercase()
            val safeKind = if (normalizedKind in ALLOWED_MEMORY_KINDS) normalizedKind else MemoryKind.fromKey(memory.kind).key
            docRef.update(
                mapOf(
                    "title" to safeTitle,
                    "hub" to safeHub,
                    "kind" to safeKind,
                    "category" to category.trim().take(60),
                    "body" to body.trim().take(10000),
                    "tags" to tags.trim().take(200),
                    "pinnedContext" to pinnedContext,
                    "sourceChannel" to sourceChannel.trim().take(80),
                    "highlightedNew" to highlightedNew,
                    "completed" to completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryPinnedContext(userId: String, memory: MemoryItem): Result<Unit> {
        val docRef = userDoc(userId).collection("memories").document(memory.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(memory.id.isNotBlank())
            docRef.update(
                mapOf(
                    "pinnedContext" to !memory.pinnedContext,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteMemory(userId: String, memoryId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("memories").document(memoryId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(memoryId.isNotBlank())
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleMemoryCompleted(userId: String, memory: MemoryItem): Result<Unit> {
        val docRef = userDoc(userId).collection("memories").document(memory.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(memory.id.isNotBlank())
            docRef.update(
                mapOf(
                    "completed" to !memory.completed,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createAutomation(
        userId: String,
        title: String,
        schedule: String,
        category: String,
        agentName: String,
        enabled: Boolean = true,
        triggerType: String = WorkflowTriggerType.SCHEDULE.key,
        triggerConfig: String = "",
        steps: List<WorkflowStep> = emptyList(),
    ): Result<String> {
        val colRef = userDoc(userId).collection("automations")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Automation title must not be empty." }
            val safeCategory = if (category in setOf("my", "work", "life")) category else "my"
            val safeTriggerType = if (triggerType in WorkflowTriggerType.allowedKeys) {
                triggerType
            } else {
                WorkflowTriggerType.SCHEDULE.key
            }
            val effectiveSteps = steps.ifEmpty {
                listOf(
                    WorkflowStep(
                        id = "step_1",
                        stepType = WorkflowStepType.AGENT_PROMPT.key,
                        title = safeTitle.take(90),
                        agentName = agentName.ifBlank { "Dua Assistant" }.take(60),
                        targetChannel = "Everything",
                        instruction = schedule.ifBlank { "Execute scheduled agent task." }.take(800),
                    )
                )
            }.take(10)
            val safeTriggerConfig = triggerConfig.ifBlank { schedule }.trim().take(200)
            val safeSchedule = schedule.trim().ifBlank {
                WorkflowSerializer.buildScheduleSummary(safeTriggerType, safeTriggerConfig, effectiveSteps)
            }.take(120)
            val leadAgent = effectiveSteps.firstOrNull()?.agentName?.ifBlank { agentName } ?: agentName
            val docRef = colRef.document()
            docRef.set(
                mapOf(
                    "title" to safeTitle,
                    "schedule" to safeSchedule,
                    "category" to safeCategory,
                    "agentName" to leadAgent.trim().take(60),
                    "enabled" to enabled,
                    "triggerType" to safeTriggerType,
                    "triggerConfig" to safeTriggerConfig,
                    "stepsJson" to WorkflowSerializer.encodeSteps(effectiveSteps),
                    "stepCount" to effectiveSteps.size.coerceIn(1, 10),
                    "lastRunStatus" to "Idle",
                    "lastRunSummary" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleAutomationEnabled(userId: String, rule: AutomationRule): Result<Unit> {
        val docRef = userDoc(userId).collection("automations").document(rule.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(rule.id.isNotBlank())
            docRef.update(
                mapOf(
                    "enabled" to !rule.enabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAutomation(
        userId: String,
        rule: AutomationRule,
        title: String,
        schedule: String,
        category: String,
        agentName: String,
        enabled: Boolean = rule.enabled,
        triggerType: String = rule.triggerType,
        triggerConfig: String = rule.triggerConfig,
        steps: List<WorkflowStep>? = null,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("automations").document(rule.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(rule.id.isNotBlank())
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Automation title must not be empty." }
            val safeCategory = if (category in setOf("my", "work", "life")) category else rule.category
            val safeTriggerType = if (triggerType in WorkflowTriggerType.allowedKeys) {
                triggerType
            } else {
                WorkflowTriggerType.SCHEDULE.key
            }
            val effectiveSteps = (steps ?: WorkflowSerializer.decodeSteps(rule)).ifEmpty {
                listOf(
                    WorkflowStep(
                        id = "step_1",
                        stepType = WorkflowStepType.AGENT_PROMPT.key,
                        title = safeTitle.take(90),
                        agentName = agentName.ifBlank { "Dua Assistant" }.take(60),
                        targetChannel = "Everything",
                        instruction = schedule.ifBlank { "Execute scheduled agent task." }.take(800),
                    )
                )
            }.take(10)
            val safeTriggerConfig = triggerConfig.ifBlank { schedule }.trim().take(200)
            val safeSchedule = schedule.trim().ifBlank {
                WorkflowSerializer.buildScheduleSummary(safeTriggerType, safeTriggerConfig, effectiveSteps)
            }.take(120)
            val leadAgent = effectiveSteps.firstOrNull()?.agentName?.ifBlank { agentName } ?: agentName
            docRef.update(
                mapOf(
                    "title" to safeTitle,
                    "schedule" to safeSchedule,
                    "category" to safeCategory,
                    "agentName" to leadAgent.trim().take(60),
                    "enabled" to enabled,
                    "triggerType" to safeTriggerType,
                    "triggerConfig" to safeTriggerConfig,
                    "stepsJson" to WorkflowSerializer.encodeSteps(effectiveSteps),
                    "stepCount" to effectiveSteps.size.coerceIn(1, 10),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAutomationRunResult(
        userId: String,
        automationId: String,
        status: String,
        summary: String,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("automations").document(automationId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(automationId.isNotBlank())
            val safeStatus = if (status in setOf("Idle", "Success", "Failed")) status else "Success"
            docRef.update(
                mapOf(
                    "lastRunStatus" to safeStatus,
                    "lastRunSummary" to summary.trim().take(2000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAutomation(userId: String, automationId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("automations").document(automationId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(automationId.isNotBlank())
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createAgent(
        userId: String,
        name: String,
        description: String,
        systemPrompt: String,
        teamAgent: Boolean,
        department: String,
        tags: String,
        memberCount: Int,
    ): Result<String> {
        val colRef = userDoc(userId).collection("agents")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeName = name.trim().take(80)
            require(safeName.isNotEmpty()) { "Agent name must not be empty." }
            val safeCount = memberCount.coerceIn(1, 20)
            val docRef = colRef.document()
            docRef.set(
                mapOf(
                    "name" to safeName,
                    "description" to description.trim().take(400),
                    "systemPrompt" to systemPrompt.trim().take(2000),
                    "teamAgent" to teamAgent,
                    "department" to department.trim().take(40),
                    "tags" to tags.trim().take(200),
                    "memberCount" to safeCount,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateAgent(
        userId: String,
        agent: CustomAgent,
        name: String,
        description: String,
        systemPrompt: String,
        department: String,
        tags: String,
        memberCount: Int,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("agents").document(agent.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(agent.id.isNotBlank())
            val safeName = name.trim().take(80)
            require(safeName.isNotEmpty()) { "Agent name must not be empty." }
            val safeCount = memberCount.coerceIn(1, 20)
            docRef.update(
                mapOf(
                    "name" to safeName,
                    "description" to description.trim().take(400),
                    "systemPrompt" to systemPrompt.trim().take(2000),
                    "department" to department.trim().take(40),
                    "tags" to tags.trim().take(200),
                    "memberCount" to safeCount,
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAgent(userId: String, agentId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("agents").document(agentId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(agentId.isNotBlank())
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun createDocumentEmbedding(
        userId: String,
        title: String,
        sourceType: String,
        sourceRefId: String,
        contentPreview: String,
        embeddingModel: String = "gemini-embedding-001",
        vectorDimensions: Int = 768,
        chunkCount: Int,
        tokenCount: Int,
        status: String = "Indexed",
        includedInGraph: Boolean = true,
        semanticTags: String,
        linkedHub: String,
        clusterCategory: String,
        chunkSummaries: String,
    ): Result<String> {
        val colRef = userDoc(userId).collection("embeddings")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Document title must not be empty." }
            val safeSourceType = if (sourceType in ALLOWED_EMBEDDING_SOURCES) sourceType else "Document"
            val safeStatus = if (status in ALLOWED_EMBEDDING_STATUSES) status else "Indexed"
            val safeHub = if (linkedHub in ALLOWED_HUBS) linkedHub else "topic"
            val docRef = colRef.document()
            docRef.set(
                mapOf(
                    "title" to safeTitle,
                    "sourceType" to safeSourceType,
                    "sourceRefId" to sourceRefId.trim().take(128),
                    "contentPreview" to contentPreview.trim().take(6000),
                    "embeddingModel" to embeddingModel.trim().take(60).ifBlank { "gemini-embedding-001" },
                    "vectorDimensions" to vectorDimensions.coerceIn(64, 4096),
                    "chunkCount" to chunkCount.coerceIn(1, 500),
                    "tokenCount" to tokenCount.coerceIn(0, 1_000_000),
                    "status" to safeStatus,
                    "includedInGraph" to includedInGraph,
                    "semanticTags" to semanticTags.trim().take(300),
                    "linkedHub" to safeHub,
                    "clusterCategory" to clusterCategory.trim().take(60).ifBlank { "WORKSPACE" },
                    "chunkSummaries" to chunkSummaries.trim().take(4000),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateDocumentEmbedding(
        userId: String,
        embedding: DocumentEmbedding,
        title: String = embedding.title,
        contentPreview: String = embedding.contentPreview,
        chunkCount: Int = embedding.chunkCount,
        tokenCount: Int = embedding.tokenCount,
        status: String = embedding.status,
        includedInGraph: Boolean = embedding.includedInGraph,
        semanticTags: String = embedding.semanticTags,
        linkedHub: String = embedding.linkedHub,
        clusterCategory: String = embedding.clusterCategory,
        chunkSummaries: String = embedding.chunkSummaries,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("embeddings").document(embedding.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(embedding.id.isNotBlank())
            val safeTitle = title.trim().take(120)
            require(safeTitle.isNotEmpty()) { "Document title must not be empty." }
            val safeStatus = if (status in ALLOWED_EMBEDDING_STATUSES) status else embedding.status
            val safeHub = if (linkedHub in ALLOWED_HUBS) linkedHub else embedding.linkedHub
            docRef.update(
                mapOf(
                    "title" to safeTitle,
                    "contentPreview" to contentPreview.trim().take(6000),
                    "chunkCount" to chunkCount.coerceIn(1, 500),
                    "tokenCount" to tokenCount.coerceIn(0, 1_000_000),
                    "status" to safeStatus,
                    "includedInGraph" to includedInGraph,
                    "semanticTags" to semanticTags.trim().take(300),
                    "linkedHub" to safeHub,
                    "clusterCategory" to clusterCategory.trim().take(60).ifBlank { "WORKSPACE" },
                    "chunkSummaries" to chunkSummaries.trim().take(4000),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun toggleEmbeddingInGraph(userId: String, embedding: DocumentEmbedding): Result<Unit> {
        val nextIncluded = !embedding.includedInGraph
        val nextStatus = when {
            !nextIncluded -> "Paused"
            embedding.status == "Paused" -> "Indexed"
            else -> embedding.status
        }
        return updateDocumentEmbedding(
            userId = userId,
            embedding = embedding,
            status = nextStatus,
            includedInGraph = nextIncluded,
        )
    }

    suspend fun deleteDocumentEmbedding(userId: String, embeddingId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("embeddings").document(embeddingId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(embeddingId.isNotBlank())
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun recordAgentMetric(
        userId: String,
        agentName: String,
        teamAgent: Boolean,
        sourceKind: String,
        channelName: String,
        modelUsed: String,
        executionMs: Long,
        promptTokens: Int,
        outputTokens: Int,
        totalTokens: Int,
        success: Boolean,
        errorSummary: String = "",
    ): Result<String> {
        val colRef = userDoc(userId).collection("agentMetrics")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeAgent = agentName.trim().take(80).ifBlank { "Dua Assistant" }
            val safeKind = if (sourceKind in ALLOWED_METRIC_SOURCES) sourceKind else "chat"
            val safeChannel = channelName.trim().take(80)
            val safeModel = modelUsed.trim().take(60).ifBlank { "gemini-4-carbon" }
            val safeMs = executionMs.coerceIn(0L, 600_000L)
            val safePrompt = promptTokens.coerceIn(0, 2_000_000)
            val safeOutput = outputTokens.coerceIn(0, 2_000_000)
            val safeTotal = totalTokens.coerceIn(0, 4_000_000)
            val docRef = colRef.document()
            docRef.set(
                mapOf(
                    "agentName" to safeAgent,
                    "teamAgent" to teamAgent,
                    "sourceKind" to safeKind,
                    "channelName" to safeChannel,
                    "modelUsed" to safeModel,
                    "executionMs" to safeMs,
                    "promptTokens" to safePrompt,
                    "outputTokens" to safeOutput,
                    "totalTokens" to safeTotal,
                    "success" to success,
                    "errorSummary" to errorSummary.trim().take(300),
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    private suspend fun deleteCollectionInBatches(
        collectionRef: CollectionReference,
        chunkSize: Int = DELETE_BATCH_LIMIT,
    ) {
        while (true) {
            val docs = collectionRef.limit(chunkSize.toLong()).get().await()
            if (docs.isEmpty) break
            val batch = db.batch()
            docs.documents.forEach { batch.delete(it.reference) }
            batch.commit().await()
            if (docs.size() < chunkSize) break
        }
    }

    private suspend fun <T> fetchBoundedCollection(
        collectionRef: CollectionReference,
        orderField: String = "createdAt",
        direction: Query.Direction = Query.Direction.ASCENDING,
        maxPages: Int = 5,
        pageSize: Int = MAX_RULE_QUERY_LIMIT,
        mapper: (DocumentSnapshot) -> T?,
    ): List<T> {
        val safeLimit = pageSize.coerceIn(1, MAX_RULE_QUERY_LIMIT)
        val collected = mutableListOf<T>()
        var cursor: DocumentSnapshot? = null
        repeat(maxPages.coerceAtLeast(1)) {
            var q: Query = collectionRef
                .orderBy(orderField, direction)
                .limit(safeLimit.toLong())
            if (cursor != null) {
                q = q.startAfter(cursor!!)
            }
            val snap = q.get().await()
            if (snap.isEmpty) return collected
            snap.documents.mapNotNullTo(collected, mapper)
            cursor = snap.documents.lastOrNull()
            if (snap.size() < safeLimit || cursor == null) return collected
        }
        return collected
    }

    suspend fun fetchWorkspaceExportBundle(
        userId: String,
        scope: WorkspaceExportScope,
    ): Result<WorkspaceExportBundle> {
        val userRef = userDoc(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val includeGraph = scope == WorkspaceExportScope.ALL || scope == WorkspaceExportScope.KNOWLEDGE_GRAPH
            val includeChats = scope == WorkspaceExportScope.ALL || scope == WorkspaceExportScope.CONVERSATIONS

            val profileSnap = userRef.get().await()
            val profile = if (profileSnap.exists()) {
                profileSnap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            } else {
                null
            }

            val memories = if (includeGraph) {
                fetchBoundedCollection(
                    collectionRef = userRef.collection("memories"),
                    orderField = "createdAt",
                    direction = Query.Direction.DESCENDING,
                ) { doc ->
                    doc.toObject(MemoryItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            } else emptyList()

            val embeddings = if (includeGraph) {
                fetchBoundedCollection(
                    collectionRef = userRef.collection("embeddings"),
                    orderField = "createdAt",
                    direction = Query.Direction.DESCENDING,
                ) { doc ->
                    doc.toObject(DocumentEmbedding::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            } else emptyList()

            val artifacts = if (includeGraph) {
                fetchBoundedCollection(
                    collectionRef = userRef.collection("artifacts"),
                    orderField = "createdAt",
                    direction = Query.Direction.DESCENDING,
                ) { doc ->
                    doc.toObject(SpaceArtifact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            } else emptyList()

            val agents = if (includeChats) {
                fetchBoundedCollection(
                    collectionRef = userRef.collection("agents"),
                    orderField = "createdAt",
                    direction = Query.Direction.ASCENDING,
                ) { doc ->
                    doc.toObject(CustomAgent::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            } else emptyList()

            val channels = if (includeChats) {
                fetchBoundedCollection(
                    collectionRef = userRef.collection("channels"),
                    orderField = "createdAt",
                    direction = Query.Direction.ASCENDING,
                ) { doc ->
                    doc.toObject(Channel::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
            } else emptyList()

            val messagesByChannel = linkedMapOf<String, List<ChatMessage>>()
            if (includeChats) {
                for (ch in channels) {
                    if (ch.id.isBlank()) continue
                    val msgs = fetchBoundedCollection(
                        collectionRef = userRef.collection("channels").document(ch.id).collection("messages"),
                        orderField = "createdAt",
                        direction = Query.Direction.ASCENDING,
                    ) { doc ->
                        doc.toObject(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                    messagesByChannel[ch.id] = msgs
                }
            }

            Result.success(
                WorkspaceExportBundle(
                    userId = userId,
                    scope = scope,
                    profile = profile,
                    memories = memories,
                    embeddings = embeddings,
                    artifacts = artifacts,
                    agents = agents,
                    channels = channels,
                    messagesByChannelId = messagesByChannel,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, userRef.path)
            Result.failure(e)
        }
    }

    suspend fun createTask(
        userId: String,
        title: String,
        summary: String = "",
        status: String = TaskStatus.NEEDS_INPUT.key,
        priority: String = TaskPriority.CAN_WAIT.key,
        channelId: String = "everything",
        channelTag: String = "Everything",
        assignedAgentName: String = "",
        assignedTeamAgent: Boolean = false,
        attachmentTitle: String = "",
        attachmentMeta: String = "",
        attachmentBody: String = "",
    ): Result<String> {
        val colRef = userDoc(userId).collection("tasks")
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val safeTitle = title.trim().take(160)
            require(safeTitle.isNotEmpty()) { "Task title must not be empty." }
            val safeStatus = if (status in ALLOWED_TASK_STATUSES) status else TaskStatus.NEEDS_INPUT.key
            val safePriority = if (priority in ALLOWED_TASK_PRIORITIES) priority else TaskPriority.CAN_WAIT.key
            val cleanAssignedAgent = assignedAgentName.trim().take(80)
            val docRef = colRef.document()
            docRef.set(
                mapOf(
                    "title" to safeTitle,
                    "summary" to summary.trim().take(600),
                    "status" to safeStatus,
                    "priority" to safePriority,
                    "channelId" to channelId.trim().take(128),
                    "channelTag" to channelTag.trim().take(60).ifBlank { "Everything" },
                    "assignedAgentName" to cleanAssignedAgent,
                    "assignedTeamAgent" to (cleanAssignedAgent.isNotEmpty() && assignedTeamAgent),
                    "attachmentTitle" to attachmentTitle.trim().take(160),
                    "attachmentMeta" to attachmentMeta.trim().take(80),
                    "attachmentBody" to attachmentBody.trim().take(2000),
                    "completed" to (safeStatus == TaskStatus.COMPLETED.key),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, colRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateTask(
        userId: String,
        task: WorkspaceTask,
        title: String = task.title,
        summary: String = task.summary,
        status: String = task.status,
        priority: String = task.priority,
        channelId: String = task.channelId,
        channelTag: String = task.channelTag,
        assignedAgentName: String = task.assignedAgentName,
        assignedTeamAgent: Boolean = task.assignedTeamAgent,
        attachmentTitle: String = task.attachmentTitle,
        attachmentMeta: String = task.attachmentMeta,
        attachmentBody: String = task.attachmentBody,
    ): Result<Unit> {
        val docRef = userDoc(userId).collection("tasks").document(task.id)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(task.id.isNotBlank())
            val safeTitle = title.trim().take(160)
            require(safeTitle.isNotEmpty()) { "Task title must not be empty." }
            val safeStatus = if (status in ALLOWED_TASK_STATUSES) status else task.status
            val safePriority = if (priority in ALLOWED_TASK_PRIORITIES) priority else task.priority
            val cleanAssignedAgent = assignedAgentName.trim().take(80)
            docRef.update(
                mapOf(
                    "title" to safeTitle,
                    "summary" to summary.trim().take(600),
                    "status" to safeStatus,
                    "priority" to safePriority,
                    "channelId" to channelId.trim().take(128),
                    "channelTag" to channelTag.trim().take(60).ifBlank { "Everything" },
                    "assignedAgentName" to cleanAssignedAgent,
                    "assignedTeamAgent" to (cleanAssignedAgent.isNotEmpty() && assignedTeamAgent),
                    "attachmentTitle" to attachmentTitle.trim().take(160),
                    "attachmentMeta" to attachmentMeta.trim().take(80),
                    "attachmentBody" to attachmentBody.trim().take(2000),
                    "completed" to (safeStatus == TaskStatus.COMPLETED.key),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteTask(userId: String, taskId: String): Result<Unit> {
        val docRef = userDoc(userId).collection("tasks").document(taskId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            require(taskId.isNotBlank())
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun deleteUserAccountData(userId: String): Result<Unit> {
        val userRef = userDoc(userId)
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val subCollections = listOf("artifacts", "memories", "automations", "agents", "embeddings", "agentMetrics", "tasks")
            for (sub in subCollections) {
                deleteCollectionInBatches(userRef.collection(sub))
            }
            while (true) {
                val channels = userRef.collection("channels")
                    .limit(DELETE_BATCH_LIMIT.toLong())
                    .get()
                    .await()
                if (channels.isEmpty) break
                for (ch in channels.documents) {
                    deleteCollectionInBatches(ch.reference.collection("messages"))
                }
                val chBatch = db.batch()
                channels.documents.forEach { chBatch.delete(it.reference) }
                chBatch.commit().await()
                if (channels.size() < DELETE_BATCH_LIMIT) break
            }
            userRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, userRef.path)
            Result.failure(e)
        }
    }

    companion object {
        const val CHANNEL_PAGE_SIZE = 50
        const val MESSAGE_PAGE_SIZE = 25
        const val DEFAULT_PAGE_SIZE = 20
        const val ALL_MEMORIES_PAGE_SIZE = 60
        const val METRICS_PAGE_SIZE = 80
        const val DELETE_BATCH_LIMIT = 100
        const val MAX_RULE_QUERY_LIMIT = 100
        private val ALLOWED_BADGE_COLORS = setOf(
            "brown", "yellow", "pink", "clay", "mint", "cyan", "violet",
            "rose", "blush", "sand", "amber", "green", "mist", "blue", "lavender",
        )
        private val ALLOWED_ACCENT_COLORS = setOf("clay", "blue", "violet", "teal", "green", "pink", "amber", "magenta")
        private val ALLOWED_EMBEDDING_SOURCES = setOf("Document", "Note", "Artifact", "Upload", "Markdown")
        private val ALLOWED_EMBEDDING_STATUSES = setOf("Indexed", "Indexing", "Needs Re-index", "Paused")
        private val ALLOWED_HUBS = setOf("profile", "actions", "artifacts", "meetings", "topic")
        private val ALLOWED_MEMORY_KINDS = setOf("snippet", "context", "knowledge")
        private val ALLOWED_METRIC_SOURCES = setOf("chat", "workflow", "dream", "embedding")
        private val ALLOWED_TASK_STATUSES = setOf("needs_input", "ready_for_review", "working", "on_hold", "completed")
        private val ALLOWED_TASK_PRIORITIES = setOf("urgent", "high", "can_wait")
    }
}
