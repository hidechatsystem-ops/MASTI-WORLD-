package com.example.data.safety

object ContentModerator {
    private val blockedKeywords = listOf(
        "hate", "violence", "scam", "phishing", "spamlink", "abuse", "threat", "malware"
    )

    data class ModerationResult(
        val allowed: Boolean,
        val reason: String? = null
    )

    fun checkText(text: String, moderationEnabled: Boolean): ModerationResult {
        if (!moderationEnabled) return ModerationResult(allowed = true)
        val normalized = text.lowercase()
        val matched = blockedKeywords.firstOrNull { keyword ->
            Regex("\\b${Regex.escape(keyword)}\\b").containsMatchIn(normalized)
        }
        return if (matched != null) {
            ModerationResult(
                allowed = false,
                reason = "Blocked by basic content moderation: please avoid unsafe language (\"$matched\")."
            )
        } else {
            ModerationResult(allowed = true)
        }
    }

    fun sanitizeUsername(raw: String): String {
        val cleaned = raw.lowercase()
            .replace(Regex("[^a-z0-9_]"), "_")
            .trim('_')
            .take(20)
        return when {
            cleaned.length >= 3 -> cleaned
            cleaned.isNotEmpty() -> "${cleaned}_masti".take(20)
            else -> "masti_creator"
        }
    }

    fun isValidUsername(username: String): Boolean {
        return username.matches(Regex("^[a-zA-Z0-9_]{3,24}$"))
    }
}
