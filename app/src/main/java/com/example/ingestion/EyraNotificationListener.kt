package com.example.ingestion

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.util.Log
import com.example.data.local.CapturedNotificationEntity
import com.example.data.local.EyraLocalDatabase
import com.example.data.local.EyraPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class EyraNotificationListener : NotificationListenerService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        if (sbn == null) return
        // Avoid reading EYRA's own reminder notifications
        if (sbn.packageName == packageName) return

        val identified = AppIdentifier.identify(sbn.packageName) ?: return
        val extracted = MessageExtractor.extract(sbn) ?: return

        serviceScope.launch {
            try {
                val prefs = EyraPreferences(applicationContext).getSnapshot()
                if (!MessageFilter.shouldAccept(identified, extracted, prefs)) return@launch

                val normalized = MessageNormalizer.normalize(identified, extracted)
                val dao = EyraLocalDatabase.getInstance(applicationContext).capturedNotificationDao()
                val deduplicator = MessageDeduplicator(dao)

                if (deduplicator.isDuplicate(
                        source = normalized.source,
                        sender = normalized.sender,
                        message = normalized.message,
                        timestampMillis = normalized.timestampMillis
                    )
                ) {
                    return@launch
                }

                val hash = deduplicator.computeHash(normalized.source, normalized.sender, normalized.message)
                dao.insert(
                    CapturedNotificationEntity(
                        id = normalized.id,
                        source = normalized.source,
                        packageName = normalized.packageName,
                        sender = normalized.sender,
                        messageContent = normalized.message,
                        receivedAtIso = normalized.timestampIso,
                        receivedAtMillis = normalized.timestampMillis,
                        isGroup = normalized.isGroup,
                        hiddenPreview = normalized.hiddenPreview,
                        contentHash = hash,
                        notificationKey = normalized.notificationKey,
                        syncedToCloud = false
                    )
                )
                Log.d(TAG, "Captured normalized notification from ${normalized.source}")
            } catch (e: Exception) {
                // Never log private message contents
                Log.e(TAG, "Error processing notification from ${identified.source}: ${e.javaClass.simpleName}")
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }

    companion object {
        private const val TAG = "EyraNotificationListener"
    }
}
