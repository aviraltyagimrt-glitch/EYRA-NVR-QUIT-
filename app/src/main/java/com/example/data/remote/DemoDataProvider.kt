package com.example.data.remote

import com.example.data.model.IntelligenceMessage
import com.example.data.model.OpportunityItem
import com.example.data.model.SmartReminder

/**
 * Strictly isolated Demonstration Mode dataset for hackathon presentations.
 * Never mixed with personal user Firestore records.
 */
object DemoDataProvider {

    fun sampleMessages(): List<IntelligenceMessage> {
        val now = System.currentTimeMillis()
        return listOf(
            IntelligenceMessage(
                id = "demo_msg_1",
                source = "whatsapp",
                sender = "Prof. Arvind Mehta (CS-402)",
                messageContent = "Your assignment submission deadline is 30 November at 5 PM. Please submit the final report on the university portal.",
                receivedAtIso = "2026-11-28T09:15:00Z",
                category = "academic",
                importance = "high",
                urgency = "high",
                processed = true,
                aiSummary = "Final CS-402 project report submission due 30 November at 5:00 PM.",
                extractedTasks = listOf("Upload final CS-402 report on university portal"),
                extractedDeadlineIso = "2026-11-30T17:00:00",
                deadlineType = "explicit",
                requiresReminder = true,
                aiConfidence = 0.96
            ),
            IntelligenceMessage(
                id = "demo_msg_2",
                source = "gmail",
                sender = "University Placement Cell",
                messageContent = "Applications are now open for the Google Cloud & AI Systems Summer Internship 2027. Stipend INR 85,000/month. Final year & pre-final year B.Tech CSE/ECE students eligible. Apply before 5 December via careers.example.org/ai-intern.",
                receivedAtIso = "2026-11-28T08:40:00Z",
                category = "opportunity",
                importance = "high",
                urgency = "medium",
                processed = true,
                aiSummary = "Summer AI Systems Internship open for pre-final & final year students; deadline 5 Dec.",
                extractedTasks = listOf("Prepare updated resume", "Submit internship application"),
                extractedDeadlineIso = "2026-12-05T23:59:00",
                deadlineType = "explicit",
                requiresReminder = true,
                aiConfidence = 0.94
            ),
            IntelligenceMessage(
                id = "demo_msg_3",
                source = "sms",
                sender = "HDFC-BANK",
                messageContent = "Reminder: Your education loan installment of INR 12,450 is due on 02-Dec-2026. Maintain sufficient balance to avoid late fee.",
                receivedAtIso = "2026-11-28T07:20:00Z",
                category = "financial",
                importance = "high",
                urgency = "high",
                processed = true,
                aiSummary = "Education loan installment of INR 12,450 due on 2 December.",
                extractedTasks = listOf("Verify account balance for INR 12,450 installment"),
                extractedDeadlineIso = "2026-12-02T18:00:00",
                deadlineType = "explicit",
                requiresReminder = true,
                aiConfidence = 0.98
            ),
            IntelligenceMessage(
                id = "demo_msg_4",
                source = "whatsapp",
                sender = "Rohan (Capstone Team)",
                messageContent = "Hey, can we maybe try to sync around tomorrow evening if everyone is free to review the pitch deck?",
                receivedAtIso = "2026-11-28T10:05:00Z",
                category = "professional",
                importance = "medium",
                urgency = "low",
                processed = true,
                aiSummary = "Tentative request to sync tomorrow evening for pitch deck review (unconfirmed time).",
                extractedTasks = listOf("Confirm availability for capstone pitch deck sync"),
                extractedDeadlineIso = null,
                deadlineType = "suggested",
                requiresReminder = false,
                aiConfidence = 0.74
            ),
            IntelligenceMessage(
                id = "demo_msg_5",
                source = "instagram",
                sender = "DevFest India",
                messageContent = "Buildathon 2026 registrations close in 4 days! Top teams win cloud credits & mentorship. Open to all developers.",
                receivedAtIso = "2026-11-27T18:30:00Z",
                category = "opportunity",
                importance = "medium",
                urgency = "medium",
                processed = true,
                aiSummary = "DevFest Buildathon 2026 registration closes in 4 days.",
                extractedTasks = listOf("Register team for DevFest Buildathon"),
                extractedDeadlineIso = "2026-12-02T23:59:00",
                deadlineType = "explicit",
                requiresReminder = true,
                aiConfidence = 0.89
            ),
            IntelligenceMessage(
                id = "demo_msg_6",
                source = "gmail",
                sender = "MegaDeals Store",
                messageContent = "FLASH SALE! Flat 70% off sneakers today only. Shop now before stock runs out!",
                receivedAtIso = "2026-11-27T14:00:00Z",
                category = "spam",
                importance = "low",
                urgency = "low",
                processed = true,
                aiSummary = "Promotional flash sale newsletter.",
                extractedTasks = emptyList(),
                extractedDeadlineIso = null,
                deadlineType = "none",
                requiresReminder = false,
                aiConfidence = 0.99
            )
        )
    }

