package com.example.util

sealed interface VoiceCommandResult {
    data object ClearSearch : VoiceCommandResult
    data class ApplyQuery(val query: String) : VoiceCommandResult
}

object VoiceSearchCommandParser {

    private val clearCommands = setOf(
        "clear",
        "clear search",
        "reset",
        "reset search",
        "show all",
        "all documents",
        "all orders"
    )

    private val searchPrefixes = listOf(
        "search for ",
        "search document ",
        "search documents ",
        "search po ",
        "search ",
        "find for ",
        "find ",
        "show me ",
        "show ",
        "look for ",
        "filter by ",
        "filter "
    )

    fun parse(spokenText: String): VoiceCommandResult {
        val cleaned = spokenText.trim()
        if (cleaned.isEmpty()) return VoiceCommandResult.ApplyQuery("")

        val lower = cleaned.lowercase()
        if (lower in clearCommands) {
            return VoiceCommandResult.ClearSearch
        }

        for (prefix in searchPrefixes) {
            if (lower.startsWith(prefix) && cleaned.length > prefix.length) {
                val stripped = cleaned.substring(prefix.length).trim()
                if (stripped.lowercase() in clearCommands) {
                    return VoiceCommandResult.ClearSearch
                }
                return VoiceCommandResult.ApplyQuery(stripped)
            }
        }

        return VoiceCommandResult.ApplyQuery(cleaned)
    }

    fun createRecognizerIntent(prompt: String = "Speak PO #, supplier, or product"): android.content.Intent {
        return android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE, java.util.Locale.getDefault().toLanguageTag())
            putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, prompt)
            putExtra(android.speech.RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
    }
}
