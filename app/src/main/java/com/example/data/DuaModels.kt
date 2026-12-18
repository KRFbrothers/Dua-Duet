package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val displayName: String = "",
    val about: String = "",
    val username: String = "",
    val email: String = "",
    val taskAlertsEnabled: Boolean = true,
    val appearance: String = "system",
    val accentColor: String = "clay",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Channel(
    @DocumentId val id: String = "",
    val name: String = "",
    val subtitle: String = "",
    val rootChannel: Boolean = false,
    val badgeColor: String = "brown",
    val agentName: String = "",
    val iconKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val role: String = "user",
    val content: String = "",
    val thoughtSummary: String = "",
    val channelTag: String = "",
    val attachmentLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SpaceArtifact(
    @DocumentId val id: String = "",
    val title: String = "",
    val kind: String = "Document",
    val sourceTag: String = "My chats",
    val summary: String = "",
    val bookmarked: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

enum class MemoryKind(
    val key: String,
    val label: String,
    val pluralLabel: String,
) {
    SNIPPET("snippet", "Snippet", "Snippets"),
    CONTEXT("context", "Context", "Context"),
    KNOWLEDGE("knowledge", "Knowledge", "Knowledge");

    companion object {
        fun fromKey(raw: String?): MemoryKind =
            entries.firstOrNull { it.key.equals(raw?.trim(), ignoreCase = true) } ?: KNOWLEDGE
    }
}

@Keep
@IgnoreExtraProperties
data class MemoryItem(
    @DocumentId val id: String = "",
    val title: String = "",
    val hub: String = "topic",
    val kind: String = MemoryKind.KNOWLEDGE.key,
    val category: String = "",
    val body: String = "",
    val tags: String = "",
    val pinnedContext: Boolean = false,
    val sourceChannel: String = "",
    val highlightedNew: Boolean = false,
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AutomationRule(
    @DocumentId val id: String = "",
    val title: String = "",
    val schedule: String = "",
    val category: String = "my",
    val agentName: String = "",
    val enabled: Boolean = true,
    val triggerType: String = "schedule",
    val triggerConfig: String = "",
    val stepsJson: String = "[]",
    val stepCount: Int = 1,
    val lastRunStatus: String = "Idle",
    val lastRunSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CustomAgent(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val systemPrompt: String = "",
    val teamAgent: Boolean = false,
    val department: String = "",
    val tags: String = "",
    val memberCount: Int = 1,
    @ServerTimestamp val createdAt: Timestamp? = null,
)

data class DeviceSessionItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val hasError: Boolean = false,
    val channelHint: String = "everything",
)

data class ComputerNode(
    val id: String,
    val name: String,
    val detail: String,
    val online: Boolean,
    val isCloud: Boolean = false,
    val actionHint: String = "",
)

@Keep
@IgnoreExtraProperties
data class DocumentEmbedding(
    @DocumentId val id: String = "",
    val title: String = "",
    val sourceType: String = "Document",
    val sourceRefId: String = "",
    val contentPreview: String = "",
    val embeddingModel: String = "gemini-embedding-001",
    val vectorDimensions: Int = 768,
    val chunkCount: Int = 1,
    val tokenCount: Int = 0,
    val status: String = "Indexed",
    val includedInGraph: Boolean = true,
    val semanticTags: String = "",
    val linkedHub: String = "topic",
    val clusterCategory: String = "WORKSPACE",
    val chunkSummaries: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AgentExecutionMetric(
    @DocumentId val id: String = "",
    val agentName: String = "",
    val teamAgent: Boolean = false,
    val sourceKind: String = "chat",
    val channelName: String = "Everything",
    val modelUsed: String = "gemini-4-carbon",
    val executionMs: Long = 0L,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val totalTokens: Int = 0,
    val success: Boolean = true,
    val errorSummary: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

enum class TaskStatus(val key: String, val label: String) {
    NEEDS_INPUT("needs_input", "Needs input"),
    READY_FOR_REVIEW("ready_for_review", "Ready for review"),
    WORKING("working", "Working"),
    ON_HOLD("on_hold", "On hold"),
    COMPLETED("completed", "Completed");

    companion object {
        fun fromKey(raw: String): TaskStatus =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: NEEDS_INPUT
    }
}

enum class TaskPriority(val key: String, val label: String) {
    URGENT("urgent", "Urgent"),
    HIGH("high", "High"),
    CAN_WAIT("can_wait", "Can wait");

    companion object {
        fun fromKey(raw: String): TaskPriority =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: CAN_WAIT
    }
}

@Keep
@IgnoreExtraProperties
data class WorkspaceTask(
    @DocumentId val id: String = "",
    val title: String = "",
    val summary: String = "",
    val status: String = TaskStatus.NEEDS_INPUT.key,
    val priority: String = TaskPriority.CAN_WAIT.key,
    val channelId: String = "everything",
    val channelTag: String = "Everything",
    val assignedAgentName: String = "",
    val assignedTeamAgent: Boolean = false,
    val attachmentTitle: String = "",
    val attachmentMeta: String = "",
    val attachmentBody: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class PagedSlice<T>(
    val items: List<T> = emptyList(),
    val lastSnapshot: DocumentSnapshot? = null,
    val hasMore: Boolean = false,
)
