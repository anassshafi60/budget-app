package com.budgetapp.tracker.data.parser

import android.util.Log
import com.budgetapp.tracker.BuildConfig
import com.budgetapp.tracker.data.entity.ParserPattern

object ParserDebugLog {

    private const val TAG = "ParserDebug"

    fun logNotificationRaw(
        packageName: String,
        title: String,
        text: String,
        bigText: String,
        combined: String
    ) {
        if (!BuildConfig.DEBUG) return
        Log.d(TAG, "── Notification ──")
        Log.d(TAG, "package: $packageName")
        Log.d(TAG, "title: $title")
        Log.d(TAG, "text: $text")
        if (bigText.isNotBlank()) {
            Log.d(TAG, "bigText: $bigText")
        }
        Log.d(TAG, "combined: $combined")
    }

    fun logSmsRaw(sender: String, body: String) {
        if (!BuildConfig.DEBUG) return
        Log.d(TAG, "── SMS ──")
        Log.d(TAG, "sender: $sender")
        Log.d(TAG, "body: $body")
    }

    /**
     * Logs parser output after a parse attempt. [matchLabel] describes which pattern
     * was selected and whether the custom pattern or default fallbacks produced the result.
     */
    fun logParseResult(
        channel: String,
        matchLabel: String,
        result: ParsedTransaction?
    ) {
        if (!BuildConfig.DEBUG) return
        Log.d(TAG, "── Parse result ($channel) ──")
        Log.d(TAG, "pattern: $matchLabel")
        if (result == null) {
            Log.d(TAG, "extracted: no match")
            return
        }
        Log.d(TAG, "amount: ${result.amount}")
        Log.d(TAG, "direction: ${result.direction}")
        Log.d(TAG, "merchant: ${result.merchant ?: "(none)"}")
        Log.d(TAG, "source: ${result.source}")
    }

    fun notificationMatchLabel(
        lookupPattern: ParserPattern?,
        usedCustomPattern: Boolean,
        parsed: ParsedTransaction?
    ): String = matchLabel(lookupPattern, usedCustomPattern, parsed)

    fun smsMatchLabel(
        lookupPattern: ParserPattern?,
        usedCustomPattern: Boolean,
        parsed: ParsedTransaction?
    ): String = matchLabel(lookupPattern, usedCustomPattern, parsed)

    private fun matchLabel(
        lookupPattern: ParserPattern?,
        usedCustomPattern: Boolean,
        parsed: ParsedTransaction?
    ): String {
        if (parsed == null) return "no match"
        if (lookupPattern == null) {
            return if (usedCustomPattern) "no match" else "default patterns"
        }
        return when {
            usedCustomPattern -> lookupPattern.sourceName
            else -> "${lookupPattern.sourceName} (pattern lookup ok, default extractors used)"
        }
    }
}
