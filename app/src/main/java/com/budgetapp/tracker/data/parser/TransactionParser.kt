package com.budgetapp.tracker.data.parser

import com.budgetapp.tracker.data.entity.ParserPattern
import com.budgetapp.tracker.data.entity.TransactionDirection

data class ParsedTransaction(
    val amount: Double,
    val direction: TransactionDirection,
    val merchant: String?,
    val source: String,
    val rawText: String
)

object TransactionParser {

    fun parse(text: String, source: String, pattern: ParserPattern?): ParsedTransaction? {
        val amount = extractAmount(text, pattern?.amountRegex) ?: return null
        val direction = detectDirection(text, pattern)
        val merchant = pattern?.merchantRegex?.let { regex ->
            runCatching {
                Regex(regex, RegexOption.IGNORE_CASE).find(text)?.groupValues?.getOrNull(1)
            }.getOrNull()
        }
        return ParsedTransaction(
            amount = amount,
            direction = direction,
            merchant = merchant,
            source = source,
            rawText = text
        )
    }

    fun parseWithDefaults(text: String, source: String): ParsedTransaction? {
        return parse(text, source, null)
    }

    private fun extractAmount(text: String, customRegex: String?): Double? {
        if (customRegex != null) {
            runCatching {
                val match = Regex(customRegex, RegexOption.IGNORE_CASE).find(text)
                val amountStr = match?.groupValues?.getOrNull(1) ?: match?.value
                return amountStr?.let { parseAmountString(it) }
            }
        }

        val defaultPatterns = listOf(
            Regex("""(?:Rs\.?|PKR|₨)\s*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
            Regex("""(?:amount|amt)\s*[:\s]*([\d,]+(?:\.\d{1,2})?)""", RegexOption.IGNORE_CASE),
            Regex("""([\d,]+(?:\.\d{1,2})?)\s*(?:Rs\.?|PKR|₨)""", RegexOption.IGNORE_CASE),
            Regex("""\b([\d,]+\.\d{2})\b""")
        )

        for (pattern in defaultPatterns) {
            val match = pattern.find(text) ?: continue
            val amountStr = match.groupValues.getOrNull(1) ?: match.value
            parseAmountString(amountStr)?.let { return it }
        }
        return null
    }

    private fun parseAmountString(raw: String): Double? {
        val cleaned = raw.replace(",", "").trim()
        return cleaned.toDoubleOrNull()?.takeIf { it > 0 }
    }

    private fun detectDirection(text: String, pattern: ParserPattern?): TransactionDirection {
        val lower = text.lowercase()
        val debitKeywords = (pattern?.debitKeywords ?: "debited,paid,sent,withdrawn,spent,purchase")
            .split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }
        val creditKeywords = (pattern?.creditKeywords ?: "credited,received,deposited,refund")
            .split(",").map { it.trim().lowercase() }.filter { it.isNotEmpty() }

        val debitScore = debitKeywords.count { lower.contains(it) }
        val creditScore = creditKeywords.count { lower.contains(it) }

        return when {
            creditScore > debitScore -> TransactionDirection.RECEIVED
            else -> TransactionDirection.SPENT
        }
    }

    fun matchesSmsSender(sender: String, pattern: ParserPattern): Boolean {
        val senderPattern = pattern.smsSenderPattern ?: return false
        return runCatching {
            Regex(senderPattern, RegexOption.IGNORE_CASE).containsMatchIn(sender)
        }.getOrDefault(false)
    }
}
