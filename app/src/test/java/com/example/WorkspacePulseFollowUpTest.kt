package com.example

import com.example.data.ChatMessage
import com.example.data.MemoryItem
import com.example.data.TaskStatus
import com.example.data.WorkspaceTask
import com.example.ui.screens.buildChatFollowUpPrompts
import com.example.ui.screens.buildHomeSmartPrompts
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspacePulseFollowUpTest {

    @Test
    fun `home smart prompts prioritize ready for review task channel and pinned memory`() {
        val reviewTask = WorkspaceTask(
            id = "t1",
            title = "Q4 Mobile Launch Brief",
            status = TaskStatus.READY_FOR_REVIEW.key,
        )
        val pinnedMemory = MemoryItem(
            id = "m1",
            title = "Design System Tokens",
            pinnedContext = true,
        )

        val prompts = buildHomeSmartPrompts(
            activeChannelName = "dua-gen-ai",
            pulseTasks = listOf(reviewTask),
            memories = listOf(pinnedMemory),
        )

        assertEquals(3, prompts.size)
        assertTrue(prompts[0].startsWith("Review \""))
        assertTrue(!prompts[0].contains(" \" "))
        assertTrue(prompts.any { it.contains("#dua-gen-ai") })
        assertTrue(prompts.any { it.contains("Design System") })
    }

    @Test
    fun `chat follow up prompts adapt to code blocks lists and long replies`() {
        val msg = ChatMessage(
            id = "msg_1",
            role = "assistant",
            content = buildString {
                appendLine("Here is the recommended setup:")
                appendLine("1. Configure Firestore rules")
                appendLine("2. Compare Option A vs Option B")
                appendLine("```kotlin\nval x = 1\n```")
                append("x".repeat(450))
            },
        )

        val prompts = buildChatFollowUpPrompts(message = msg, channelName = "dua-adk")

        assertEquals(3, prompts.size)
        assertEquals("Explain edge cases and add unit tests", prompts[0])
        assertEquals("Turn these into prioritized action items", prompts[1])
        assertEquals("Recommend the best option with trade-offs", prompts[2])
    }
}
