package com.example.ai

import android.util.Log
import com.example.data.model.AssistantChatMessage
import com.example.data.model.IntelligenceMessage
import com.example.data.model.OpportunityItem
import com.example.data.model.SmartReminder
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

data class AiOpportunityExtraction(
    val isOpportunity: Boolean,
    val title: String?,
    val organization: String?,
    val opportunityType: String?,
    val deadlineIso: String?,
    val eligibility: String?,
    val applicationLink: String?
)

data class AiMessageAnalysis(
    val category: String,
    val importance: String,
    val urgency: String,
    val containsTask: Boolean,
    val extractedTasks: List<String>,
    val deadlineIso: String?,
    val deadlineType: String,
    val requiresReminder: Boolean,
    val summary: String,
    val confidence: Double,
    val opportunity: AiOpportunityExtraction?
)

class EyraAiEngine {

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "category" to Schema.enumeration(
                listOf("academic", "professional", "personal", "financial", "opportunity", "urgent", "general", "spam"),
                description = "Primary communication category"
            ),
            "importance" to Schema.enumeration(listOf("high", "medium", "low")),
            "urgency" to Schema.enumeration(listOf("high", "medium", "low")),
            "contains_task" to Schema.boolean(),
            "tasks" to Schema.array(
                items = Schema.string(),
                description = "Concrete actionable tasks requested or implied (empty if none)"
            ),
            "deadline_iso" to Schema.string(
                description = "ISO-8601 local or UTC date-time string extracted strictly from message content, or null if unavailable",
                nullable = true
            ),
            "deadline_type" to Schema.enumeration(
                listOf("explicit", "suggested", "hypothetical", "historical", "uncertain", "none"),
                description = "Distinguish explicit deadlines from suggested, hypothetical, historical, or uncertain dates"
            ),
            "requires_reminder" to Schema.boolean(),
            "summary" to Schema.string(description = "Concise 1-sentence executive summary"),
            "confidence" to Schema.double(description = "Confidence score between 0.0 and 1.0"),
            "is_opportunity" to Schema.boolean(),
            "opportunity_title" to Schema.string(nullable = true),
            "opportunity_org" to Schema.string(nullable = true),
            "opportunity_type" to Schema.enumeration(
                listOf("hackathon", "internship", "scholarship", "job", "competition", "workshop", "event", "business"),
                description = "Type of opportunity if is_opportunity is true"
            ),
            "opportunity_eligibility" to Schema.string(nullable = true),
            "opportunity_link" to Schema.string(nullable = true)
        ),
        optionalProperties = listOf(
            "deadline_iso",
            "opportunity_title",
            "opportunity_org",
            "opportunity_type",
            "opportunity_eligibility",
            "opportunity_link"
        )
    )

    private val structuredAnalyzerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = analysisSchema
                temperature = 0.2f
            },
            systemInstruction = content {
                text(
                    "You are EYRA, a precision Executive Intelligence Engine. Analyze incoming communication messages. " +
                        "Extract ONLY information explicitly present or clearly implied. Never fabricate dates, links, or eligibility. " +
                        "Carefully distinguish explicit deadlines from suggested, hypothetical, historical, or uncertain dates. " +
                        "If a notification preview is hidden or incomplete, set confidence low and deadline_type to none."
                )
            }
        )
    }

    private val assistantModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.35f
            },
            systemInstruction = content {
                text(
                    "You are EYRA (Executive Intelligence and Reminder Assistant), a personal digital secretary. " +
                        "Answer strictly using the provided user context (messages, reminders, opportunities). " +
                        "Never fabricate messages, people, or deadlines. Cite message IDs in brackets like [MSG:id] when referencing specific items. " +
                        "Keep responses structured, crisp, and actionable. Respond in the requested language (English or Hindi)."
                )
            }
        )
    }

    suspend fun analyzeMessage(
        messageContent: String,
        sender: String,
        source: String,
        receivedAtIso: String,
        currentIsoTime: String
    ): Result<AiMessageAnalysis> {
        return try {
            val prompt = buildString {
                appendLine("Current reference timestamp: $currentIsoTime")
                appendLine("Source platform: $source")
                appendLine("Sender: $sender")
                appendLine("Message received at: $receivedAtIso")
                appendLine("Message content:")
                appendLine(messageContent)
            }
            val response = withTimeout(60_000L) {
                structuredAnalyzerModel.generateContent(prompt)
            }
            val jsonString = response.text ?: throw IllegalStateException("AI returned empty response.")
            val json = JSONObject(jsonString)

            val tasksArr = json.optJSONArray("tasks")
            val tasks = if (tasksArr != null) {
                (0 until tasksArr.length()).mapNotNull { idx ->
                    tasksArr.optString(idx).takeIf { it.isNotBlank() }
                }.take(10)
            } else emptyList()

            val isOpp = json.optBoolean("is_opportunity", false)
            val oppTitle = json.optString("opportunity_title").takeIf { it.isNotBlank() && it != "null" }
            val oppOrg = json.optString("opportunity_org").takeIf { it.isNotBlank() && it != "null" }

            val opp = if (isOpp && oppTitle != null) {
                AiOpportunityExtraction(
                    isOpportunity = true,
                    title = oppTitle,
                    organization = oppOrg ?: sender,
                    opportunityType = json.optString("opportunity_type", "event").takeIf { it.isNotBlank() },
                    deadlineIso = json.optString("deadline_iso").takeIf { it.isNotBlank() && it != "null" },
                    eligibility = json.optString("opportunity_eligibility").takeIf { it.isNotBlank() && it != "null" },
                    applicationLink = json.optString("opportunity_link").takeIf { it.isNotBlank() && it != "null" }
                )
            } else null

            val deadlineIso = json.optString("deadline_iso").takeIf { it.isNotBlank() && it != "null" }

            Result.success(
                AiMessageAnalysis(
                    category = json.optString("category", "general"),
                    importance = json.optString("importance", "medium"),
                    urgency = json.optString("urgency", "low"),
                    containsTask = json.optBoolean("contains_task", tasks.isNotEmpty()),
                    extractedTasks = tasks,
                    deadlineIso = deadlineIso,
                    deadlineType = json.optString("deadline_type", "none"),
                    requiresReminder = json.optBoolean("requires_reminder", false),
                    summary = json.optString("summary", "Message processed by EYRA."),
                    confidence = json.optDouble("confidence", 0.7).coerceIn(0.0, 1.0),
                    opportunity = opp
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI analysis timed out", e)
            Result.failure(IllegalStateException("AI analysis timed out after 60s. Please retry.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI message analysis failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateDailyBriefing(
        messages: List<IntelligenceMessage>,
        reminders: List<SmartReminder>,
        opportunities: List<OpportunityItem>,
        language: String
    ): Result<String> {
        return try {
            val contextBlock = buildContextSnapshot(messages, reminders, opportunities)
            val langInstruction = if (language == "hi") "Write the briefing in natural Hindi (Devanagari)." else "Write the briefing in crisp executive English."
            val prompt = """
                $langInstruction
                Produce a concise 3-4 bullet executive daily briefing based ONLY on the user's real records below.
                Highlight urgent/high-importance messages, pending tasks/deadlines, and top opportunities.
                If there are no records yet, state clearly that the inbox is quiet and suggest enabling Notification Access or Demo Mode.

                $contextBlock
            """.trimIndent()

            val response = withTimeout(60_000L) {
                assistantModel.generateContent(prompt)
            }
            val text = response.text?.trim()
            if (text.isNullOrBlank()) {
                Result.failure(IllegalStateException("AI returned an empty briefing."))
            } else {
                Result.success(text)
            }
        } catch (e: TimeoutCancellationException) {
            Result.failure(IllegalStateException("Briefing generation timed out.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Daily briefing failed", e)
            Result.failure(e)
        }
    }

    fun streamAssistantReply(
        query: String,
        history: List<AssistantChatMessage>,
        messages: List<IntelligenceMessage>,
        reminders: List<SmartReminder>,
        opportunities: List<OpportunityItem>,
        language: String
    ): Flow<String> = flow {
        val contextBlock = buildContextSnapshot(messages, reminders, opportunities)
        val langNote = if (language == "hi") "Reply in Hindi (Devanagari)." else "Reply in English."
        val historyLines = history.takeLast(6).joinToString("\n") { "${it.role.uppercase()}: ${it.content}" }

        val fullPrompt = """
            $langNote
            USER CONTEXT (Do not fabricate anything outside these records):
            $contextBlock

            RECENT CONVERSATION:
            $historyLines

            CURRENT USER QUESTION:
            $query
        """.trimIndent()

        val accumulated = StringBuilder()
        withTimeout(60_000L) {
            assistantModel.generateContentStream(fullPrompt).collect { chunk ->
                val part = chunk.text.orEmpty()
                if (part.isNotEmpty()) {
                    accumulated.append(part)
                    emit(accumulated.toString())
                }
            }
        }
        if (accumulated.isBlank()) {
            throw IllegalStateException("EYRA AI returned an empty response.")
        }
    }

    private fun buildContextSnapshot(
        messages: List<IntelligenceMessage>,
        reminders: List<SmartReminder>,
        opportunities: List<OpportunityItem>
    ): String {
        val msgLines = messages.take(25).joinToString("\n") { m ->
            "- [MSG:${m.id}] (${m.source}, ${m.category}, imp=${m.importance}, urg=${m.urgency}) From ${m.sender} at ${m.receivedAtIso}: " +
                "${m.aiSummary ?: m.messageContent.take(140)} | Tasks: ${m.extractedTasks.joinToString("; ")} | Deadline: ${m.extractedDeadlineIso ?: "none"} (${m.deadlineType})"
        }.ifBlank { "(No stored messages)" }

        val remLines = reminders.take(20).joinToString("\n") { r ->
            "- [REM:${r.id}] (${r.status}, ${r.priority}, ${r.category}) ${r.title} due ${r.dueAtIso}"
        }.ifBlank { "(No reminders)" }

        val oppLines = opportunities.take(15).joinToString("\n") { o ->
            "- [OPP:${o.id}] (${o.opportunityType}, ${o.status}) ${o.title} by ${o.organization}, deadline=${o.deadlineIso ?: "unspecified"}"
        }.ifBlank { "(No opportunities)" }

        return "MESSAGES:\n$msgLines\n\nREMINDERS:\n$remLines\n\nOPPORTUNITIES:\n$oppLines"
    }

    companion object {
        private const val TAG = "EyraAiEngine"
    }
}
