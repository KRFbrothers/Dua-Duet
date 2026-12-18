package com.example.data

import org.json.JSONArray
import org.json.JSONObject

enum class WorkflowTriggerType(
    val key: String,
    val label: String,
    val shortBadge: String,
    val defaultConfig: String,
) {
    SCHEDULE(
        key = "schedule",
        label = "Schedule",
        shortBadge = "CRON",
        defaultConfig = "Every weekday at 09:00",
    ),
    CHANNEL_MESSAGE(
        key = "channel_message",
        label = "Channel Event",
        shortBadge = "EVENT",
        defaultConfig = "New message in #dua-gen-ai",
    ),
    MEMORY_ADDED(
        key = "memory_added",
        label = "Memory Added",
        shortBadge = "MEMORY",
        defaultConfig = "New insight in Next Actions",
    ),
    AGENT_HANDOFF(
        key = "agent_handoff",
        label = "Agent Handoff",
        shortBadge = "HANDOFF",
        defaultConfig = "Triggered when squad finishes",
    ),
    MANUAL(
        key = "manual",
        label = "Manual Run",
        shortBadge = "MANUAL",
        defaultConfig = "Run on demand from workspace",
    );

    companion object {
        val allowedKeys = entries.map { it.key }.toSet()

        fun fromKey(key: String): WorkflowTriggerType =
            entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) } ?: SCHEDULE
    }
}

enum class WorkflowStepType(
    val key: String,
    val label: String,
    val verb: String,
    val defaultTitle: String,
) {
    AGENT_PROMPT(
        key = "agent_prompt",
        label = "Agent Prompt",
        verb = "Analyze & draft",
        defaultTitle = "Run agent reasoning step",
    ),
    TEAM_HANDOFF(
        key = "team_handoff",
        label = "Team Handoff",
        verb = "Coordinate squad",
        defaultTitle = "Hand off to multi-agent team",
    ),
    CONDITION_GATE(
        key = "condition_gate",
        label = "Condition Gate",
        verb = "Filter & verify",
        defaultTitle = "Verify quality or criteria",
    ),
    CHANNEL_POST(
        key = "channel_post",
        label = "Post to Channel",
        verb = "Publish brief",
        defaultTitle = "Post summary into channel",
    ),
    MEMORY_SAVE(
        key = "memory_save",
        label = "Save to Memory",
        verb = "Store action",
        defaultTitle = "Save synthesized Next Action",
    ),
    ARTIFACT_CREATE(
        key = "artifact_create",
        label = "Create Artifact",
        verb = "Export doc",
        defaultTitle = "Generate Space artifact",
    );

    companion object {
        fun fromKey(key: String): WorkflowStepType =
            entries.firstOrNull { it.key.equals(key.trim(), ignoreCase = true) } ?: AGENT_PROMPT
    }
}

data class WorkflowStep(
    val id: String,
    val stepType: String = WorkflowStepType.AGENT_PROMPT.key,
    val title: String = "",
    val agentName: String = "Content Creator",
    val targetChannel: String = "Everything",
    val instruction: String = "",
)

data class WorkflowBlueprint(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: String,
    val triggerType: String,
    val triggerConfig: String,
    val steps: List<WorkflowStep>,
)

object WorkflowSerializer {
    fun encodeSteps(steps: List<WorkflowStep>): String {
        val arr = JSONArray()
        steps.take(10).forEachIndexed { idx, step ->
            val obj = JSONObject().apply {
                put("id", step.id.ifBlank { "step_${idx + 1}" })
                put("stepType", WorkflowStepType.fromKey(step.stepType).key)
                put("title", step.title.trim().take(100))
                put("agentName", step.agentName.trim().take(60))
                put("targetChannel", step.targetChannel.trim().take(60))
                put("instruction", step.instruction.trim().take(800))
            }
            arr.put(obj)
        }
        return arr.toString().take(11900)
    }

    fun decodeSteps(rule: AutomationRule): List<WorkflowStep> {
        val raw = rule.stepsJson.trim()
        if (raw.startsWith("[")) {
            val parsed = runCatching {
                val arr = JSONArray(raw)
                buildList {
                    for (i in 0 until arr.length()) {
                        val obj = arr.optJSONObject(i) ?: continue
                        add(
                            WorkflowStep(
                                id = obj.optString("id", "step_${i + 1}").ifBlank { "step_${i + 1}" },
                                stepType = WorkflowStepType.fromKey(obj.optString("stepType")).key,
                                title = obj.optString("title", "Step ${i + 1}"),
                                agentName = obj.optString("agentName", rule.agentName.ifBlank { "Dua Assistant" }),
                                targetChannel = obj.optString("targetChannel", "Everything"),
                                instruction = obj.optString("instruction", ""),
                            )
                        )
                    }
                }
            }.getOrNull().orEmpty()
            if (parsed.isNotEmpty()) return parsed.take(10)
        }

        // Legacy single-step fallback derived from existing rule metadata
        return listOf(
            WorkflowStep(
                id = "step_1",
                stepType = WorkflowStepType.AGENT_PROMPT.key,
                title = rule.title.ifBlank { "Execute automation" }.take(90),
                agentName = rule.agentName.ifBlank { "Dua Assistant" },
                targetChannel = "Everything",
                instruction = rule.schedule.ifBlank { "Run scheduled agent workflow and summarize findings." },
            )
        )
    }

