package com.example.ingestion

data class IdentifiedApp(
    val source: String,
    val displayName: String,
    val packageName: String
)

object AppIdentifier {
    private val PACKAGE_MAP = mapOf(
        "com.whatsapp" to IdentifiedApp("whatsapp", "WhatsApp", "com.whatsapp"),
        "com.whatsapp.w4b" to IdentifiedApp("whatsapp", "WhatsApp Business", "com.whatsapp.w4b"),
        "com.google.android.gm" to IdentifiedApp("gmail", "Gmail", "com.google.android.gm"),
        "com.google.android.apps.messaging" to IdentifiedApp("sms", "Messages (SMS)", "com.google.android.apps.messaging"),
        "com.android.mms" to IdentifiedApp("sms", "SMS", "com.android.mms"),
        "com.samsung.android.messaging" to IdentifiedApp("sms", "Samsung Messages", "com.samsung.android.messaging"),
        "com.instagram.android" to IdentifiedApp("instagram", "Instagram", "com.instagram.android")
    )

    fun identify(packageName: String?): IdentifiedApp? {
        if (packageName.isNullOrBlank()) return null
        return PACKAGE_MAP[packageName] ?: if (isSupportedGenericMessenger(packageName)) {
            IdentifiedApp("other", packageName.substringAfterLast('.'), packageName)
        } else {
            null
        }
    }

    private fun isSupportedGenericMessenger(packageName: String): Boolean {
        val knownExtras = setOf(
            "org.telegram.messenger",
            "com.Slack",
            "com.microsoft.teams",
            "com.linkedin.android",
            "com.discord"
        )
        return packageName in knownExtras
    }
}
