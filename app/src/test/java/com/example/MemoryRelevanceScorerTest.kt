package com.example

import com.example.ai.MemoryRelevanceScorer
import com.example.data.DocumentEmbedding
import com.example.data.MemoryItem
import com.example.data.MemoryKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MemoryRelevanceScorerTest {

    @Test
    fun `selects attached pinned and top matching memories without duplicates`() {
        val attached = MemoryItem(
            id = "m_attached",
            title = "Release Notes Template",
            kind = MemoryKind.SNIPPET.key,
            body = "Summarize commits by component.",
        )
        val pinned = MemoryItem(
            id = "m_pinned",
            title = "Brand Tone",
            kind = MemoryKind.CONTEXT.key,
            pinnedContext = true,
            body = "Warm editorial tone.",
        )
        val relevant = MemoryItem(
            id = "m_relevant",
            title = "Firestore Rules Checklist",
            kind = MemoryKind.KNOWLEDGE.key,
            tags = "firestore, security, auth",
            body = "Always enforce request.auth.uid == userId.",
        )
        val unrelated = MemoryItem(
            id = "m_unrelated",
            title = "Grocery List",
            kind = MemoryKind.SNIPPET.key,
            body = "Coffee beans and oat milk.",
        )

        val result = MemoryRelevanceScorer.selectRelevantMemories(
            userPrompt = "Review our Firestore security rules before deploying",
            channelName = "dua-gen-ai",
            allMemories = listOf(unrelated, relevant, pinned, attached),
            attachedIds = setOf("m_attached"),
            embeddings = listOf(
                DocumentEmbedding(
                    id = "emb_1",
                    sourceRefId = "m_relevant",
                    semanticTags = "firestore, rules",
                    includedInGraph = true,
                )
            ),
            maxItems = 8,
        )

        assertEquals(1, result.attachedCount)
        assertEquals(1, result.pinnedCount)
        assertEquals(listOf("m_relevant"), result.autoMatchedMemories.map { it.id })
        assertEquals(listOf("m_attached", "m_pinned", "m_relevant"), result.selectedMemories.map { it.id })
        assertTrue(result.selectedMemories.none { it.id == "m_unrelated" })
        val autoEntry = result.groundedItems.first { it.item.id == "m_relevant" }
        assertEquals(com.example.ai.MemoryGroundSource.AUTO_RETRIEVED, autoEntry.source)
        assertTrue(autoEntry.reason.contains("Graph"))
    }

    @Test
    fun `respects autoGroundingEnabled false while keeping pinned and attached items`() {
        val attached = MemoryItem(id = "a1", title = "Attached Spec", body = "Details")
        val pinned = MemoryItem(id = "p1", title = "Pinned Rule", pinnedContext = true, body = "Keep concise")
        val autoCandidate = MemoryItem(id = "r1", title = "Q4 Planning Roadmap", tags = "q4, ai", body = "Milestones")

        val result = MemoryRelevanceScorer.selectRelevantMemories(
            userPrompt = "Summarize Q4 AI roadmap milestones",
            channelName = "Everything",
            allMemories = listOf(attached, pinned, autoCandidate),
            attachedIds = setOf("a1"),
            autoGroundingEnabled = false,
            maxItems = 8,
        )

        assertEquals(listOf("a1", "p1"), result.selectedMemories.map { it.id })
        assertTrue(result.autoMatchedMemories.isEmpty())
    }

    @Test
    fun `matches two-char domain tokens exact title phrase and channel subtitle`() {
        val exactMatch = MemoryItem(
            id = "m_q4",
            title = "Q4 Launch Plan",
            kind = MemoryKind.CONTEXT.key,
            tags = "ai, ui",
            body = "Release checklist for Q4 mobile AI rollout.",
        )
        val channelMatch = MemoryItem(
            id = "m_channel",
            title = "Weekly Sync Notes",
            sourceChannel = "Growth",
            body = "Notes from sync.",
        )
        val noise = MemoryItem(
            id = "m_noise",
            title = "Sourdough Starter",
            body = "Feed flour and water daily.",
        )

        val result = MemoryRelevanceScorer.selectRelevantMemories(
            userPrompt = "Check the Q4 Launch Plan for our AI UI",
            channelName = "Growth",
            channelSubtitle = "Q4 user acquisition and launch readiness",
            allMemories = listOf(noise, channelMatch, exactMatch),
            attachedIds = emptySet(),
            maxItems = 2,
        )

        assertEquals(2, result.selectedMemories.size)
        assertEquals("m_q4", result.selectedMemories.first().id)
        assertTrue(result.selectedMemories.none { it.id == "m_noise" })
    }
}
