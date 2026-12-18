package com.example.ai

import com.example.data.DocumentEmbedding
import com.example.data.MemoryItem
import com.example.data.MemoryKind

enum class MemoryGroundSource(val label: String) {
    ATTACHED("Attached"),
    PINNED("Pinned"),
    AUTO_RETRIEVED("Auto"),
}

data class GroundedMemoryItem(
    val item: MemoryItem,
    val source: MemoryGroundSource,
    val score: Int,
    val reason: String,
)

data class MemoryRecallResult(
    val selectedMemories: List<MemoryItem>,
    val attachedCount: Int,
    val pinnedCount: Int,
    val autoMatchedMemories: List<MemoryItem>,
    val groundedItems: List<GroundedMemoryItem> = emptyList(),
)

private data class ScoredCandidate(
    val item: MemoryItem,
    val score: Int,
    val reason: String,
)

object MemoryRelevanceScorer {

    private val STOP_WORDS = setOf(
        "am", "an", "as", "at", "be", "by", "do", "go", "he", "if", "in", "is", "it",
        "me", "my", "no", "of", "on", "or", "so", "to", "up", "us", "we",
        "all", "any", "are", "but", "can", "did", "for", "get", "got", "had", "has",
        "her", "his", "how", "its", "let", "may", "not", "now", "one", "our", "out",
        "own", "put", "see", "set", "she", "the", "too", "two", "use", "was", "way",
        "who", "why", "yes", "yet", "you",
        "and", "with", "that", "this", "what", "when", "where", "which", "from",
        "into", "about", "your", "have", "will", "would", "could", "should",
        "there", "their", "them", "then", "than", "some", "more", "make", "like",
        "just", "please", "help", "dua", "chat", "message", "using", "need", "want",
        "tell", "give", "show", "whats", "what's", "still", "recent", "recently",
        "check", "also", "been", "being", "does", "done", "each", "here", "much",
    )

    private val TOKEN_SPLIT_REGEX = Regex("[^a-z0-9_#-]+")

    fun selectRelevantMemories(
        userPrompt: String,
        channelName: String,
        allMemories: List<MemoryItem>,
        attachedIds: Set<String>,
        embeddings: List<DocumentEmbedding> = emptyList(),
        maxItems: Int = 8,
        channelSubtitle: String = "",
        autoGroundingEnabled: Boolean = true,
        nowMillis: Long = System.currentTimeMillis(),
    ): MemoryRecallResult {
        if (allMemories.isEmpty() || maxItems <= 0) {
            return MemoryRecallResult(
                selectedMemories = emptyList(),
                attachedCount = 0,
                pinnedCount = 0,
                autoMatchedMemories = emptyList(),
                groundedItems = emptyList(),
            )
        }

        val attached = allMemories.filter { it.id in attachedIds }
        val pinned = allMemories.filter { it.pinnedContext && it.id !in attachedIds }

        val promptTokens = tokenize(userPrompt)
        val channelTokens = tokenize("$channelName $channelSubtitle")
        val promptLower = userPrompt.trim().lowercase()
        val embeddingByRefId = embeddings
            .filter { it.includedInGraph && it.sourceRefId.isNotBlank() }
            .associateBy { it.sourceRefId }

        val remainingSlots = (maxItems - attached.size - pinned.size).coerceAtLeast(0)
        val scoredAuto = if (autoGroundingEnabled && remainingSlots > 0 && (promptTokens.isNotEmpty() || channelTokens.isNotEmpty())) {
            allMemories
                .asSequence()
                .filter { it.id !in attachedIds && !it.pinnedContext }
                .mapNotNull { item ->
                    val emb = embeddingByRefId[item.id]
                    scoreMemory(
                        item = item,
                        channelName = channelName,
                        promptLower = promptLower,
                        promptTokens = promptTokens,
                        channelTokens = channelTokens,
                        embedding = emb,
                        nowMillis = nowMillis,
                    )
                }
                .sortedByDescending { it.score }
                .take(remainingSlots)
                .toList()
        } else {
            emptyList()
        }

        val attachedEntries = attached.map {
            GroundedMemoryItem(
                item = it,
                source = MemoryGroundSource.ATTACHED,
                score = 100,
                reason = "Attached to prompt",
            )
        }
        val pinnedEntries = pinned.map {
            GroundedMemoryItem(
                item = it,
                source = MemoryGroundSource.PINNED,
                score = 90,
                reason = "Pinned workspace context",
            )
        }
        val autoEntries = scoredAuto.map {
            GroundedMemoryItem(
                item = it.item,
                source = MemoryGroundSource.AUTO_RETRIEVED,
                score = it.score,
                reason = it.reason,
            )
        }

        val combinedEntries = (attachedEntries + pinnedEntries + autoEntries)
            .distinctBy { it.item.id }
            .take(maxItems)

        val combinedMemories = combinedEntries.map { it.item }
        val finalAutoMemories = combinedEntries
            .filter { it.source == MemoryGroundSource.AUTO_RETRIEVED }
            .map { it.item }

        return MemoryRecallResult(
            selectedMemories = combinedMemories,
            attachedCount = combinedEntries.count { it.source == MemoryGroundSource.ATTACHED },
            pinnedCount = combinedEntries.count { it.source == MemoryGroundSource.PINNED },
            autoMatchedMemories = finalAutoMemories,
            groundedItems = combinedEntries,
        )
    }

