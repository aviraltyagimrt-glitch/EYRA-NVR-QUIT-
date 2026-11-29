package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val language: String = "en",
    val themeMode: String = "dark",
    val aiAutoAnalyze: Boolean = true,
    val monitoringPaused: Boolean = false,
    val onboardingComplete: Boolean = false,
    val digestHour: Long = 8L,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "displayName" to displayName.take(80).ifBlank { "EYRA User" },
            "email" to email.take(120),
            "photoUrl" to photoUrl?.take(500),
            "language" to if (language in listOf("en", "hi")) language else "en",
            "themeMode" to if (themeMode in listOf("dark", "light", "system")) themeMode else "dark",
            "aiAutoAnalyze" to aiAutoAnalyze,
            "monitoringPaused" to monitoringPaused,
            "onboardingComplete" to onboardingComplete,
            "digestHour" to digestHour.coerceIn(0L, 23L),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }
}

@Keep
@IgnoreExtraProperties
data class ConnectedApp(
    @DocumentId val id: String = "",
    val userId: String = "",
    val appName: String = "",
    val packageName: String = "",
    val integrationMethod: String = "notification_listener",
    val status: String = "needs_permission",
    val enabled: Boolean = false,
    val lastSyncIso: String? = null,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "appName" to appName.take(60),
            "packageName" to packageName.take(120),
            "integrationMethod" to integrationMethod,
            "status" to status,
            "enabled" to enabled,
            "lastSyncIso" to lastSyncIso?.take(40),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }
}

@Keep
@IgnoreExtraProperties
data class IntelligenceMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val source: String = "other",
    val sender: String = "",
    val messageContent: String = "",
    val receivedAtIso: String = "",
    val category: String = "general",
    val importance: String = "medium",
    val urgency: String = "low",
    val processed: Boolean = false,
    val archived: Boolean = false,
    val starred: Boolean = false,
    val personalNote: String? = null,
    val aiSummary: String? = null,
    val extractedTasks: List<String> = emptyList(),
    val extractedDeadlineIso: String? = null,
    val deadlineType: String = "none",
    val requiresReminder: Boolean = false,
    val aiConfidence: Double = 0.0,
    val dismissedSuggestion: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "source" to sanitizeEnum(source, VALID_SOURCES, "other"),
            "sender" to sender.take(120).ifBlank { "Unknown" },
            "messageContent" to messageContent.take(4000).ifBlank { "(No preview available)" },
            "receivedAtIso" to receivedAtIso.take(40).ifBlank { "2026-11-28T00:00:00Z" },
            "category" to sanitizeEnum(category, VALID_CATEGORIES, "general"),
            "importance" to sanitizeEnum(importance, VALID_LEVELS, "medium"),
            "urgency" to sanitizeEnum(urgency, VALID_LEVELS, "low"),
            "processed" to processed,
            "archived" to archived,
            "starred" to starred,
            "personalNote" to personalNote?.take(1000),
            "aiSummary" to aiSummary?.take(600),
            "extractedTasks" to extractedTasks.take(10).map { it.take(200) },
            "extractedDeadlineIso" to extractedDeadlineIso?.take(40),
            "deadlineType" to sanitizeEnum(deadlineType, VALID_DEADLINE_TYPES, "none"),
            "requiresReminder" to requiresReminder,
            "aiConfidence" to aiConfidence.coerceIn(0.0, 1.0),
            "dismissedSuggestion" to dismissedSuggestion,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    companion object {
        val VALID_SOURCES = setOf("whatsapp", "gmail", "sms", "instagram", "other")
        val VALID_CATEGORIES = setOf(
            "academic", "professional", "personal", "financial",
            "opportunity", "urgent", "general", "spam"
        )
        val VALID_LEVELS = setOf("high", "medium", "low")
        val VALID_DEADLINE_TYPES = setOf(
            "explicit", "suggested", "hypothetical", "historical", "uncertain", "none"
        )
    }
}

@Keep
@IgnoreExtraProperties
data class SmartReminder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val messageId: String? = null,
    val title: String = "",
    val description: String? = null,
    val category: String = "general",
    val priority: String = "medium",
    val dueAtMillis: Long = 0L,
    val dueAtIso: String = "",
    val recurrence: String = "none",
    val status: String = "upcoming",
    val aiGenerated: Boolean = false,
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "messageId" to messageId?.take(128),
            "title" to title.take(160).ifBlank { "Reminder" },
            "description" to description?.take(1000),
            "category" to sanitizeEnum(category, VALID_CATEGORIES, "general"),
            "priority" to sanitizeEnum(priority, VALID_PRIORITIES, "medium"),
            "dueAtMillis" to dueAtMillis.coerceAtLeast(0L),
            "dueAtIso" to dueAtIso.take(40).ifBlank { "2026-11-28T12:00:00Z" },
            "recurrence" to sanitizeEnum(recurrence, VALID_RECURRENCE, "none"),
            "status" to sanitizeEnum(status, VALID_STATUS, "upcoming"),
            "aiGenerated" to aiGenerated,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    companion object {
        val VALID_CATEGORIES = setOf("academic", "professional", "personal", "financial", "health", "general")
        val VALID_PRIORITIES = setOf("high", "medium", "low")
        val VALID_RECURRENCE = setOf("none", "daily", "weekly", "monthly")
        val VALID_STATUS = setOf("suggested", "upcoming", "completed", "snoozed", "dismissed")
    }
}

@Keep
@IgnoreExtraProperties
data class OpportunityItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sourceMessageId: String? = null,
    val title: String = "",
    val organization: String = "",
    val description: String? = null,
    val opportunityType: String = "event",
    val deadlineIso: String? = null,
    val eligibility: String? = null,
    val sourceApp: String = "gmail",
    val applicationLink: String? = null,
    val status: String = "new",
    val createdAt: Timestamp? = null,
    val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "sourceMessageId" to sourceMessageId?.take(128),
            "title" to title.take(180).ifBlank { "Opportunity" },
            "organization" to organization.take(120).ifBlank { "Unknown Organization" },
            "description" to description?.take(1500),
            "opportunityType" to sanitizeEnum(opportunityType, VALID_TYPES, "event"),
            "deadlineIso" to deadlineIso?.take(40),
            "eligibility" to eligibility?.take(500),
            "sourceApp" to sourceApp.take(40).ifBlank { "other" },
            "applicationLink" to applicationLink?.take(500),
            "status" to sanitizeEnum(status, VALID_STATUS, "new"),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        ).filterValues { it != null }.mapValues { it.value!! }
    }

    companion object {
        val VALID_TYPES = setOf(
            "hackathon", "internship", "scholarship", "job",
            "competition", "workshop", "event", "business"
        )
        val VALID_STATUS = setOf("new", "saved", "applied", "dismissed")
    }
}

@Keep
@IgnoreExtraProperties
data class AssistantChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user",
    val content: String = "",
    val referencedMessageIds: List<String> = emptyList(),
    val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        return mapOf(
            "userId" to userId,
            "role" to if (role == "assistant") "assistant" else "user",
            "content" to content.take(8000).ifBlank { "..." },
            "referencedMessageIds" to referencedMessageIds.take(10),
            "createdAt" to FieldValue.serverTimestamp()
        )
    }
}

internal fun sanitizeEnum(value: String, allowed: Set<String>, fallback: String): String {
    val normalized = value.trim().lowercase()
    return if (normalized in allowed) normalized else fallback
}
