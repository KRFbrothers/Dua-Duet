package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.ChatMessage
import com.example.data.MemoryItem
import com.example.data.MemoryKind
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "DuaAiService"
private const val PRIMARY_MODEL = "gemini-4-carbon"
private const val EMBEDDING_ANALYSIS_PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 35_000L
private const val FALLBACK_TIMEOUT_MS = 25_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiReplyResult(
    val content: String,
    val thoughtSummary: String,
    val modelUsed: String,
    val executionMs: Long = 0L,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val totalTokens: Int = 0,
)

data class EmbeddingAnalysisResult(
    val clusterCategory: String,
    val linkedHub: String,
    val semanticTags: String,
    val chunkSummaries: List<String>,
    val modelUsed: String,
    val executionMs: Long = 0L,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val totalTokens: Int = 0,
)

data class MemoryOrganizationResult(
    val title: String,
    val kind: String,
    val category: String,
    val hub: String,
    val tags: String,
    val recommendPinContext: Boolean,
    val modelUsed: String,
    val executionMs: Long = 0L,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val totalTokens: Int = 0,
)

data class TaskExecutionResult(
    val updatedSummary: String,
    val deliverableTitle: String,
    val deliverableMeta: String,
    val deliverableBody: String,
    val executionSteps: List<String>,
    val modelUsed: String,
    val executionMs: Long = 0L,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val totalTokens: Int = 0,
)

data class ExtractedMemoryCandidate(
    val id: String,
    val title: String,
    val kind: String,
    val category: String,
    val hub: String,
    val body: String,
    val tags: String,
    val recommendPinContext: Boolean,
    val rationale: String,
)

data class MemoryExtractionResult(
    val candidates: List<ExtractedMemoryCandidate>,
    val modelUsed: String,
    val executionMs: Long = 0L,
    val promptTokens: Int = 0,
    val outputTokens: Int = 0,
    val totalTokens: Int = 0,
)

class DuaAiService {

