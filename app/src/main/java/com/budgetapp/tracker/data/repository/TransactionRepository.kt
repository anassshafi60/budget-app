package com.budgetapp.tracker.data.repository

import com.budgetapp.tracker.data.dao.CategoryTotal
import com.budgetapp.tracker.data.dao.MonthTotal
import com.budgetapp.tracker.data.dao.ParserPatternDao
import com.budgetapp.tracker.data.dao.TransactionDao
import com.budgetapp.tracker.data.entity.ParserPattern
import com.budgetapp.tracker.data.entity.Transaction
import com.budgetapp.tracker.data.entity.TransactionDirection
import com.budgetapp.tracker.data.parser.ParsedTransaction
import com.budgetapp.tracker.data.parser.ParserDebugLog
import com.budgetapp.tracker.data.parser.TransactionParser
import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class TransactionRepository(
    private val transactionDao: TransactionDao,
    private val parserPatternDao: ParserPatternDao
) {

    fun getAllTransactions(): Flow<List<Transaction>> = transactionDao.getAllTransactions()

    fun getFilteredTransactions(
        query: String,
        category: String,
        startTime: Long,
        endTime: Long
    ): Flow<List<Transaction>> = transactionDao.getFilteredTransactions(
        query, category, startTime, endTime
    )

    fun getAllCategories(): Flow<List<String>> = transactionDao.getAllCategories()

    suspend fun getTransaction(id: Long): Transaction? = transactionDao.getById(id)

    suspend fun insertTransaction(transaction: Transaction): Long =
        transactionDao.insert(transaction)

    suspend fun updateTransaction(transaction: Transaction) =
        transactionDao.update(transaction)

    suspend fun deleteTransaction(transaction: Transaction) =
        transactionDao.delete(transaction)

    suspend fun saveDetectedTransaction(
        parsed: ParsedTransaction,
        pendingPurpose: Boolean = true
    ): Long {
        val transaction = Transaction(
            amount = parsed.amount,
            direction = parsed.direction,
            source = parsed.source,
            category = Transaction.DEFAULT_CATEGORY,
            merchant = parsed.merchant,
            rawText = parsed.rawText,
            pendingPurpose = pendingPurpose,
            isManual = false
        )
        return transactionDao.insert(transaction)
    }

    suspend fun assignCategory(transactionId: Long, category: String, note: String? = null) {
        val existing = transactionDao.getById(transactionId) ?: return
        transactionDao.update(
            existing.copy(
                category = category.ifBlank { Transaction.DEFAULT_CATEGORY },
                note = note ?: existing.note,
                pendingPurpose = false
            )
        )
    }

    suspend fun parseNotification(packageName: String, text: String, appLabel: String): ParsedTransaction? {
        val pattern = parserPatternDao.findByPackage(packageName)
            ?: parserPatternDao.getEnabledPatterns().firstOrNull { it.packageName == packageName }
        val source = pattern?.sourceName ?: appLabel
        val withPattern = TransactionParser.parse(text, source, pattern)
        if (withPattern != null) {
            ParserDebugLog.logParseResult(
                channel = "notification",
                matchLabel = ParserDebugLog.notificationMatchLabel(pattern, usedCustomPattern = true, parsed = withPattern),
                result = withPattern
            )
            return withPattern
        }
        val withDefaults = TransactionParser.parseWithDefaults(text, source)
        ParserDebugLog.logParseResult(
            channel = "notification",
            matchLabel = ParserDebugLog.notificationMatchLabel(pattern, usedCustomPattern = false, parsed = withDefaults),
            result = withDefaults
        )
        return withDefaults
    }

    suspend fun parseSms(sender: String, body: String): ParsedTransaction? {
        val patterns = parserPatternDao.getEnabledPatterns()
        val pattern = patterns.firstOrNull { TransactionParser.matchesSmsSender(sender, it) }
        val source = pattern?.sourceName ?: sender
        val withPattern = TransactionParser.parse(body, source, pattern)
        if (withPattern != null) {
            ParserDebugLog.logParseResult(
                channel = "sms",
                matchLabel = ParserDebugLog.smsMatchLabel(pattern, usedCustomPattern = true, parsed = withPattern),
                result = withPattern
            )
            return withPattern
        }
        val withDefaults = TransactionParser.parseWithDefaults(body, source)
        ParserDebugLog.logParseResult(
            channel = "sms",
            matchLabel = ParserDebugLog.smsMatchLabel(pattern, usedCustomPattern = false, parsed = withDefaults),
            result = withDefaults
        )
        return withDefaults
    }

    // --- Reports ---

    suspend fun getWeeklySpending(): WeeklyReport {
        val cal = Calendar.getInstance()
        val thisWeekEnd = cal.timeInMillis
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val thisWeekStart = cal.timeInMillis

        val thisWeekTotal = transactionDao.getTotalInRange(
            TransactionDirection.SPENT, thisWeekStart, thisWeekEnd
        )

        cal.add(Calendar.WEEK_OF_YEAR, -1)
        val prevWeekStart = cal.timeInMillis
        cal.add(Calendar.WEEK_OF_YEAR, 1)
        cal.add(Calendar.MILLISECOND, -1)
        val prevWeekEnd = cal.timeInMillis
        cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val actualPrevWeekStart = cal.timeInMillis

        val prevWeekTotal = transactionDao.getTotalInRange(
            TransactionDirection.SPENT, actualPrevWeekStart, prevWeekEnd
        )

        val changePercent = if (prevWeekTotal > 0) {
            ((thisWeekTotal - prevWeekTotal) / prevWeekTotal) * 100
        } else if (thisWeekTotal > 0) 100.0 else 0.0

        return WeeklyReport(thisWeekTotal, prevWeekTotal, changePercent)
    }

    suspend fun getMonthlyReport(): MonthlyReport {
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis

        val thisMonthTotal = transactionDao.getTotalInRange(
            TransactionDirection.SPENT, start, end
        )
        val byCategory = transactionDao.getSpendingByCategory(start, end)

        cal.add(Calendar.MONTH, -1)
        val prevStart = cal.timeInMillis
        cal.add(Calendar.MONTH, 1)
        cal.add(Calendar.MILLISECOND, -1)
        val prevEnd = cal.timeInMillis
        cal.set(Calendar.DAY_OF_MONTH, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val actualPrevStart = cal.timeInMillis

        val prevMonthTotal = transactionDao.getTotalInRange(
            TransactionDirection.SPENT, actualPrevStart, prevEnd
        )

        val changePercent = if (prevMonthTotal > 0) {
            ((thisMonthTotal - prevMonthTotal) / prevMonthTotal) * 100
        } else if (thisMonthTotal > 0) 100.0 else 0.0

        return MonthlyReport(thisMonthTotal, prevMonthTotal, changePercent, byCategory)
    }

    suspend fun getYearlyReport(): YearlyReport {
        val cal = Calendar.getInstance()
        val end = cal.timeInMillis
        cal.set(Calendar.DAY_OF_YEAR, 1)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        val start = cal.timeInMillis

        val yearTotal = transactionDao.getTotalInRange(
            TransactionDirection.SPENT, start, end
        )
        val monthly = transactionDao.getMonthlySpending(start, end)
        val topCategories = transactionDao.getSpendingByCategory(start, end).take(5)

        return YearlyReport(yearTotal, monthly, topCategories)
    }

    // --- Parser patterns ---

    fun getAllPatterns(): Flow<List<ParserPattern>> = parserPatternDao.getAllPatterns()

    suspend fun insertPattern(pattern: ParserPattern) = parserPatternDao.insert(pattern)

    suspend fun updatePattern(pattern: ParserPattern) = parserPatternDao.update(pattern)
}

data class WeeklyReport(
    val thisWeek: Double,
    val previousWeek: Double,
    val changePercent: Double
)

data class MonthlyReport(
    val thisMonth: Double,
    val previousMonth: Double,
    val changePercent: Double,
    val byCategory: List<CategoryTotal>
)

data class YearlyReport(
    val yearTotal: Double,
    val monthlyBreakdown: List<MonthTotal>,
    val topCategories: List<CategoryTotal>
)