    fun buildScheduleSummary(
        triggerType: String,
        triggerConfig: String,
        steps: List<WorkflowStep>,
    ): String {
        val trigger = WorkflowTriggerType.fromKey(triggerType)
        val cleanCfg = triggerConfig.trim().ifBlank { trigger.defaultConfig }
        val count = steps.size.coerceIn(1, 10)
        val leadAgent = steps.firstOrNull()?.agentName?.ifBlank { "Dua" } ?: "Dua"
        return "$cleanCfg · $count steps · $leadAgent".take(120)
    }
}

val BUILTIN_WORKFLOW_BLUEPRINTS: List<WorkflowBlueprint> = listOf(
    WorkflowBlueprint(
        id = "bp_morning_digest",
        title = "Morning Channel Digest",
        subtitle = "Summarize channel activity & save Next Actions",
        category = "work",
        triggerType = WorkflowTriggerType.SCHEDULE.key,
        triggerConfig = "Weekdays at 08:45",
        steps = listOf(
            WorkflowStep(
                id = "step_1",
                stepType = WorkflowStepType.AGENT_PROMPT.key,
                title = "Collect open sprint questions",
                agentName = "Content Creator",
                targetChannel = "dua-gen-ai",
                instruction = "Review recent #dua-gen-ai priorities using {{trigger.context}} and extract top blockers.",
            ),
            WorkflowStep(
                id = "step_2",
                stepType = WorkflowStepType.MEMORY_SAVE.key,
                title = "Save action items to Memory",
                agentName = "Dua Assistant",
                targetChannel = "Everything",
                instruction = "Convert {{prev.output}} into 3 prioritized Next Actions for today.",
            ),
            WorkflowStep(
                id = "step_3",
                stepType = WorkflowStepType.CHANNEL_POST.key,
                title = "Post brief in #Everything",
                agentName = "Content Creator",
                targetChannel = "Everything",
                instruction = "Publish a concise 4-bullet morning digest from {{prev.output}}.",
            ),
        ),
    ),
    WorkflowBlueprint(
        id = "bp_squad_review",
        title = "Launch Readiness Squad Flow",
        subtitle = "Condition gate -> Team handoff -> Artifact export",
        category = "work",
        triggerType = WorkflowTriggerType.CHANNEL_MESSAGE.key,
        triggerConfig = "Mention @launch in #dua-adk",
        steps = listOf(
            WorkflowStep(
                id = "step_1",
                stepType = WorkflowStepType.CONDITION_GATE.key,
                title = "Validate release checklist scope",
                agentName = "Visual Storyteller",
                targetChannel = "dua-adk",
                instruction = "Verify {{trigger.context}} covers UI polish, Firebase rules, and accessibility targets.",
            ),
            WorkflowStep(
                id = "step_2",
                stepType = WorkflowStepType.TEAM_HANDOFF.key,
                title = "Full-Stack Delivery Guild review",
                agentName = "Full-Stack Delivery Guild",
                targetChannel = "dua-gen-ai",
                instruction = "Assess {{prev.output}} across Android Compose UI, backend latency, and QA sign-off.",
            ),
            WorkflowStep(
                id = "step_3",
                stepType = WorkflowStepType.ARTIFACT_CREATE.key,
                title = "Export Launch Brief Artifact",
                agentName = "Product Launch War Room",
                targetChannel = "Everything",
                instruction = "Produce a structured Launch Readiness Report artifact from {{prev.output}}.",
            ),
        ),
    ),
    WorkflowBlueprint(
        id = "bp_creative_studio",
        title = "Editorial & Prompt Studio",
        subtitle = "Draft narrative -> Generate visual prompt -> Save doc",
        category = "my",
        triggerType = WorkflowTriggerType.MANUAL.key,
        triggerConfig = "On demand from Agents Hub",
        steps = listOf(
            WorkflowStep(
                id = "step_1",
                stepType = WorkflowStepType.AGENT_PROMPT.key,
                title = "Draft product story beats",
                agentName = "Content Creator",
                targetChannel = "duet",
                instruction = "Outline a 3-part narrative arc anchored in Dua Warm craft for {{trigger.context}}.",
            ),
            WorkflowStep(
                id = "step_2",
                stepType = WorkflowStepType.AGENT_PROMPT.key,
                title = "Craft editorial art direction",
                agentName = "Image Prompt Engineer",
                targetChannel = "duet",
                instruction = "Translate {{prev.output}} into warm terracotta, linen, and natural lighting visual prompts.",
            ),
            WorkflowStep(
                id = "step_3",
                stepType = WorkflowStepType.ARTIFACT_CREATE.key,
                title = "Save storyboard to Space",
                agentName = "Visual Storyteller",
                targetChannel = "duet",
                instruction = "Package {{prev.output}} as a clean campaign storyboard artifact.",
            ),
        ),
    ),
)
