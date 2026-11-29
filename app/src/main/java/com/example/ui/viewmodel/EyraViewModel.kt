package com.example.ui.viewmodel

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.EyraAiEngine
import com.example.data.local.CapturedNotificationDao
import com.example.data.local.CapturedNotificationEntity
import com.example.data.local.EyraPreferences
import com.example.data.local.LocalPrefsState
import com.example.data.model.AssistantChatMessage
import com.example.data.model.ConnectedApp
import com.example.data.model.IntelligenceMessage
import com.example.data.model.OpportunityItem
import com.example.data.model.SmartReminder
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.remote.DemoDataProvider
import com.example.data.remote.EyraRepository
import com.example.ingestion.MessageNormalizer
import com.example.reminders.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

class EyraViewModel(
    private val appContext: Context,
    private val repository: EyraRepository,
    private val aiEngine: EyraAiEngine,
    private val preferences: EyraPreferences,
    private val capturedDao: CapturedNotificationDao,
    val currentUserId: String
) : ViewModel() {

    val localPrefs: StateFlow<LocalPrefsState> = preferences.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalPrefsState())

    val capturedNotifications: StateFlow<List<CapturedNotificationEntity>> = capturedDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Failed to load profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val messagesState: StateFlow<UiState<List<IntelligenceMessage>>> = repository.observeMessages(currentUserId)
        .map<List<IntelligenceMessage>, UiState<List<IntelligenceMessage>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Failed to load messages")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val remindersState: StateFlow<UiState<List<SmartReminder>>> = repository.observeReminders(currentUserId)
        .map<List<SmartReminder>, UiState<List<SmartReminder>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Failed to load reminders")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val opportunitiesState: StateFlow<UiState<List<OpportunityItem>>> = repository.observeOpportunities(currentUserId)
        .map<List<OpportunityItem>, UiState<List<OpportunityItem>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Failed to load opportunities")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val connectedAppsState: StateFlow<UiState<List<ConnectedApp>>> = repository.observeConnectedApps(currentUserId)
        .map<List<ConnectedApp>, UiState<List<ConnectedApp>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Failed to load connected apps")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val assistantHistoryState: StateFlow<UiState<List<AssistantChatMessage>>> = repository.observeAssistantMessages(currentUserId)
        .map<List<AssistantChatMessage>, UiState<List<AssistantChatMessage>>> { UiState.Success(it) }
        .catch { error -> emit(unwrapFirestoreError(error, "Failed to load assistant history")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // Isolated Demonstration Mode in-memory state (never mixed into Firestore)
    private val _demoMessages = MutableStateFlow(DemoDataProvider.sampleMessages())
    val demoMessages: StateFlow<List<IntelligenceMessage>> = _demoMessages.asStateFlow()

    private val _demoReminders = MutableStateFlow(DemoDataProvider.sampleReminders())
    val demoReminders: StateFlow<List<SmartReminder>> = _demoReminders.asStateFlow()

    private val _demoOpportunities = MutableStateFlow(DemoDataProvider.sampleOpportunities())
    val demoOpportunities: StateFlow<List<OpportunityItem>> = _demoOpportunities.asStateFlow()

    private val _demoChat = MutableStateFlow<List<AssistantChatMessage>>(emptyList())
    val demoChat: StateFlow<List<AssistantChatMessage>> = _demoChat.asStateFlow()

    // AI / Async Action States
    private val _dailyBriefingState = MutableStateFlow<UiState<String>>(UiState.Success(""))
    val dailyBriefingState: StateFlow<UiState<String>> = _dailyBriefingState.asStateFlow()

    private val _assistantStreamingText = MutableStateFlow<String?>(null)
    val assistantStreamingText: StateFlow<String?> = _assistantStreamingText.asStateFlow()

    private val _assistantError = MutableStateFlow<String?>(null)
    val assistantError: StateFlow<String?> = _assistantError.asStateFlow()

    private val _isProcessingMessage = MutableStateFlow(false)
    val isProcessingMessage: StateFlow<Boolean> = _isProcessingMessage.asStateFlow()

    private val _statusBannerMessage = MutableStateFlow<String?>(null)
    val statusBannerMessage: StateFlow<String?> = _statusBannerMessage.asStateFlow()

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null) {
                repository.ensureUserProfile(
                    displayName = user.displayName.orEmpty(),
                    email = user.email.orEmpty(),
                    photoUrl = user.photoUrl?.toString(),
                    language = localPrefs.value.language
                )
            }
        }
    }

    fun clearStatusBanner() {
        _statusBannerMessage.value = null
    }

    fun setDemoMode(enabled: Boolean) {
        viewModelScope.launch {
            preferences.setDemoMode(enabled)
            if (enabled) {
                _demoMessages.value = DemoDataProvider.sampleMessages()
                _demoReminders.value = DemoDataProvider.sampleReminders()
                _demoOpportunities.value = DemoDataProvider.sampleOpportunities()
            }
        }
    }

    fun setLanguage(lang: String) {
        viewModelScope.launch {
            preferences.setLanguage(lang)
            repository.updateProfileFields(mapOf("language" to lang))
        }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch {
            preferences.setThemeMode(mode)
            repository.updateProfileFields(mapOf("themeMode" to mode))
        }
    }

    fun setMonitoringPaused(paused: Boolean) {
        viewModelScope.launch {
            preferences.setMonitoringPaused(paused)
            repository.updateProfileFields(mapOf("monitoringPaused" to paused))
        }
    }

    fun setSourceEnabled(source: String, enabled: Boolean) {
        viewModelScope.launch {
            preferences.setSourceEnabled(source, enabled)
        }
    }

    fun completeOnboarding(displayName: String) {
        viewModelScope.launch {
            val cleanName = displayName.trim().take(80).ifBlank { "EYRA User" }
            repository.updateProfileFields(
                mapOf(
                    "displayName" to cleanName,
                    "onboardingComplete" to true
                )
            )
        }
    }

    fun syncCapturedNotifications() {
        viewModelScope.launch {
            _isProcessingMessage.value = true
            try {
                val unsynced = capturedDao.getUnsynced()
                if (unsynced.isEmpty()) {
                    _statusBannerMessage.value = "No new captured notifications waiting to sync."
                    return@launch
                }
                val syncedIds = mutableListOf<String>()
                for (captured in unsynced) {
                    val result = analyzeAndPersistMessage(
                        source = captured.source,
                        sender = captured.sender,
                        content = captured.messageContent,
                        receivedAtIso = captured.receivedAtIso,
                        isDemo = false
                    )
                    if (result.isSuccess) {
                        syncedIds.add(captured.id)
                    }
                }
                if (syncedIds.isNotEmpty()) {
                    capturedDao.markSynced(syncedIds)
                }
                _statusBannerMessage.value = "Analyzed & synced ${syncedIds.size} captured notification(s)."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _statusBannerMessage.value = e.localizedMessage ?: "Failed to sync notifications."
            } finally {
                _isProcessingMessage.value = false
            }
        }
    }

    fun ingestAndAnalyzeMessage(
        source: String,
        sender: String,
        content: String,
        isDemo: Boolean
    ) {
        if (content.isBlank() || sender.isBlank()) {
            _statusBannerMessage.value = "Sender and message content are required."
            return
        }
        viewModelScope.launch {
            _isProcessingMessage.value = true
            try {
                val nowIso = MessageNormalizer.formatIso8601Utc(System.currentTimeMillis())
                val res = analyzeAndPersistMessage(source, sender.trim(), content.trim(), nowIso, isDemo)
                res.onSuccess {
                    _statusBannerMessage.value = "AI intelligence analysis complete."
                }.onFailure { err ->
                    _statusBannerMessage.value = err.localizedMessage ?: "AI analysis failed."
                }
            } finally {
                _isProcessingMessage.value = false
            }
        }
    }

    private suspend fun analyzeAndPersistMessage(
        source: String,
        sender: String,
        content: String,
        receivedAtIso: String,
        isDemo: Boolean
    ): Result<Unit> {
        val nowIso = MessageNormalizer.formatIso8601Utc(System.currentTimeMillis())
        val aiResult = aiEngine.analyzeMessage(
            messageContent = content,
            sender = sender,
            source = source,
            receivedAtIso = receivedAtIso,
            currentIsoTime = nowIso
        )

        val analysis = aiResult.getOrElse { err ->
            return Result.failure(err)
        }

        val message = IntelligenceMessage(
            id = if (isDemo) "demo_${UUID.randomUUID().toString().take(8)}" else "",
            userId = currentUserId,
            source = source,
            sender = sender,
            messageContent = content,
            receivedAtIso = receivedAtIso,
            category = analysis.category,
            importance = analysis.importance,
            urgency = analysis.urgency,
            processed = true,
            archived = false,
            starred = analysis.importance == "high" && analysis.urgency == "high",
            aiSummary = analysis.summary,
            extractedTasks = analysis.extractedTasks,
            extractedDeadlineIso = analysis.deadlineIso,
            deadlineType = analysis.deadlineType,
            requiresReminder = analysis.requiresReminder,
            aiConfidence = analysis.confidence,
            dismissedSuggestion = false
        )

        val savedMessageId: String
        if (isDemo) {
            savedMessageId = message.id
            _demoMessages.value = listOf(message) + _demoMessages.value
        } else {
            val saveRes = repository.saveMessage(message)
            savedMessageId = saveRes.getOrElse { return Result.failure(it) }
        }

        // Create a user-approval-required suggested reminder if AI recommends it & deadline isn't purely historical
        if (analysis.requiresReminder && analysis.deadlineType in listOf("explicit", "suggested")) {
            val dueIso = analysis.deadlineIso ?: MessageNormalizer.formatIso8601Utc(System.currentTimeMillis() + 24 * 3600_000L)
            val dueMillis = parseIsoToMillis(dueIso) ?: (System.currentTimeMillis() + 24 * 3600_000L)
            val reminderCategory = when (analysis.category) {
                "academic", "professional", "personal", "financial" -> analysis.category
                else -> "general"
            }
            val suggestedReminder = SmartReminder(
                id = if (isDemo) "demo_rem_${UUID.randomUUID().toString().take(6)}" else "",
                userId = currentUserId,
                messageId = savedMessageId,
                title = analysis.extractedTasks.firstOrNull() ?: analysis.summary.take(120),
                description = "AI suggestion from $sender ($source) • Deadline confidence: ${analysis.deadlineType}",
                category = reminderCategory,
                priority = analysis.importance,
                dueAtMillis = dueMillis,
                dueAtIso = dueIso,
                recurrence = "none",
                status = "suggested",
                aiGenerated = true
            )
            if (isDemo) {
                _demoReminders.value = listOf(suggestedReminder) + _demoReminders.value
            } else {
                repository.saveReminder(suggestedReminder)
            }
        }

        // Persist detected opportunity if extracted
        val opp = analysis.opportunity
        if (opp != null && opp.isOpportunity && !opp.title.isNullOrBlank()) {
            val item = OpportunityItem(
                id = if (isDemo) "demo_opp_${UUID.randomUUID().toString().take(6)}" else "",
                userId = currentUserId,
                sourceMessageId = savedMessageId,
                title = opp.title,
                organization = opp.organization ?: sender,
                description = analysis.summary,
                opportunityType = opp.opportunityType ?: "event",
                deadlineIso = opp.deadlineIso,
                eligibility = opp.eligibility,
                sourceApp = source,
                applicationLink = opp.applicationLink,
                status = "new"
            )
            if (isDemo) {
                _demoOpportunities.value = listOf(item) + _demoOpportunities.value
            } else {
                repository.saveOpportunity(item)
            }
        }

        return Result.success(Unit)
    }

    fun refreshDailyBriefing(isDemo: Boolean) {
        viewModelScope.launch {
            _dailyBriefingState.value = UiState.Loading
            val msgs = if (isDemo) _demoMessages.value else (messagesState.value as? UiState.Success)?.data.orEmpty()
            val rems = if (isDemo) _demoReminders.value else (remindersState.value as? UiState.Success)?.data.orEmpty()
            val opps = if (isDemo) _demoOpportunities.value else (opportunitiesState.value as? UiState.Success)?.data.orEmpty()

            val result = aiEngine.generateDailyBriefing(msgs, rems, opps, localPrefs.value.language)
            _dailyBriefingState.value = result.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "Failed to generate briefing.") }
            )
        }
    }

    fun toggleMessageStar(message: IntelligenceMessage, isDemo: Boolean) {
        val next = !message.starred
        if (isDemo) {
            _demoMessages.value = _demoMessages.value.map { if (it.id == message.id) it.copy(starred = next) else it }
            return
        }
        viewModelScope.launch {
            repository.updateMessage(message.id, mapOf("starred" to next))
        }
    }

    fun archiveMessage(message: IntelligenceMessage, isDemo: Boolean) {
        val next = !message.archived
        if (isDemo) {
            _demoMessages.value = _demoMessages.value.map { if (it.id == message.id) it.copy(archived = next) else it }
            return
        }
        viewModelScope.launch {
            repository.updateMessage(message.id, mapOf("archived" to next))
        }
    }

    fun updateMessageDetails(
        messageId: String,
        category: String,
        importance: String,
        personalNote: String,
        isDemo: Boolean
    ) {
        if (isDemo) {
            _demoMessages.value = _demoMessages.value.map {
                if (it.id == messageId) it.copy(category = category, importance = importance, personalNote = personalNote)
                else it
            }
            _statusBannerMessage.value = "Demo message updated."
            return
        }
        viewModelScope.launch {
            repository.updateMessage(
                messageId,
                mapOf(
                    "category" to category,
                    "importance" to importance,
                    "personalNote" to personalNote.take(1000)
                )
            ).onSuccess {
                _statusBannerMessage.value = "Message intelligence updated."
            }.onFailure {
                _statusBannerMessage.value = it.localizedMessage ?: "Update failed."
            }
        }
    }

    fun dismissMessageSuggestion(message: IntelligenceMessage, isDemo: Boolean) {
        if (isDemo) {
            _demoMessages.value = _demoMessages.value.map {
                if (it.id == message.id) it.copy(dismissedSuggestion = true, requiresReminder = false) else it
            }
            return
        }
        viewModelScope.launch {
            repository.updateMessage(
                message.id,
                mapOf("dismissedSuggestion" to true, "requiresReminder" to false)
            )
        }
    }

    fun deleteMessage(messageId: String, isDemo: Boolean) {
        if (isDemo) {
            _demoMessages.value = _demoMessages.value.filterNot { it.id == messageId }
            return
        }
        viewModelScope.launch {
            repository.deleteMessage(messageId)
        }
    }

    fun createReminder(
        title: String,
        description: String,
        category: String,
        priority: String,
        dueAtMillis: Long,
        recurrence: String,
        messageId: String?,
        isDemo: Boolean
    ) {
        val cleanTitle = title.trim().take(160)
        if (cleanTitle.isBlank()) {
            _statusBannerMessage.value = "Reminder title cannot be empty."
            return
        }
        val reminder = SmartReminder(
            id = if (isDemo) "demo_rem_${UUID.randomUUID().toString().take(6)}" else "",
            userId = currentUserId,
            messageId = messageId,
            title = cleanTitle,
            description = description.trim().take(1000).ifBlank { null },
            category = category,
            priority = priority,
            dueAtMillis = dueAtMillis,
            dueAtIso = MessageNormalizer.formatIso8601Utc(dueAtMillis),
            recurrence = recurrence,
            status = "upcoming",
            aiGenerated = false
        )
        if (isDemo) {
            _demoReminders.value = listOf(reminder) + _demoReminders.value
            ReminderScheduler.schedule(appContext, reminder)
            _statusBannerMessage.value = "Demo reminder scheduled."
            return
        }
        viewModelScope.launch {
            repository.saveReminder(reminder).onSuccess { newId ->
                ReminderScheduler.schedule(appContext, reminder.copy(id = newId))
                _statusBannerMessage.value = "Reminder saved & scheduled."
            }.onFailure {
                _statusBannerMessage.value = it.localizedMessage ?: "Failed to save reminder."
            }
        }
    }

    fun approveSuggestedReminder(reminder: SmartReminder, isDemo: Boolean) {
        val updated = reminder.copy(status = "upcoming")
        if (isDemo) {
            _demoReminders.value = _demoReminders.value.map { if (it.id == reminder.id) updated else it }
            ReminderScheduler.schedule(appContext, updated)
            _statusBannerMessage.value = "Reminder approved & scheduled."
            return
        }
        viewModelScope.launch {
            repository.updateReminder(reminder.id, mapOf("status" to "upcoming")).onSuccess {
                ReminderScheduler.schedule(appContext, updated)
                _statusBannerMessage.value = "Reminder approved & scheduled."
            }
        }
    }

    fun updateReminderStatus(reminder: SmartReminder, newStatus: String, isDemo: Boolean) {
        if (newStatus in listOf("completed", "dismissed")) {
            ReminderScheduler.cancel(appContext, reminder.id)
        }
        if (isDemo) {
            _demoReminders.value = _demoReminders.value.map {
                if (it.id == reminder.id) it.copy(status = newStatus) else it
            }
            return
        }
        viewModelScope.launch {
            repository.updateReminder(reminder.id, mapOf("status" to newStatus))
        }
    }

    fun snoozeReminder(reminder: SmartReminder, addMillis: Long, isDemo: Boolean) {
        val nextDue = maxOf(System.currentTimeMillis(), reminder.dueAtMillis) + addMillis
        val nextIso = MessageNormalizer.formatIso8601Utc(nextDue)
        val updated = reminder.copy(dueAtMillis = nextDue, dueAtIso = nextIso, status = "snoozed")
        if (isDemo) {
            _demoReminders.value = _demoReminders.value.map { if (it.id == reminder.id) updated else it }
            ReminderScheduler.schedule(appContext, updated)
            _statusBannerMessage.value = "Reminder snoozed."
            return
        }
        viewModelScope.launch {
            repository.updateReminder(
                reminder.id,
                mapOf("dueAtMillis" to nextDue, "dueAtIso" to nextIso, "status" to "snoozed")
            ).onSuccess {
                ReminderScheduler.schedule(appContext, updated)
                _statusBannerMessage.value = "Reminder snoozed."
            }
        }
    }

    fun deleteReminder(reminderId: String, isDemo: Boolean) {
        ReminderScheduler.cancel(appContext, reminderId)
        if (isDemo) {
            _demoReminders.value = _demoReminders.value.filterNot { it.id == reminderId }
            return
        }
        viewModelScope.launch {
            repository.deleteReminder(reminderId)
        }
    }

    fun updateOpportunityStatus(opportunityId: String, status: String, isDemo: Boolean) {
        if (isDemo) {
            _demoOpportunities.value = _demoOpportunities.value.map {
                if (it.id == opportunityId) it.copy(status = status) else it
            }
            return
        }
        viewModelScope.launch {
            repository.updateOpportunityStatus(opportunityId, status)
        }
    }

    fun askAssistant(query: String, isDemo: Boolean) {
        val cleanQuery = query.trim()
        if (cleanQuery.isBlank()) return

        viewModelScope.launch {
            _assistantError.value = null
            _assistantStreamingText.value = ""

            val msgs = if (isDemo) _demoMessages.value else (messagesState.value as? UiState.Success)?.data.orEmpty()
            val rems = if (isDemo) _demoReminders.value else (remindersState.value as? UiState.Success)?.data.orEmpty()
            val opps = if (isDemo) _demoOpportunities.value else (opportunitiesState.value as? UiState.Success)?.data.orEmpty()
            val history = if (isDemo) _demoChat.value else (assistantHistoryState.value as? UiState.Success)?.data.orEmpty()

            if (isDemo) {
                _demoChat.value = _demoChat.value + AssistantChatMessage(
                    id = UUID.randomUUID().toString(),
                    userId = currentUserId,
                    role = "user",
                    content = cleanQuery
                )
            } else {
                repository.addAssistantMessage("user", cleanQuery)
            }

            try {
                var finalReply = ""
                aiEngine.streamAssistantReply(
                    query = cleanQuery,
                    history = history,
                    messages = msgs,
                    reminders = rems,
                    opportunities = opps,
                    language = localPrefs.value.language
                ).collect { partial ->
                    finalReply = partial
                    _assistantStreamingText.value = partial
                }

                val referencedIds = Regex("\\[MSG:([a-zA-Z0-9_\\-]+)]")
                    .findAll(finalReply)
                    .map { it.groupValues[1] }
                    .distinct()
                    .take(10)
                    .toList()

                if (isDemo) {
                    _demoChat.value = _demoChat.value + AssistantChatMessage(
                        id = UUID.randomUUID().toString(),
                        userId = currentUserId,
                        role = "assistant",
                        content = finalReply,
                        referencedMessageIds = referencedIds
                    )
                } else {
                    repository.addAssistantMessage("assistant", finalReply, referencedIds)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("EyraViewModel", "Assistant query failed", e)
                _assistantError.value = e.localizedMessage ?: "Assistant failed to respond."
            } finally {
                _assistantStreamingText.value = null
            }
        }
    }

    fun deleteAllStoredMessages() {
        viewModelScope.launch {
            capturedDao.clearAll()
            repository.deleteAllMessages().onSuccess {
                _statusBannerMessage.value = "All stored messages deleted."
            }
        }
    }

    fun exportUserData(onJsonReady: (String) -> Unit) {
        viewModelScope.launch {
            repository.exportUserDataJson().onSuccess(onJsonReady).onFailure {
                _statusBannerMessage.value = it.localizedMessage ?: "Export failed."
            }
        }
    }

    fun deleteAccountData(onComplete: () -> Unit) {
        viewModelScope.launch {
            capturedDao.clearAll()
            repository.deleteAllUserData()
            onComplete()
        }
    }

    private fun <T> unwrapFirestoreError(error: Throwable, fallback: String): UiState<T> {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w("EyraViewModel", "Firestore stream error", rootError)
        return UiState.Error(rootError.localizedMessage ?: fallback)
    }

    private fun parseIsoToMillis(iso: String): Long? {
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss",
            "yyyy-MM-dd"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    if (pattern.endsWith("'Z'")) timeZone = TimeZone.getTimeZone("UTC")
                }
                return sdf.parse(iso)?.time
            } catch (_: Exception) {
            }
        }
        return null
    }
}
