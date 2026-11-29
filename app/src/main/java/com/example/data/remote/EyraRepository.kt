package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.model.AssistantChatMessage
import com.example.data.model.ConnectedApp
import com.example.data.model.IntelligenceMessage
import com.example.data.model.OpportunityItem
import com.example.data.model.SmartReminder
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

class EyraRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error -> handleStreamError(error, OperationType.GET, path, userId) }
        )
    }

    suspend fun ensureUserProfile(
        displayName: String,
        email: String,
        photoUrl: String?,
        language: String
    ): Result<UserProfile> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val existing = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                if (existing != null) return Result.success(existing)
            }
            val profile = UserProfile(
                userId = uid,
                displayName = displayName.ifBlank { email.substringBefore("@").ifBlank { "EYRA User" } },
                email = email.ifBlank { "user@eyra.app" },
                photoUrl = photoUrl,
                language = language,
                themeMode = "dark",
                aiAutoAnalyze = true,
                monitoringPaused = false,
                onboardingComplete = false,
                digestHour = 8L
            )
            ref.set(profile.toCreateMap()).await()
            Result.success(profile.copy(id = uid))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(fields: Map<String, Any>): Result<Unit> {
        var docPath = "users/unknown"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val allowed = setOf(
                "displayName", "email", "photoUrl", "language", "themeMode",
                "aiAutoAnalyze", "monitoringPaused", "onboardingComplete", "digestHour"
            )
            val safePayload = fields.filterKeys { it in allowed }.toMutableMap()
            safePayload["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(safePayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Messages ---

    fun observeMessages(userId: String): Flow<List<IntelligenceMessage>> = flow {
        val path = "users/$userId/messages"
        emitAll(
            userDoc(userId).collection("messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(IntelligenceMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun saveMessage(message: IntelligenceMessage, explicitId: String? = null): Result<String> {
        var docPath = "users/unknown/messages"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("messages")
            val ref = if (!explicitId.isNullOrBlank()) col.document(explicitId) else col.document()
            docPath = ref.path
            ref.set(message.copy(userId = uid).toCreateMap()).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMessage(messageId: String, fields: Map<String, Any?>): Result<Unit> {
        var docPath = "users/unknown/messages/$messageId"
        return try {
            val uid = requireUserId()
            require(messageId.isNotBlank()) { "messageId must not be blank" }
            val ref = userDoc(uid).collection("messages").document(messageId)
            docPath = ref.path
            val allowed = setOf(
                "category", "importance", "urgency", "processed", "archived",
                "starred", "personalNote", "aiSummary", "extractedTasks",
                "extractedDeadlineIso", "deadlineType", "requiresReminder",
                "aiConfidence", "dismissedSuggestion"
            )
            val payload = fields.filterKeys { it in allowed }
                .filterValues { it != null }
                .mapValues { it.value!! }
                .toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteMessage(messageId: String): Result<Unit> {
        var docPath = "users/unknown/messages/$messageId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("messages").document(messageId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Reminders ---

    fun observeReminders(userId: String): Flow<List<SmartReminder>> = flow {
        val path = "users/$userId/reminders"
        emitAll(
            userDoc(userId).collection("reminders")
                .orderBy("dueAtMillis", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(SmartReminder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun saveReminder(reminder: SmartReminder, explicitId: String? = null): Result<String> {
        var docPath = "users/unknown/reminders"
        return try {
            val uid = requireUserId()
            val col = userDoc(uid).collection("reminders")
            val ref = if (!explicitId.isNullOrBlank()) col.document(explicitId) else col.document()
            docPath = ref.path
            ref.set(reminder.copy(userId = uid).toCreateMap()).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateReminder(reminderId: String, fields: Map<String, Any?>): Result<Unit> {
        var docPath = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            require(reminderId.isNotBlank()) { "reminderId must not be blank" }
            val ref = userDoc(uid).collection("reminders").document(reminderId)
            docPath = ref.path
            val allowed = setOf(
                "messageId", "title", "description", "category", "priority",
                "dueAtMillis", "dueAtIso", "recurrence", "status"
            )
            val payload = fields.filterKeys { it in allowed }
                .filterValues { it != null }
                .mapValues { it.value!! }
                .toMutableMap()
            payload["updatedAt"] = FieldValue.serverTimestamp()
            ref.update(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteReminder(reminderId: String): Result<Unit> {
        var docPath = "users/unknown/reminders/$reminderId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("reminders").document(reminderId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- Opportunities ---

    fun observeOpportunities(userId: String): Flow<List<OpportunityItem>> = flow {
        val path = "users/$userId/opportunities"
        emitAll(
            userDoc(userId).collection("opportunities")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(OpportunityItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun saveOpportunity(opportunity: OpportunityItem): Result<String> {
        var docPath = "users/unknown/opportunities"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("opportunities").document()
            docPath = ref.path
            ref.set(opportunity.copy(userId = uid).toCreateMap()).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateOpportunityStatus(opportunityId: String, status: String): Result<Unit> {
        var docPath = "users/unknown/opportunities/$opportunityId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("opportunities").document(opportunityId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- Connected Apps ---

    fun observeConnectedApps(userId: String): Flow<List<ConnectedApp>> = flow {
        val path = "users/$userId/connectedApps"
        emitAll(
            userDoc(userId).collection("connectedApps")
                .snapshots()
                .map { snap ->
                    snap.toObjects(ConnectedApp::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun upsertConnectedApp(appId: String, app: ConnectedApp): Result<Unit> {
        var docPath = "users/unknown/connectedApps/$appId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("connectedApps").document(appId)
            docPath = ref.path
            val snap = ref.get().await()
            if (snap.exists()) {
                val updates = mapOf(
                    "appName" to app.appName,
                    "packageName" to app.packageName,
                    "integrationMethod" to app.integrationMethod,
                    "status" to app.status,
                    "enabled" to app.enabled,
                    "lastSyncIso" to app.lastSyncIso,
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }.mapValues { it.value!! }
                ref.update(updates).await()
            } else {
                ref.set(app.copy(userId = uid).toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    // --- Assistant Messages ---

    fun observeAssistantMessages(userId: String): Flow<List<AssistantChatMessage>> = flow {
        val path = "users/$userId/assistantMessages"
        emitAll(
            userDoc(userId).collection("assistantMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(AssistantChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error -> handleStreamError(error, OperationType.LIST, path, userId) }
        )
    }

    suspend fun addAssistantMessage(
        role: String,
        content: String,
        referencedMessageIds: List<String> = emptyList()
    ): Result<String> {
        var docPath = "users/unknown/assistantMessages"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("assistantMessages").document()
            docPath = ref.path
            val msg = AssistantChatMessage(
                userId = uid,
                role = role,
                content = content,
                referencedMessageIds = referencedMessageIds
            )
            ref.set(msg.toCreateMap()).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- Privacy & Data Export / Wipe ---

    suspend fun deleteAllMessages(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val docs = userDoc(uid).collection("messages").get().await().documents
            docs.forEach { it.reference.delete().await() }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}/messages")
            Result.failure(e)
        }
    }

    suspend fun deleteAllUserData(): Result<Unit> {
        return try {
            val uid = requireUserId()
            val subcollections = listOf("messages", "reminders", "opportunities", "connectedApps", "assistantMessages")
            subcollections.forEach { sub ->
                val docs = userDoc(uid).collection(sub).get().await().documents
                docs.forEach { it.reference.delete().await() }
            }
            userDoc(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    suspend fun exportUserDataJson(): Result<String> {
        return try {
            val uid = requireUserId()
            val profileSnap = userDoc(uid).get().await()
            val messagesSnap = userDoc(uid).collection("messages").get().await()
            val remindersSnap = userDoc(uid).collection("reminders").get().await()
            val oppsSnap = userDoc(uid).collection("opportunities").get().await()

            val root = JSONObject().apply {
                put("exportedAtMillis", System.currentTimeMillis())
                put("userId", uid)
                put("profile", JSONObject(profileSnap.data ?: emptyMap<String, Any>()))
                put("messages", JSONArray(messagesSnap.documents.map { JSONObject(it.data ?: emptyMap<String, Any>()) }))
                put("reminders", JSONArray(remindersSnap.documents.map { JSONObject(it.data ?: emptyMap<String, Any>()) }))
                put("opportunities", JSONArray(oppsSnap.documents.map { JSONObject(it.data ?: emptyMap<String, Any>()) }))
            }
            Result.success(root.toString(2))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "users/${auth.currentUser?.uid}")
            Result.failure(e)
        }
    }

    private fun handleStreamError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
        throw error
    }
}