    private val defaultHighThinkingModel: GenerativeModel by lazy {
        buildModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.HIGH,
            systemPrompt = null,
        )
    }

    private val defaultLowThinkingModel: GenerativeModel by lazy {
        buildModel(
            modelName = PRIMARY_MODEL,
            level = ThinkingLevel.LOW,
            systemPrompt = null,
        )
    }

    private val defaultFallbackModel: GenerativeModel by lazy {
        buildModel(
            modelName = FALLBACK_MODEL,
            level = ThinkingLevel.MINIMAL,
            systemPrompt = null,
        )
    }

    private fun buildModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String?,
    ): GenerativeModel {
        val sysContent = systemPrompt?.takeIf { it.isNotBlank() }?.let { promptText ->
            content { text(promptText) }
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                // maxOutputTokens is intentionally omitted so Thinking Mode can complete full responses.
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sysContent,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        onFailover: (() -> Unit)? = null,
        block: suspend (GenerativeModel, String) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) timed out after ${PRIMARY_TIMEOUT_MS}ms; failing over", e)
            onFailover?.invoke()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model ($PRIMARY_MODEL) hit transient error; failing over", e)
            onFailover?.invoke()
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback, FALLBACK_MODEL) }
    }

    private fun resolveTokenCounts(
        rawPrompt: Int,
        rawOutput: Int,
        rawTotal: Int,
        promptText: String,
        outputText: String,
    ): Triple<Int, Int, Int> {
        val promptEst = rawPrompt.takeIf { it > 0 } ?: (promptText.length / 4).coerceAtLeast(12)
        val outputEst = rawOutput.takeIf { it > 0 } ?: (outputText.length / 4).coerceAtLeast(8)
        val totalEst = rawTotal.takeIf { it > 0 } ?: (promptEst + outputEst)
        return Triple(promptEst, outputEst, totalEst)
    }

    suspend fun streamChatReply(
        historyMessages: List<ChatMessage>,
        userPrompt: String,
        attachedImage: Bitmap? = null,
        thinkingModeHigh: Boolean = true,
        agentName: String = "",
        agentSystemPrompt: String = "",
        channelName: String = "Everything",
        channelSubtitle: String = "",
        memoryContextItems: List<MemoryItem> = emptyList(),
        groundedMemories: List<GroundedMemoryItem> = emptyList(),
        onThinkingUpdate: (String) -> Unit = {},
        onPartialText: (String) -> Unit = {},
    ): AiReplyResult {
        val effectiveGrounded = if (groundedMemories.isNotEmpty()) {
            groundedMemories
                .filter { it.item.title.isNotBlank() || it.item.body.isNotBlank() }
                .take(8)
        } else {
            memoryContextItems
                .filter { it.title.isNotBlank() || it.body.isNotBlank() }
                .take(8)
                .map { mem ->
                    GroundedMemoryItem(
                        item = mem,
                        source = if (mem.pinnedContext) MemoryGroundSource.PINNED else MemoryGroundSource.AUTO_RETRIEVED,
                        score = 0,
                        reason = if (mem.pinnedContext) "Pinned workspace context" else "Memory Space",
                    )
                }
        }

        val basePersona = buildString {
            append("You are Dua, a calm, concise, deeply capable AI workspace partner inside the Dua Warm Android app. ")
            append("Active channel: #$channelName. ")
            if (channelSubtitle.isNotBlank()) {
                append("Channel focus: ${channelSubtitle.trim()}. ")
            }
            if (agentName.isNotBlank()) {
                append("Active agent persona: $agentName. ")
            }
            if (agentSystemPrompt.isNotBlank()) {
                append(agentSystemPrompt)
                append(" ")
            }
            if (effectiveGrounded.isNotEmpty()) {
                appendLine("\n\n[Dua Memory Space Grounding — ${effectiveGrounded.size} retrieved items]")
                appendLine("Ground your response in these relevant Memory Space snippets, context rules, and knowledge items. Prioritize pinned context rules and reference grounded facts naturally without inventing missing details:")
                effectiveGrounded.forEachIndexed { index, entry ->
                    val mem = entry.item
                    val kindLabel = MemoryKind.fromKey(mem.kind).label.uppercase()
                    val catLabel = mem.category.ifBlank { "WORKSPACE" }.uppercase()
                    val snippetBody = mem.body.trim().take(700)
                    append("${index + 1}. [$kindLabel · ${entry.source.label} | $catLabel] ${mem.title.trim()}")
                    if (entry.reason.isNotBlank()) {
                        append(" — ${entry.reason}")
                    }
                    appendLine()
                    if (snippetBody.isNotBlank()) {
                        appendLine("   $snippetBody")
                    }
                    if (mem.tags.isNotBlank()) {
                        appendLine("   Tags: ${mem.tags.trim()}")
                    }
                }
            }
        }

        val useDefault = agentName.isBlank() &&
            agentSystemPrompt.isBlank() &&
            channelName == "Everything" &&
            channelSubtitle.isBlank() &&
            effectiveGrounded.isEmpty()

        val primary = if (useDefault) {
            if (thinkingModeHigh) defaultHighThinkingModel else defaultLowThinkingModel
        } else {
            buildModel(
                modelName = PRIMARY_MODEL,
                level = if (thinkingModeHigh) ThinkingLevel.HIGH else ThinkingLevel.LOW,
                systemPrompt = basePersona,
            )
        }

        val fallback = if (useDefault) {
            defaultFallbackModel
        } else {
            buildModel(
                modelName = FALLBACK_MODEL,
                level = ThinkingLevel.MINIMAL,
                systemPrompt = basePersona,
            )
        }

        val history: List<Content> = historyMessages
            .filter { it.content.isNotBlank() }
            .takeLast(14)
            .map { msg ->
                val role = if (msg.role == "assistant") "model" else "user"
                content(role) { text(msg.content) }
            }

        val turnContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            text(userPrompt)
        }

        return runWithFallback(
            primary = primary,
            fallback = fallback,
            onFailover = {
                onThinkingUpdate("Primary model busy — switching to $FALLBACK_MODEL...")
            }
        ) { model, usedModel ->
            val chat = model.startChat(history = history)
            val buffer = StringBuilder()
            val startMs = System.currentTimeMillis()
            var thinkingChunks = 0
            var firstTokenElapsedMs: Long? = null
            var rawPromptTokens = 0
            var rawOutputTokens = 0
            var rawTotalTokens = 0

            val levelLabel = if (usedModel == PRIMARY_MODEL) {
                if (thinkingModeHigh) "Thinking High · $PRIMARY_MODEL" else "Thinking Low · $PRIMARY_MODEL"
            } else {
                "Fast Fallback · $FALLBACK_MODEL"
            }
            onThinkingUpdate("$levelLabel — reasoning...")

            chat.sendMessageStream(turnContent).collect { chunk ->
                chunk.usageMetadata?.let { meta ->
                    val p = meta.promptTokenCount ?: 0
                    val o = meta.candidatesTokenCount ?: 0
                    val t = meta.totalTokenCount ?: 0
                    if (p > 0) rawPromptTokens = p
                    if (o > 0) rawOutputTokens = o
                    if (t > 0) rawTotalTokens = t
                }
                val delta = chunk.text
                if (delta.isNullOrEmpty()) {
                    thinkingChunks++
                    val elapsedSec = ((System.currentTimeMillis() - startMs) / 1000.0)
                    onThinkingUpdate("$levelLabel — deliberating (${String.format("%.1fs", elapsedSec)})")
                } else {
                    if (firstTokenElapsedMs == null) {
                        firstTokenElapsedMs = System.currentTimeMillis() - startMs
                    }
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
            }

            val fullText = buffer.toString().trim()
            check(fullText.isNotBlank()) { "Model returned an empty response." }
            val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val thinkTime = firstTokenElapsedMs ?: elapsedMs
            val historyChars = historyMessages.takeLast(14).sumOf { it.content.length }
            val (pTokens, oTokens, tTokens) = resolveTokenCounts(
                rawPrompt = rawPromptTokens,
                rawOutput = rawOutputTokens,
                rawTotal = rawTotalTokens,
                promptText = basePersona + userPrompt + " ".repeat(historyChars.coerceAtMost(4000)),
                outputText = fullText,
            )
            val groundingStepLine = if (effectiveGrounded.isNotEmpty()) {
                val labels = effectiveGrounded.joinToString(", ") {
                    "${it.item.title.trim().take(28)} (${it.source.label})"
                }
                "\nGrounded with ${effectiveGrounded.size} Memory Space items: $labels"
            } else {
                ""
            }
            val summary = "$levelLabel · first token in ${String.format("%.1fs", thinkTime / 1000.0)} ($thinkingChunks reasoning steps)$groundingStepLine"
            AiReplyResult(
                content = fullText,
                thoughtSummary = summary,
                modelUsed = usedModel,
                executionMs = elapsedMs,
                promptTokens = pTokens,
                outputTokens = oTokens,
                totalTokens = tTokens,
            )
        }
    }

    suspend fun dreamSynthesize(
        hubTitle: String,
        existingNotes: String,
        recentTopics: List<String>,
        onStatus: (String) -> Unit = {},
    ): AiReplyResult {
        val systemText = "You are Dua Memory Dreamer. Synthesize clear, concise, actionable personal workspace insights and next actions in crisp bullet points using calm editorial prose."
        val primary = buildModel(PRIMARY_MODEL, ThinkingLevel.HIGH, systemText)
        val fallback = buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemText)

        val promptText = buildString {
            appendLine("Synthesize fresh updates for '$hubTitle'.")
            if (existingNotes.isNotBlank()) {
                appendLine("Existing notes:\n$existingNotes")
            }
            if (recentTopics.isNotEmpty()) {
                appendLine("Recent workspace topics:\n- " + recentTopics.joinToString("\n- "))
            }
            appendLine("Return 3 to 5 crisp, high-signal bullet points updating this view.")
        }

        return runWithFallback(primary = primary, fallback = fallback) { model, usedModel ->
            onStatus("Dreaming with $usedModel (Thinking High)...")
            val buffer = StringBuilder()
            val startMs = System.currentTimeMillis()
            var rawPromptTokens = 0
            var rawOutputTokens = 0
            var rawTotalTokens = 0
            model.generateContentStream(promptText).collect { chunk ->
                chunk.usageMetadata?.let { meta ->
                    val p = meta.promptTokenCount ?: 0
                    val o = meta.candidatesTokenCount ?: 0
                    val t = meta.totalTokenCount ?: 0
                    if (p > 0) rawPromptTokens = p
                    if (o > 0) rawOutputTokens = o
                    if (t > 0) rawTotalTokens = t
                }
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            val result = buffer.toString().trim()
            check(result.isNotBlank()) { "Dream synthesis returned an empty response." }
            val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val secs = elapsedMs / 1000.0
            val (pTokens, oTokens, tTokens) = resolveTokenCounts(
                rawPrompt = rawPromptTokens,
                rawOutput = rawOutputTokens,
                rawTotal = rawTotalTokens,
                promptText = systemText + promptText,
                outputText = result,
            )
            AiReplyResult(
                content = result,
                thoughtSummary = "$usedModel · Thinking High (${String.format("%.1fs", secs)})",
                modelUsed = usedModel,
                executionMs = elapsedMs,
                promptTokens = pTokens,
                outputTokens = oTokens,
                totalTokens = tTokens,
            )
        }
    }

    private val embeddingSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "clusterCategory" to Schema.enumeration(
                    values = listOf("DESIGN SYSTEM", "ENGINEERING", "ARCHITECTURE", "RESEARCH", "PRODUCT", "WORKSPACE"),
                    description = "Primary knowledge cluster category for this document",
                ),
                "linkedHub" to Schema.enumeration(
                    values = listOf("topic", "profile", "actions", "artifacts", "meetings"),
                    description = "Best matching Dua Memory hub",
                ),
                "semanticTags" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 5 lowercase hashtag keywords starting with # linking this document in the knowledge graph",
                ),
                "chunkSummaries" to Schema.array(
                    items = Schema.string(),
                    description = "2 to 4 concise, high-signal semantic chunk summaries extracted from the document",
                ),
            ),
        )
    }

    private fun buildEmbeddingModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = embeddingSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryEmbeddingModel by lazy {
        buildEmbeddingModel(EMBEDDING_ANALYSIS_PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackEmbeddingModel by lazy {
        buildEmbeddingModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    suspend fun analyzeDocumentForEmbedding(
        title: String,
        content: String,
        existingTopics: List<String>,
    ): EmbeddingAnalysisResult {
        val prompt = buildString {
            appendLine("Analyze this workspace document for semantic vector indexing and Knowledge Graph linking in Dua Memory Space.")
            appendLine("Title: $title")
            if (existingTopics.isNotEmpty()) {
                appendLine("Existing knowledge graph nodes for cross-linking: ${existingTopics.take(12).joinToString(", ")}")
            }
            appendLine("Document content:\n${content.take(4500)}")
        }

        val embedStartMs = System.currentTimeMillis()
        var embedPromptTokens = 0
        var embedOutputTokens = 0
        var embedTotalTokens = 0
        val (jsonRaw, usedModel) = try {
            withTimeout(25_000L) {
                val buffer = StringBuilder()
                primaryEmbeddingModel.generateContentStream(prompt).collect { chunk ->
                    chunk.usageMetadata?.let { meta ->
                        val p = meta.promptTokenCount ?: 0
                        val o = meta.candidatesTokenCount ?: 0
                        val t = meta.totalTokenCount ?: 0
                        if (p > 0) embedPromptTokens = p
                        if (o > 0) embedOutputTokens = o
                        if (t > 0) embedTotalTokens = t
                    }
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString() to EMBEDDING_ANALYSIS_PRIMARY_MODEL
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary embedding analyzer timed out; falling back", e)
            withTimeout(35_000L) {
                val buffer = StringBuilder()
                fallbackEmbeddingModel.generateContentStream(prompt).collect { chunk ->
                    chunk.usageMetadata?.let { meta ->
                        val p = meta.promptTokenCount ?: 0
                        val o = meta.candidatesTokenCount ?: 0
                        val t = meta.totalTokenCount ?: 0
                        if (p > 0) embedPromptTokens = p
                        if (o > 0) embedOutputTokens = o
                        if (t > 0) embedTotalTokens = t
                    }
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString() to FALLBACK_MODEL
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary embedding analyzer hit transient failure; falling back", e)
            withTimeout(35_000L) {
                val buffer = StringBuilder()
                fallbackEmbeddingModel.generateContentStream(prompt).collect { chunk ->
                    chunk.usageMetadata?.let { meta ->
                        val p = meta.promptTokenCount ?: 0
                        val o = meta.candidatesTokenCount ?: 0
                        val t = meta.totalTokenCount ?: 0
                        if (p > 0) embedPromptTokens = p
                        if (o > 0) embedOutputTokens = o
                        if (t > 0) embedTotalTokens = t
                    }
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString() to FALLBACK_MODEL
            }
        }

        check(jsonRaw.isNotBlank()) { "Document analysis returned empty output." }
        val json = JSONObject(jsonRaw)
        val cluster = json.optString("clusterCategory", "WORKSPACE").ifBlank { "WORKSPACE" }
        val hub = json.optString("linkedHub", "topic").ifBlank { "topic" }
        val tagsArray = json.optJSONArray("semanticTags")
        val tagsList = buildList {
            if (tagsArray != null) {
                for (i in 0 until tagsArray.length()) {
                    val raw = tagsArray.optString(i).trim()
                    if (raw.isNotEmpty()) {
                        add(if (raw.startsWith("#")) raw.lowercase() else "#${raw.lowercase().replace(' ', '-')}")
                    }
                }
            }
        }.distinct().take(5)
        val chunksArray = json.optJSONArray("chunkSummaries")
        val chunks = buildList {
            if (chunksArray != null) {
                for (i in 0 until chunksArray.length()) {
                    val item = chunksArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }.take(6)

        val embedElapsedMs = (System.currentTimeMillis() - embedStartMs).coerceAtLeast(1L)
        val (ePrompt, eOut, eTotal) = resolveTokenCounts(
            rawPrompt = embedPromptTokens,
            rawOutput = embedOutputTokens,
            rawTotal = embedTotalTokens,
            promptText = prompt,
            outputText = jsonRaw,
        )

        return EmbeddingAnalysisResult(
            clusterCategory = cluster,
            linkedHub = hub,
            semanticTags = tagsList.joinToString(" ").ifBlank { "#dua-space #knowledge" },
            chunkSummaries = chunks.ifEmpty { listOf(content.trim().take(180).ifBlank { title }) },
            modelUsed = usedModel,
            executionMs = embedElapsedMs,
            promptTokens = ePrompt,
            outputTokens = eOut,
            totalTokens = eTotal,
        )
    }

    suspend fun executeWorkflowStep(
        workflowTitle: String,
        stepIndex: Int,
        totalSteps: Int,
        stepTitle: String,
        stepTypeLabel: String,
        agentName: String,
        targetChannel: String,
        instruction: String,
        triggerSummary: String,
        previousOutput: String,
        agentSystemPrompt: String = "",
    ): AiReplyResult {
        val sysText = buildString {
            append("You are $agentName inside the Dua Automations workflow engine. ")
            append("Execute step ${stepIndex + 1} of $totalSteps ($stepTypeLabel) concisely and accurately. ")
            if (agentSystemPrompt.isNotBlank()) {
                append(agentSystemPrompt)
            }
        }
        val primary = buildModel(PRIMARY_MODEL, ThinkingLevel.LOW, sysText)
        val fallback = buildModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, sysText)

        val resolvedInstruction = instruction
            .replace("{{trigger.context}}", triggerSummary.ifBlank { workflowTitle })
            .replace("{{prev.output}}", previousOutput.ifBlank { "No prior step output yet." })

        val promptText = buildString {
            appendLine("Workflow: $workflowTitle")
            appendLine("Step ${stepIndex + 1}/$totalSteps: $stepTitle ($stepTypeLabel)")
            appendLine("Target channel: #$targetChannel")
            appendLine("Trigger context: $triggerSummary")
            if (previousOutput.isNotBlank()) {
                appendLine("Previous step output:\n${previousOutput.take(2000)}")
            }
            appendLine("Instruction:\n$resolvedInstruction")
            appendLine("Return a clear, practical, well-structured output (3-6 concise lines) ready to pass to the next step.")
        }

        return runWithFallback(primary = primary, fallback = fallback) { model, usedModel ->
            val startMs = System.currentTimeMillis()
            val buffer = StringBuilder()
            var rawPromptTokens = 0
            var rawOutputTokens = 0
            var rawTotalTokens = 0
            model.generateContentStream(promptText).collect { chunk ->
                chunk.usageMetadata?.let { meta ->
                    val p = meta.promptTokenCount ?: 0
                    val o = meta.candidatesTokenCount ?: 0
                    val t = meta.totalTokenCount ?: 0
                    if (p > 0) rawPromptTokens = p
                    if (o > 0) rawOutputTokens = o
                    if (t > 0) rawTotalTokens = t
                }
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            val result = buffer.toString().trim()
            check(result.isNotBlank()) { "Workflow step returned an empty response." }
            val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
            val elapsed = elapsedMs / 1000.0
            val (pTokens, oTokens, tTokens) = resolveTokenCounts(
                rawPrompt = rawPromptTokens,
                rawOutput = rawOutputTokens,
                rawTotal = rawTotalTokens,
                promptText = sysText + promptText,
                outputText = result,
            )
            AiReplyResult(
                content = result,
                thoughtSummary = "$usedModel · Step ${stepIndex + 1} (${String.format("%.1fs", elapsed)})",
                modelUsed = usedModel,
                executionMs = elapsedMs,
                promptTokens = pTokens,
                outputTokens = oTokens,
                totalTokens = tTokens,
            )
        }
    }

    private val memoryOrganizationSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "title" to Schema.string(
                    description = "Concise, clear title (4 to 10 words) for this memory item",
                ),
                "kind" to Schema.enumeration(
                    values = listOf("snippet", "context", "knowledge"),
                    description = "snippet for reusable code/prompts/commands, context for persistent AI preferences/project rules, knowledge for facts/notes/decisions",
                ),
                "category" to Schema.enumeration(
                    values = listOf(
                        "ENGINEERING",
                        "DESIGN SYSTEM",
                        "PROMPTING",
                        "ARCHITECTURE",
                        "PRODUCT",
                        "RESEARCH",
                        "MEETINGS",
                        "WORKSPACE",
                    ),
                    description = "Primary Memory Space organizer category",
                ),
                "hub" to Schema.enumeration(
                    values = listOf("topic", "profile", "actions", "artifacts", "meetings"),
                    description = "Most appropriate Dua Memory hub",
                ),
                "tags" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 5 lowercase hashtag keywords starting with #",
                ),
                "recommendPinContext" to Schema.boolean(
                    description = "True if this item defines standing rules, style guidelines, or core architecture useful across AI chats",
                ),
            ),
        )
    }

    private fun buildMemoryOrganizerModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = memoryOrganizationSchema
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryMemoryOrganizerModel by lazy {
        buildMemoryOrganizerModel(EMBEDDING_ANALYSIS_PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackMemoryOrganizerModel by lazy {
        buildMemoryOrganizerModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    suspend fun organizeMemoryDraft(
        title: String,
        body: String,
        currentKind: String,
    ): MemoryOrganizationResult {
        val prompt = buildString {
            appendLine("Classify and organize this Dua Memory Space entry for an AI workspace.")
            appendLine("Current kind hint: ${currentKind.ifBlank { "knowledge" }}")
            if (title.isNotBlank()) appendLine("Draft title: ${title.trim().take(120)}")
            appendLine("Content:\n${body.trim().ifBlank { title.trim() }.take(3500)}")
        }
        val startMs = System.currentTimeMillis()
        var promptTokens = 0
        var outputTokens = 0
        var totalTokens = 0
        val (jsonRaw, usedModel) = try {
            withTimeout(25_000L) {
                val buffer = StringBuilder()
                primaryMemoryOrganizerModel.generateContentStream(prompt).collect { chunk ->
                    chunk.usageMetadata?.let { meta ->
                        val p = meta.promptTokenCount ?: 0
                        val o = meta.candidatesTokenCount ?: 0
                        val t = meta.totalTokenCount ?: 0
                        if (p > 0) promptTokens = p
                        if (o > 0) outputTokens = o
                        if (t > 0) totalTokens = t
                    }
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString() to EMBEDDING_ANALYSIS_PRIMARY_MODEL
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary memory organizer timed out; falling back", e)
            withTimeout(30_000L) {
                val buffer = StringBuilder()
                fallbackMemoryOrganizerModel.generateContentStream(prompt).collect { chunk ->
                    chunk.usageMetadata?.let { meta ->
                        val p = meta.promptTokenCount ?: 0
                        val o = meta.candidatesTokenCount ?: 0
                        val t = meta.totalTokenCount ?: 0
                        if (p > 0) promptTokens = p
                        if (o > 0) outputTokens = o
                        if (t > 0) totalTokens = t
                    }
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString() to FALLBACK_MODEL
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary memory organizer hit transient error; falling back", e)
            withTimeout(30_000L) {
                val buffer = StringBuilder()
                fallbackMemoryOrganizerModel.generateContentStream(prompt).collect { chunk ->
                    chunk.usageMetadata?.let { meta ->
                        val p = meta.promptTokenCount ?: 0
                        val o = meta.candidatesTokenCount ?: 0
                        val t = meta.totalTokenCount ?: 0
                        if (p > 0) promptTokens = p
                        if (o > 0) outputTokens = o
                        if (t > 0) totalTokens = t
                    }
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString() to FALLBACK_MODEL
            }
        }

        check(jsonRaw.isNotBlank()) { "Memory organizer returned empty output." }
        val json = JSONObject(jsonRaw)
        val suggestedTitle = json.optString("title", title).trim().ifBlank { title.trim().ifBlank { "Workspace Note" } }.take(120)
        val suggestedKind = MemoryKind.fromKey(json.optString("kind", currentKind)).key
        val suggestedCategory = json.optString("category", "WORKSPACE").trim().ifBlank { "WORKSPACE" }.uppercase().take(60)
        val rawHub = json.optString("hub", "topic").trim().lowercase()
        val suggestedHub = if (rawHub in setOf("topic", "profile", "actions", "artifacts", "meetings")) rawHub else "topic"
        val tagsArr = json.optJSONArray("tags")
        val parsedTags = buildList {
            if (tagsArr != null) {
                for (i in 0 until tagsArr.length()) {
                    val raw = tagsArr.optString(i).trim()
                    if (raw.isNotEmpty()) {
                        add(if (raw.startsWith("#")) raw.lowercase() else "#${raw.lowercase().replace(' ', '-')}")
                    }
                }
            }
        }.distinct().take(5).joinToString(" ").ifBlank { "#dua-space #$suggestedKind" }
        val recommendPin = json.optBoolean("recommendPinContext", suggestedKind == MemoryKind.CONTEXT.key)
        val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val (pTok, oTok, tTok) = resolveTokenCounts(
            rawPrompt = promptTokens,
            rawOutput = outputTokens,
            rawTotal = totalTokens,
            promptText = prompt,
            outputText = jsonRaw,
        )
        return MemoryOrganizationResult(
            title = suggestedTitle,
            kind = suggestedKind,
            category = suggestedCategory,
            hub = suggestedHub,
            tags = parsedTags,
            recommendPinContext = recommendPin,
            modelUsed = usedModel,
            executionMs = elapsedMs,
            promptTokens = pTok,
            outputTokens = oTok,
            totalTokens = tTok,
        )
    }

    private val taskExecutionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "summary" to Schema.string(
                    description = "Concise 1-2 sentence outcome summary (max 500 chars) explaining what was completed and ready for review",
                ),
                "deliverableTitle" to Schema.string(
                    description = "Clear editorial document or deliverable title (3 to 10 words)",
                ),
                "deliverableBody" to Schema.string(
                    description = "Complete, actionable deliverable content (plan, checklist, draft, spec, or findings) ready for user review, up to 1800 characters",
                ),
                "steps" to Schema.array(
                    items = Schema.string(),
                    description = "3 to 5 concise execution steps performed by the agent",
                ),
            ),
        )
    }

    private fun buildTaskExecutionModel(
        modelName: String,
        level: ThinkingLevel,
        systemPrompt: String?,
    ): GenerativeModel {
        val sysContent = systemPrompt?.takeIf { it.isNotBlank() }?.let { promptText ->
            content { text(promptText) }
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = taskExecutionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = sysContent,
        )
    }

    suspend fun executeTaskWithAgent(
        taskTitle: String,
        taskSummary: String,
        channelName: String,
        channelSubtitle: String = "",
        agentName: String = "",
        agentSystemPrompt: String = "",
        existingDeliverableTitle: String = "",
        existingDeliverableBody: String = "",
        userInstruction: String = "",
        groundedMemories: List<GroundedMemoryItem> = emptyList(),
        onStatus: (String) -> Unit = {},
    ): TaskExecutionResult {
        val effectiveAgent = agentName.trim().ifBlank { "Dua Workspace Agent" }
        val systemText = buildString {
            append("You are $effectiveAgent executing a workspace task inside Dua for channel #$channelName. ")
            if (channelSubtitle.isNotBlank()) {
                append("Channel context: ${channelSubtitle.trim()}. ")
            }
            if (agentSystemPrompt.isNotBlank()) {
                append(agentSystemPrompt.trim())
                append(" ")
            }
            append("Produce a concrete, high-signal deliverable grounded in workspace context. Never fabricate external file paths or fake execution claims.")
            if (groundedMemories.isNotEmpty()) {
                appendLine("\n\n[Dua Memory Space Grounding — ${groundedMemories.size} items]")
                groundedMemories.take(8).forEachIndexed { idx, entry ->
                    val mem = entry.item
                    appendLine("${idx + 1}. [${MemoryKind.fromKey(mem.kind).label} · ${entry.source.label}] ${mem.title.trim()}")
                    val bodySnippet = mem.body.trim().take(500)
                    if (bodySnippet.isNotBlank()) {
                        appendLine("   $bodySnippet")
                    }
                }
            }
        }

        val prompt = buildString {
            appendLine("Task Title: ${taskTitle.trim()}")
            if (taskSummary.isNotBlank()) {
                appendLine("Task Summary / Criteria: ${taskSummary.trim()}")
            }
            if (existingDeliverableTitle.isNotBlank() || existingDeliverableBody.isNotBlank()) {
                appendLine("Existing Deliverable:")
                if (existingDeliverableTitle.isNotBlank()) appendLine("Title: ${existingDeliverableTitle.trim()}")
                if (existingDeliverableBody.isNotBlank()) appendLine(existingDeliverableBody.trim().take(1500))
            }
            if (userInstruction.isNotBlank()) {
                appendLine("User Follow-up / Refinement Instruction:")
                appendLine(userInstruction.trim())
                appendLine("Update and improve the deliverable and summary to address this instruction.")
            } else {
                appendLine("Execute this task and produce a complete, review-ready deliverable.")
            }
        }

        val primary = buildTaskExecutionModel(PRIMARY_MODEL, ThinkingLevel.LOW, systemText)
        val fallback = buildTaskExecutionModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL, systemText)

        onStatus("$effectiveAgent reasoning on task...")
        val startMs = System.currentTimeMillis()
        var promptTokens = 0
        var outputTokens = 0
        var totalTokens = 0

        val (jsonRaw, usedModel) = runWithFallback(
            primary = primary,
            fallback = fallback,
            onFailover = {
                onStatus("Switching to fast fallback ($FALLBACK_MODEL)...")
            },
        ) { model, chosenModel ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.usageMetadata?.let { meta ->
                    val p = meta.promptTokenCount ?: 0
                    val o = meta.candidatesTokenCount ?: 0
                    val t = meta.totalTokenCount ?: 0
                    if (p > 0) promptTokens = p
                    if (o > 0) outputTokens = o
                    if (t > 0) totalTokens = t
                }
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                }
            }
            onStatus("Finalizing deliverable...")
            buffer.toString() to chosenModel
        }

        check(jsonRaw.isNotBlank()) { "Agent returned an empty task result." }
        val json = JSONObject(jsonRaw)
        val updatedSummary = json.optString("summary", taskSummary)
            .trim()
            .ifBlank { "Completed by $effectiveAgent — ready for review." }
            .take(580)
        val deliverableTitle = json.optString("deliverableTitle", "")
            .trim()
            .ifBlank { "${taskTitle.trim().take(80)} Deliverable" }
            .take(150)
        val deliverableBody = json.optString("deliverableBody", "")
            .trim()
            .ifBlank { updatedSummary }
            .take(1950)
        val stepsArr = json.optJSONArray("steps")
        val parsedSteps = buildList {
            if (stepsArr != null) {
                for (i in 0 until stepsArr.length()) {
                    val step = stepsArr.optString(i).trim()
                    if (step.isNotEmpty()) add(step.take(140))
                }
            }
        }.ifEmpty {
            listOf(
                "Analyzed task requirements for #$channelName",
                "Synthesized deliverable with $effectiveAgent",
                "Prepared deliverable for review",
            )
        }

        val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val (pTok, oTok, tTok) = resolveTokenCounts(
            rawPrompt = promptTokens,
            rawOutput = outputTokens,
            rawTotal = totalTokens,
            promptText = systemText + prompt,
            outputText = jsonRaw,
        )
        val elapsedSec = String.format("%.1fs", elapsedMs / 1000.0)
        val meta = "$effectiveAgent · $usedModel · $elapsedSec".take(80)

        return TaskExecutionResult(
            updatedSummary = updatedSummary,
            deliverableTitle = deliverableTitle,
            deliverableMeta = meta,
            deliverableBody = deliverableBody,
            executionSteps = parsedSteps,
            modelUsed = usedModel,
            executionMs = elapsedMs,
            promptTokens = pTok,
            outputTokens = oTok,
            totalTokens = tTok,
        )
    }

    private val memoryExtractionSchema by lazy {
        Schema.obj(
            properties = mapOf(
                "candidates" to Schema.array(
                    items = Schema.obj(
                        properties = mapOf(
                            "title" to Schema.string(
                                description = "Clear, concise memory title (3 to 9 words)",
                            ),
                            "kind" to Schema.enumeration(
                                values = listOf("snippet", "context", "knowledge"),
                                description = "snippet for reusable commands/code/templates, context for standing preferences/project rules, knowledge for durable decisions/facts",
                            ),
                            "category" to Schema.enumeration(
                                values = listOf(
                                    "ENGINEERING",
                                    "DESIGN SYSTEM",
                                    "PROMPTING",
                                    "ARCHITECTURE",
                                    "PRODUCT",
                                    "RESEARCH",
                                    "MEETINGS",
                                    "WORKSPACE",
                                ),
                                description = "Primary Memory Space category",
                            ),
                            "hub" to Schema.enumeration(
                                values = listOf("topic", "profile", "actions", "artifacts", "meetings"),
                                description = "Target Memory hub",
                            ),
                            "body" to Schema.string(
                                description = "Self-contained memory body (1 to 4 sentences or concise snippet) that remains useful outside this chat thread",
                            ),
                            "tags" to Schema.array(
                                items = Schema.string(),
                                description = "2 to 4 lowercase #hashtags",
                            ),
                            "recommendPinContext" to Schema.boolean(
                                description = "True if this is a standing preference, guideline, or architecture rule useful in future chats",
                            ),
                            "rationale" to Schema.string(
                                description = "One short phrase explaining why this memory is worth saving",
                            ),
                        ),
                    ),
                    description = "2 to 5 high-signal, non-duplicate memory items worth keeping from this conversation",
                ),
            ),
        )
    }

    private fun buildMemoryExtractionModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = memoryExtractionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    suspend fun extractMemoriesFromConversation(
        channelName: String,
        recentMessages: List<ChatMessage>,
        existingMemories: List<MemoryItem> = emptyList(),
    ): MemoryExtractionResult {
        val transcript = recentMessages
            .filter { it.content.isNotBlank() }
            .takeLast(16)
            .joinToString("\n\n") { msg ->
                val speaker = if (msg.role == "assistant") "Dua" else "User"
                "[$speaker]: ${msg.content.trim().take(1200)}"
            }
        check(transcript.isNotBlank()) { "No conversation messages to extract memories from." }

        val existingTitles = existingMemories
            .take(40)
            .mapNotNull { it.title.trim().takeIf { t -> t.isNotBlank() } }

        val prompt = buildString {
            appendLine("Extract 2 to 5 durable, high-signal Memory Space items from this #$channelName conversation.")
            appendLine("Focus on standing user preferences, technical decisions, reusable snippets/templates, key project facts, and clear next actions.")
            appendLine("Skip trivial greetings, transient debugging noise, or items already captured.")
            if (existingTitles.isNotEmpty()) {
                appendLine("\nAlready saved in Memory Space (avoid duplicating these titles/topics):")
                existingTitles.forEach { appendLine("- $it") }
            }
            appendLine("\nConversation transcript:\n$transcript")
        }

        val primary = buildMemoryExtractionModel(EMBEDDING_ANALYSIS_PRIMARY_MODEL, ThinkingLevel.LOW)
        val fallback = buildMemoryExtractionModel(FALLBACK_MODEL, ThinkingLevel.MINIMAL)

        val startMs = System.currentTimeMillis()
        var promptTokens = 0
        var outputTokens = 0
        var totalTokens = 0

        val (jsonRaw, usedModel) = runWithFallback(
            primary = primary,
            fallback = fallback,
        ) { model, chosenModel ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                chunk.usageMetadata?.let { meta ->
                    val p = meta.promptTokenCount ?: 0
                    val o = meta.candidatesTokenCount ?: 0
                    val t = meta.totalTokenCount ?: 0
                    if (p > 0) promptTokens = p
                    if (o > 0) outputTokens = o
                    if (t > 0) totalTokens = t
                }
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to chosenModel
        }

        check(jsonRaw.isNotBlank()) { "Memory extraction returned empty output." }
        val json = JSONObject(jsonRaw)
        val arr = json.optJSONArray("candidates")
        val existingLower = existingTitles.map { it.lowercase() }.toSet()
        val parsed = buildList {
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val candTitle = obj.optString("title", "").trim().take(120)
                    val candBody = obj.optString("body", "").trim().take(2000)
                    if (candTitle.isBlank() || candBody.isBlank()) continue
                    if (candTitle.lowercase() in existingLower) continue
                    val candKind = MemoryKind.fromKey(obj.optString("kind", "knowledge")).key
                    val candCategory = obj.optString("category", "WORKSPACE").trim().ifBlank { "WORKSPACE" }.uppercase().take(60)
                    val rawHub = obj.optString("hub", "topic").trim().lowercase()
                    val candHub = if (rawHub in setOf("topic", "profile", "actions", "artifacts", "meetings")) rawHub else "topic"
                    val tagsArr = obj.optJSONArray("tags")
                    val candTags = buildList {
                        if (tagsArr != null) {
                            for (tIdx in 0 until tagsArr.length()) {
                                val raw = tagsArr.optString(tIdx).trim()
                                if (raw.isNotEmpty()) {
                                    add(if (raw.startsWith("#")) raw.lowercase() else "#${raw.lowercase().replace(' ', '-')}")
                                }
                            }
                        }
                    }.distinct().take(4).joinToString(" ").ifBlank { "#${channelName.lowercase().replace(' ', '-')} #$candKind" }
                    val pin = obj.optBoolean("recommendPinContext", candKind == MemoryKind.CONTEXT.key)
                    val rationale = obj.optString("rationale", "Captured from #$channelName").trim().take(140)
                    add(
                        ExtractedMemoryCandidate(
                            id = "cand_${i}_${candTitle.hashCode()}",
                            title = candTitle,
                            kind = candKind,
                            category = candCategory,
                            hub = candHub,
                            body = candBody,
                            tags = candTags,
                            recommendPinContext = pin,
                            rationale = rationale,
                        )
                    )
                }
            }
        }.take(6)

        val elapsedMs = (System.currentTimeMillis() - startMs).coerceAtLeast(1L)
        val (pTok, oTok, tTok) = resolveTokenCounts(
            rawPrompt = promptTokens,
            rawOutput = outputTokens,
            rawTotal = totalTokens,
            promptText = prompt,
            outputText = jsonRaw,
        )
        return MemoryExtractionResult(
            candidates = parsed,
            modelUsed = usedModel,
            executionMs = elapsedMs,
            promptTokens = pTok,
            outputTokens = oTok,
            totalTokens = tTok,
        )
    }
}
