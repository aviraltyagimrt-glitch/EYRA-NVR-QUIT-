package com.example

import android.app.Notification
import com.example.data.local.LocalPrefsState
import com.example.data.model.IntelligenceMessage
import com.example.data.model.SmartReminder
import com.example.data.remote.DemoDataProvider
import com.example.ingestion.AppIdentifier
import com.example.ingestion.ExtractedNotificationPayload
import com.example.ingestion.MessageFilter
import com.example.ingestion.MessageNormalizer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class EyraPipelineUnitTest {

    @Test
    fun appIdentifier_mapsKnownMessengersAndIgnoresUnknown() {
        val wa = AppIdentifier.identify("com.whatsapp")
        assertNotNull(wa)
        assertEquals("whatsapp", wa?.source)

        val gmail = AppIdentifier.identify("com.google.android.gm")
        assertEquals("gmail", gmail?.source)

        val sms = AppIdentifier.identify("com.google.android.apps.messaging")
        assertEquals("sms", sms?.source)

        val ig = AppIdentifier.identify("com.instagram.android")
        assertEquals("instagram", ig?.source)

        assertNull(AppIdentifier.identify("com.android.systemui"))
    }

    @Test
    fun messageFilter_respectsMonitoringPausedAndPerAppToggles() {
        val wa = AppIdentifier.identify("com.whatsapp")!!
        val payload = ExtractedNotificationPayload(
            packageName = "com.whatsapp",
            notificationKey = "key1",
            postTimeMillis = 1796000000000L,
            sender = "Rahul",
            groupName = null,
            isGroup = false,
            extractedMessages = listOf("Submit the project before Friday"),
            hiddenPreview = false,
            isOngoingOrSummaryOnly = false,
            category = Notification.CATEGORY_MESSAGE
        )

        assertTrue(MessageFilter.shouldAccept(wa, payload, LocalPrefsState()))
        assertFalse(MessageFilter.shouldAccept(wa, payload, LocalPrefsState(monitoringPaused = true)))
        assertFalse(
            MessageFilter.shouldAccept(
                wa,
                payload,
                LocalPrefsState(enabledSources = setOf("gmail", "sms"))
            )
        )
    }

    @Test
    fun messageNormalizer_producesNormalizedIsoSchemaAndHandlesHiddenPreview() {
        val wa = AppIdentifier.identify("com.whatsapp")!!
        val hiddenPayload = ExtractedNotificationPayload(
            packageName = "com.whatsapp",
            notificationKey = "key2",
            postTimeMillis = 1796000000000L,
            sender = "WhatsApp",
            groupName = null,
            isGroup = false,
            extractedMessages = emptyList(),
            hiddenPreview = true,
            isOngoingOrSummaryOnly = false,
            category = Notification.CATEGORY_MESSAGE
        )
        val normalized = MessageNormalizer.normalize(wa, hiddenPayload)
        assertEquals("whatsapp", normalized.source)
        assertTrue(normalized.hiddenPreview)
        assertTrue(normalized.timestampIso.endsWith("Z"))
        assertTrue(normalized.message.contains("hidden"))
    }

    @Test
    fun firestorePayloadMaps_omitDocumentIdAndNullOptionals() {
        val msg = IntelligenceMessage(
            id = "doc_123",
            userId = "uid_1",
            source = "whatsapp",
            sender = "Prof. Mehta",
            messageContent = "Submit report",
            receivedAtIso = "2026-11-28T10:00:00Z",
            category = "academic",
            importance = "high",
            urgency = "high",
            personalNote = null
        )
        val map = msg.toCreateMap()
        assertFalse(map.containsKey("id"))
        assertFalse(map.containsKey("personalNote"))
        assertEquals("uid_1", map["userId"])

        val rem = SmartReminder(
            id = "rem_1",
            userId = "uid_1",
            title = "Submit report",
            description = null,
            dueAtMillis = 1796000000000L,
            dueAtIso = "2026-11-30T17:00:00"
        )
        val remMap = rem.toCreateMap()
        assertFalse(remMap.containsKey("id"))
        assertFalse(remMap.containsKey("description"))
    }

    @Test
    fun demoDataProvider_providesIsolatedNonEmptyScenarios() {
        assertTrue(DemoDataProvider.sampleMessages().isNotEmpty())
        assertTrue(DemoDataProvider.sampleReminders().any { it.status == "suggested" })
        assertTrue(DemoDataProvider.sampleOpportunities().isNotEmpty())
    }
}
