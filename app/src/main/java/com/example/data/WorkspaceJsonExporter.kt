package com.example.data

import com.google.firebase.Timestamp
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

enum class WorkspaceExportScope(
    val key: String,
    val label: String,
    val subtitle: String,
) {
    ALL(
        key = "all",
        label = "Full Export",
        subtitle = "Memory Space knowledge graph + Agent conversation logs",
    ),
    KNOWLEDGE_GRAPH(
        key = "knowledge_graph",
        label = "Knowledge Graph",
        subtitle = "Hubs, memories, embeddings, artifacts & semantic edges",
    ),
    CONVERSATIONS(
        key = "conversations",
        label = "Agent Chats",
        subtitle = "All channels, agent personas & chronological messages",
    ),
}

data class WorkspaceExportBundle(
    val userId: String,
    val scope: WorkspaceExportScope,
    val profile: UserProfile?,
    val memories: List<MemoryItem> = emptyList(),
    val embeddings: List<DocumentEmbedding> = emptyList(),
    val artifacts: List<SpaceArtifact> = emptyList(),
    val agents: List<CustomAgent> = emptyList(),
    val channels: List<Channel> = emptyList(),
    val messagesByChannelId: Map<String, List<ChatMessage>> = emptyMap(),
    val exportedAtEpochMs: Long = System.currentTimeMillis(),
)

data class WorkspaceExportPayload(
    val scope: WorkspaceExportScope,
    val jsonString: String,
    val suggestedFileName: String,
    val nodeCount: Int,
    val edgeCount: Int,
    val channelCount: Int,
    val messageCount: Int,
    val agentCount: Int,
    val byteSize: Int,
)

private data class ExportGraphNode(
    val id: String,
    val kind: String,
    val title: String,
    val subtitle: String,
    val cluster: String,
    val hubKey: String,
    val tags: Set<String>,
    val sourceRefId: String = "",
    val payloadBuilder: () -> JSONObject,
)

object WorkspaceJsonExporter {