    internal fun tokenize(text: String): Set<String> =
        text.lowercase()
            .split(TOKEN_SPLIT_REGEX)
            .asSequence()
            .map { it.trim('#', '-', '_') }
            .filter { it.length >= 2 && it !in STOP_WORDS && !it.all(Char::isDigit) }
            .toSet()

    private fun scoreMemory(
        item: MemoryItem,
        channelName: String,
        promptLower: String,
        promptTokens: Set<String>,
        channelTokens: Set<String>,
        embedding: DocumentEmbedding?,
        nowMillis: Long,
    ): ScoredCandidate? {
        val titleLower = item.title.lowercase()
        val tagsLower = item.tags.lowercase()
        val categoryLower = item.category.lowercase()
        val bodyLower = item.body.lowercase()
        val channelLower = channelName.lowercase()
        val embTagsLower = embedding?.semanticTags.orEmpty().lowercase()
        val embChunksLower = embedding?.chunkSummaries.orEmpty().lowercase()
        val embClusterLower = embedding?.clusterCategory.orEmpty().lowercase()

        val titleTokenSet = tokenize(item.title)
        val tagTokenSet = tokenize("${item.tags} ${item.category}")
        val bodyTokenSet = tokenize(item.body)
        val embTokenSet = tokenize("$embTagsLower $embChunksLower $embClusterLower")

        var promptHits = 0
        var channelHits = 0
        var score = 0
        val matchedTerms = linkedSetOf<String>()
        var graphBoosted = false

        // Exact title phrase inside prompt is a very strong signal
        if (titleLower.length >= 4 && promptLower.contains(titleLower)) {
            score += 14
            matchedTerms += item.title.trim().take(24)
            promptHits++
        }

        for (token in promptTokens) {
            val allowSubstring = token.length >= 4
            var matchedToken = false
            if (token in titleTokenSet) {
                score += 8
                matchedToken = true
            } else if (allowSubstring && titleLower.contains(token)) {
                score += 5
                matchedToken = true
            }

            if (token in tagTokenSet) {
                score += 6
                matchedToken = true
            } else if (allowSubstring && (tagsLower.contains(token) || categoryLower.contains(token))) {
                score += 4
                matchedToken = true
            }

            if (token in bodyTokenSet) {
                score += 3
                matchedToken = true
            } else if (allowSubstring && bodyLower.contains(token)) {
                score += 2
                matchedToken = true
            }

            if (token in embTokenSet || (allowSubstring && (embTagsLower.contains(token) || embChunksLower.contains(token)))) {
                score += 4
                matchedToken = true
                graphBoosted = true
            }

            if (matchedToken) {
                promptHits++
                matchedTerms += token
            }
        }

        for (token in channelTokens) {
            var matchedChannel = false
            if (token in titleTokenSet || token in tagTokenSet || token in embTokenSet) {
                score += 3
                matchedChannel = true
            } else if (token in bodyTokenSet) {
                score += 1
                matchedChannel = true
            }
            if (matchedChannel) {
                channelHits++
            }
        }

        val matchesSourceChannel = item.sourceChannel.isNotBlank() &&
            channelLower != "everything" &&
            item.sourceChannel.equals(channelName, ignoreCase = true)

        if (matchesSourceChannel) {
            score += 5
        }

        // Require at least one prompt match, or strong channel association in sub-channels
        if (promptHits == 0 && !matchesSourceChannel && channelHits < 2) {
            return null
        }

        if (score <= 0) return null

        // Kind weighting: context rules > snippets/knowledge
        score += when (MemoryKind.fromKey(item.kind)) {
            MemoryKind.CONTEXT -> 2
            MemoryKind.SNIPPET -> 1
            MemoryKind.KNOWLEDGE -> 1
        }

        // Recency boost
        val updatedAtMillis = item.updatedAt?.toDate()?.time ?: item.createdAt?.toDate()?.time
        if (updatedAtMillis != null && nowMillis >= updatedAtMillis) {
            val ageHours = (nowMillis - updatedAtMillis) / 3_600_000L
            when {
                ageHours <= 24 -> score += 3
                ageHours <= 168 -> score += 2
                ageHours <= 720 -> score += 1
            }
        }

        val reason = buildString {
            when {
                matchedTerms.isNotEmpty() -> {
                    append("Matched: ")
                    append(matchedTerms.take(3).joinToString(", "))
                }
                matchesSourceChannel -> append("Channel #$channelName")
                else -> append("Relevant to #$channelName")
            }
            if (graphBoosted) {
                append(" · Graph")
            }
        }

        return ScoredCandidate(
            item = item,
            score = score,
            reason = reason,
        )
    }
}
