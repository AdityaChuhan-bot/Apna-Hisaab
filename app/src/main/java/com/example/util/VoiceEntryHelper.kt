package com.example.util

import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import java.util.Locale

data class ParsedVoiceEntry(
    val amountText: String?,
    val noteText: String
)

object VoiceEntryHelper {

    fun createSpeechIntent(prompt: String, locale: Locale = Locale.getDefault()): Intent {
        return Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, locale.toLanguageTag())
            putExtra(RecognizerIntent.EXTRA_PROMPT, prompt)
        }
    }

    fun canRecognizeSpeech(context: Context): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return intent.resolveActivity(context.packageManager) != null
    }

    fun extractBestResult(data: Intent?): String? {
        val matches = data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
        return matches?.firstOrNull()?.trim()?.takeIf { it.isNotEmpty() }
    }

    /**
     * Splits a spoken phrase like "500 milk delivery" or "Rs 1,250.50 sugar"
     * into an optional amount string and the remaining description/note.
     */
    fun parseSpokenEntry(raw: String): ParsedVoiceEntry {
        val cleaned = raw
            .replace(Regex("[₹]"), " ")
            .replace(Regex("(?i)\\b(rs\\.?|rupees?|inr)\\b"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

        val amountRegex = Regex("\\b\\d{1,3}(?:,\\d{2,3})*(?:\\.\\d{1,2})?|\\b\\d+(?:\\.\\d{1,2})?")
        val match = amountRegex.find(cleaned)
        if (match == null) {
            return ParsedVoiceEntry(amountText = null, noteText = raw.trim())
        }

        val amountClean = match.value.replace(",", "")
        val leftover = cleaned.removeRange(match.range)
            .replace(Regex("\\s+"), " ")
            .trim(' ', '-', ',', '.')

        return ParsedVoiceEntry(
            amountText = amountClean.takeIf { it.isNotBlank() },
            noteText = leftover
        )
    }
}