    private fun formatIsoUtc(epochMs: Long): String {
        val fmt = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(epochMs))
    }

    private fun Timestamp?.toIsoOrNull(): String? {
        if (this == null) return null
        return formatIsoUtc(this.toDate().time)
    }

    private fun parseTags(raw: String): Set<String> =
        raw.split(',', ' ', ';')
            .map { it.trim().lowercase().removePrefix("#") }
            .filter { it.length >= 2 }
            .toSet()

    fun buildExportPayload(bundle: WorkspaceExportBundle): WorkspaceExportPayload {
        val fileSlugFmt = SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        val fileTimestamp = fileSlugFmt.format(Date(bundle.exportedAtEpochMs))
        val fileName = "dua-${bundle.scope.key}-export-$fileTimestamp.json"

        val root = JSONObject().apply {
            put("schemaVersion", "1.0")
            put("app", "Dua Gen AI")
            put("exportedAt", formatIsoUtc(bundle.exportedAtEpochMs))
            put("exportScope", bundle.scope.key)
            put(
                "workspace",
                JSONObject().apply {
                    put("userId", bundle.userId)
                    put("displayName", bundle.profile?.displayName.orEmpty().ifBlank { "Workspace User" })
                    put("username", bundle.profile?.username.orEmpty())
                    put("about", bundle.profile?.about.orEmpty())
                }
            )
        }

        var totalNodes = 0
        var totalEdges = 0
        var totalChannels = 0
        var totalMessages = 0
        var totalAgents = 0

        if (bundle.scope == WorkspaceExportScope.ALL || bundle.scope == WorkspaceExportScope.KNOWLEDGE_GRAPH) {
            val (graphJson, nodeCount, edgeCount) = buildKnowledgeGraphJson(bundle)
            root.put("memorySpaceKnowledgeGraph", graphJson)
            totalNodes = nodeCount
            totalEdges = edgeCount
        }

        if (bundle.scope == WorkspaceExportScope.ALL || bundle.scope == WorkspaceExportScope.CONVERSATIONS) {
            val (chatsJson, channelCount, messageCount, agentCount) = buildConversationLogsJson(bundle)
            root.put("agentConversationLogs", chatsJson)
            totalChannels = channelCount
            totalMessages = messageCount
            totalAgents = agentCount
        }

        val formatted = root.toString(2)
        return WorkspaceExportPayload(
            scope = bundle.scope,
            jsonString = formatted,
            suggestedFileName = fileName,
            nodeCount = totalNodes,
            edgeCount = totalEdges,
            channelCount = totalChannels,
            messageCount = totalMessages,
            agentCount = totalAgents,
            byteSize = formatted.toByteArray(Charsets.UTF_8).size,
        )
    }

    private fun buildKnowledgeGraphJson(
        bundle: WorkspaceExportBundle,
    ): Triple<JSONObject, Int, Int> {
        val nodes = mutableListOf<ExportGraphNode>()

        val hubDefinitions = listOf(
            Triple("hub_profile", "My Profile", "profile" to "Work & persona identity"),
            Triple("hub_actions", "Next Actions", "actions" to "Anticipated tasks & follow-ups"),
            Triple("hub_artifacts", "My Artifacts", "artifacts" to "Agent deliverables & specs"),
            Triple("hub_meetings", "My Meetings", "meetings" to "Minutes & action transcripts"),
        )

        hubDefinitions.forEach { (id, title, pair) ->
            val (hubKey, desc) = pair
            nodes += ExportGraphNode(
                id = id,
                kind = "hub",
                title = title,
                subtitle = desc,
                cluster = "CORE",
                hubKey = hubKey,
                tags = setOf(hubKey),
                payloadBuilder = {
                    JSONObject().apply {
                        put("id", id)
                        put("kind", "hub")
                        put("title", title)
                        put("description", desc)
                        put("hubKey", hubKey)
                        put("cluster", "CORE")
                        put("tags", JSONArray(listOf(hubKey)))
                    }
                },
            )
        }

        bundle.memories.forEach { mem ->
            val nodeId = "mem_${mem.id}"
            val tags = parseTags(mem.tags)
            val cluster = mem.category.ifBlank { "WORKSPACE" }.uppercase()
            val hubKey = mem.hub.ifBlank { "topic" }
            val memKind = MemoryKind.fromKey(mem.kind).key
            nodes += ExportGraphNode(
                id = nodeId,
                kind = "memory",
                title = mem.title,
                subtitle = mem.body,
                cluster = cluster,
                hubKey = hubKey,
                tags = tags,
                sourceRefId = mem.id,
                payloadBuilder = {
                    JSONObject().apply {
                        put("id", nodeId)
                        put("sourceId", mem.id)
                        put("kind", "memory")
                        put("memoryKind", memKind)
                        put("title", mem.title)
                        put("hub", hubKey)
                        put("category", mem.category)
                        put("cluster", cluster)
                        put("body", mem.body)
                        put("tags", JSONArray(tags.toList()))
                        put("pinnedContext", mem.pinnedContext)
                        if (mem.sourceChannel.isNotBlank()) {
                            put("sourceChannel", mem.sourceChannel)
                        }
                        put("highlightedNew", mem.highlightedNew)
                        put("completed", mem.completed)
                        mem.createdAt.toIsoOrNull()?.let { put("createdAt", it) }
                        mem.updatedAt.toIsoOrNull()?.let { put("updatedAt", it) }
                    }
                },
            )
        }

        bundle.embeddings.forEach { emb ->
            val nodeId = "emb_${emb.id}"
            val tags = parseTags(emb.semanticTags)
            val cluster = emb.clusterCategory.ifBlank { "WORKSPACE" }.uppercase()
            val hubKey = emb.linkedHub.ifBlank { "topic" }
            nodes += ExportGraphNode(
                id = nodeId,
                kind = "embedding",
                title = emb.title,
                subtitle = emb.contentPreview,
                cluster = cluster,
                hubKey = hubKey,
                tags = tags,
                sourceRefId = emb.sourceRefId,
                payloadBuilder = {
                    JSONObject().apply {
                        put("id", nodeId)
                        put("sourceId", emb.id)
                        put("kind", "embedding")
                        put("title", emb.title)
                        put("sourceType", emb.sourceType)
                        put("sourceRefId", emb.sourceRefId)
                        put("linkedHub", hubKey)
                        put("clusterCategory", cluster)
                        put("embeddingModel", emb.embeddingModel)
                        put("vectorDimensions", emb.vectorDimensions)
                        put("chunkCount", emb.chunkCount)
                        put("tokenCount", emb.tokenCount)
                        put("status", emb.status)
                        put("includedInGraph", emb.includedInGraph)
                        put("semanticTags", JSONArray(tags.toList()))
                        put("contentPreview", emb.contentPreview)
                        put("chunkSummaries", emb.chunkSummaries)
                        emb.createdAt.toIsoOrNull()?.let { put("createdAt", it) }
                        emb.updatedAt.toIsoOrNull()?.let { put("updatedAt", it) }
                    }
                },
            )
        }

        bundle.artifacts.forEach { art ->
            val nodeId = "art_${art.id}"
            val cluster = art.kind.ifBlank { "DOCUMENT" }.uppercase()
            val tags = parseTags("${art.kind},${art.sourceTag}")
            nodes += ExportGraphNode(
                id = nodeId,
                kind = "artifact",
                title = art.title,
                subtitle = art.summary,
                cluster = cluster,
                hubKey = "artifacts",
                tags = tags,
                sourceRefId = art.id,
                payloadBuilder = {
                    JSONObject().apply {
                        put("id", nodeId)
                        put("sourceId", art.id)
                        put("kind", "artifact")
                        put("artifactKind", art.kind)
                        put("title", art.title)
                        put("sourceTag", art.sourceTag)
                        put("summary", art.summary)
                        put("bookmarked", art.bookmarked)
                        put("hub", "artifacts")
                        put("cluster", cluster)
                        art.createdAt.toIsoOrNull()?.let { put("createdAt", it) }
                        art.updatedAt.toIsoOrNull()?.let { put("updatedAt", it) }
                    }
                },
            )
        }

        val edgesJson = JSONArray()
        var edgeCount = 0
        for (i in nodes.indices) {
            for (j in (i + 1) until nodes.size) {
                val a = nodes[i]
                val b = nodes[j]
                if (a.kind == "hub" && b.kind == "hub") continue

                val sharedTags = a.tags.intersect(b.tags)
                val sameHub = a.hubKey == b.hubKey && (a.kind == "hub" || b.kind == "hub")
                val sameCluster = a.cluster == b.cluster && a.cluster != "CORE" && a.kind != b.kind
                val directRef = (a.sourceRefId.isNotBlank() && a.sourceRefId == b.sourceRefId && a.id != b.id)

                val edgeSpec: Triple<String, String, Double>? = when {
                    directRef -> Triple("source_ref", "source:${a.sourceRefId}", 2.4)
                    sharedTags.isNotEmpty() -> Triple(
                        "shared_tag",
                        "#${sharedTags.first()}",
                        (1.2 + sharedTags.size * 0.45).coerceAtMost(2.5),
                    )
                    sameHub -> Triple("hub_link", a.hubKey, 1.4)
                    sameCluster -> Triple("cluster_link", a.cluster.lowercase(), 0.9)
                    else -> null
                }

                if (edgeSpec != null) {
                    val (relation, reason, weight) = edgeSpec
                    edgeCount++
                    edgesJson.put(
                        JSONObject().apply {
                            put("sourceId", a.id)
                            put("targetId", b.id)
                            put("relation", relation)
                            put("reason", reason)
                            put("weight", weight)
                            if (sharedTags.isNotEmpty()) {
                                put("sharedTags", JSONArray(sharedTags.toList()))
                            }
                        }
                    )
                }
            }
        }

        val nodesJson = JSONArray()
        nodes.forEach { nodesJson.put(it.payloadBuilder()) }

        val totalTokens = bundle.embeddings.sumOf { it.tokenCount }
        val clusters = nodes.map { it.cluster }.filter { it.isNotBlank() }.toSet()

        val graphObj = JSONObject().apply {
            put(
                "stats",
                JSONObject().apply {
                    put("nodeCount", nodes.size)
                    put("edgeCount", edgeCount)
                    put("hubCount", hubDefinitions.size)
                    put("memoryCount", bundle.memories.size)
                    put("snippetCount", bundle.memories.count { MemoryKind.fromKey(it.kind) == MemoryKind.SNIPPET })
                    put("contextCount", bundle.memories.count { MemoryKind.fromKey(it.kind) == MemoryKind.CONTEXT })
                    put("knowledgeCount", bundle.memories.count { MemoryKind.fromKey(it.kind) == MemoryKind.KNOWLEDGE })
                    put("pinnedContextCount", bundle.memories.count { it.pinnedContext })
                    put("embeddingCount", bundle.embeddings.size)
                    put("artifactCount", bundle.artifacts.size)
                    put("totalEmbeddingTokens", totalTokens)
                    put("clusters", JSONArray(clusters.sorted()))
                }
            )
            put("nodes", nodesJson)
            put("edges", edgesJson)
        }
        return Triple(graphObj, nodes.size, edgeCount)
    }

    private data class ConversationJsonStats(
        val json: JSONObject,
        val channelCount: Int,
        val messageCount: Int,
        val agentCount: Int,
    )

    private fun buildConversationLogsJson(bundle: WorkspaceExportBundle): ConversationJsonStats {
        val agentsArray = JSONArray()
        bundle.agents.forEach { agent ->
            val tags = parseTags(agent.tags)
            agentsArray.put(
                JSONObject().apply {
                    put("id", agent.id)
                    put("name", agent.name)
                    put("teamAgent", agent.teamAgent)
                    put("department", agent.department)
                    put("memberCount", agent.memberCount)
                    put("description", agent.description)
                    put("systemPrompt", agent.systemPrompt)
                    put("tags", JSONArray(tags.toList()))
                    agent.createdAt.toIsoOrNull()?.let { put("createdAt", it) }
                }
            )
        }

        var totalMessages = 0
        val conversationsArray = JSONArray()
        bundle.channels.forEach { ch ->
            val msgs = bundle.messagesByChannelId[ch.id].orEmpty()
            totalMessages += msgs.size
            val msgsArray = JSONArray()
            msgs.forEach { msg ->
                msgsArray.put(
                    JSONObject().apply {
                        put("id", msg.id)
                        put("role", msg.role)
                        put("content", msg.content)
                        if (msg.thoughtSummary.isNotBlank()) {
                            put("thoughtSummary", msg.thoughtSummary)
                        }
                        if (msg.channelTag.isNotBlank()) {
                            put("channelTag", msg.channelTag)
                        }
                        if (msg.attachmentLabel.isNotBlank()) {
                            put("attachmentLabel", msg.attachmentLabel)
                        }
                        msg.createdAt.toIsoOrNull()?.let { put("createdAt", it) }
                    }
                )
            }
            conversationsArray.put(
                JSONObject().apply {
                    put("channelId", ch.id)
                    put("name", ch.name)
                    put("subtitle", ch.subtitle)
                    put("rootChannel", ch.rootChannel)
                    put("badgeColor", ch.badgeColor)
                    put("agentName", ch.agentName)
                    put("messageCount", msgs.size)
                    ch.createdAt.toIsoOrNull()?.let { put("createdAt", it) }
                    ch.updatedAt.toIsoOrNull()?.let { put("updatedAt", it) }
                    put("messages", msgsArray)
                }
            )
        }

        val teamCount = bundle.agents.count { it.teamAgent }
        val chatsObj = JSONObject().apply {
            put(
                "stats",
                JSONObject().apply {
                    put("channelCount", bundle.channels.size)
                    put("messageCount", totalMessages)
                    put("agentCount", bundle.agents.size)
                    put("teamAgentCount", teamCount)
                    put("soloAgentCount", bundle.agents.size - teamCount)
                }
            )
            put("agents", agentsArray)
            put("conversations", conversationsArray)
        }
        return ConversationJsonStats(
            json = chatsObj,
            channelCount = bundle.channels.size,
            messageCount = totalMessages,
            agentCount = bundle.agents.size,
        )
    }
}