    fun sampleReminders(): List<SmartReminder> {
        val now = System.currentTimeMillis()
        val hour = 3600_000L
        return listOf(
            SmartReminder(
                id = "demo_rem_1",
                messageId = "demo_msg_1",
                title = "Submit CS-402 Final Report",
                description = "AI extracted from WhatsApp message by Prof. Arvind Mehta",
                category = "academic",
                priority = "high",
                dueAtMillis = now + 2 * 24 * hour,
                dueAtIso = "2026-11-30T17:00:00",
                recurrence = "none",
                status = "suggested",
                aiGenerated = true
            ),
            SmartReminder(
                id = "demo_rem_2",
                messageId = "demo_msg_3",
                title = "Verify balance for INR 12,450 Loan EMI",
                description = "Due 2 December (HDFC Bank SMS alert)",
                category = "financial",
                priority = "high",
                dueAtMillis = now + 3 * 24 * hour,
                dueAtIso = "2026-12-02T10:00:00",
                recurrence = "monthly",
                status = "upcoming",
                aiGenerated = true
            ),
            SmartReminder(
                id = "demo_rem_3",
                messageId = "demo_msg_2",
                title = "Apply to AI Systems Summer Internship",
                description = "Submit updated CV before 5 December",
                category = "professional",
                priority = "high",
                dueAtMillis = now + 5 * 24 * hour,
                dueAtIso = "2026-12-05T18:00:00",
                recurrence = "none",
                status = "upcoming",
                aiGenerated = true
            )
        )
    }

    fun sampleOpportunities(): List<OpportunityItem> {
        return listOf(
            OpportunityItem(
                id = "demo_opp_1",
                sourceMessageId = "demo_msg_2",
                title = "Google Cloud & AI Systems Summer Internship 2027",
                organization = "University Placement Cell",
                description = "Summer internship with INR 85,000/month stipend for final and pre-final year CSE/ECE students.",
                opportunityType = "internship",
                deadlineIso = "2026-12-05T23:59:00",
                eligibility = "Final & pre-final year B.Tech CSE/ECE students",
                sourceApp = "gmail",
                applicationLink = "https://careers.example.org/ai-intern",
                status = "new"
            ),
            OpportunityItem(
                id = "demo_opp_2",
                sourceMessageId = "demo_msg_5",
                title = "DevFest India Buildathon 2026",
                organization = "DevFest India",
                description = "48-hour AI & mobile engineering buildathon with cloud credits and mentorship.",
                opportunityType = "hackathon",
                deadlineIso = "2026-12-02T23:59:00",
                eligibility = "Open to all developers",
                sourceApp = "instagram",
                applicationLink = null,
                status = "saved"
            )
        )
    }
}
