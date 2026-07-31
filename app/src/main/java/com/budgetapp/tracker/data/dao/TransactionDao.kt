package com.budgetapp.tracker.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.budgetapp.tracker.data.entity.ParserPattern
import com.budgetapp.tracker.data.entity.Transaction
import com.budgetapp.tracker.data.entity.TransactionDirection
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

    @Query("SELECT * FROM transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<Transaction>>

    @Query("""
        SELECT * FROM transactions
        WHERE (:query = '' OR category LIKE '%' || :query || '%'
            OR source LIKE '%' || :query || '%'
            OR note LIKE '%' || :query || '%'
            OR merchant LIKE '%' || :query || '%')
        AND (:category = '' OR category = :category)
        AND timestamp >= :startTime
        AND timestamp <= :endTime
        ORDER BY timestamp DESC
    """)
    fun getFilteredTransactions(
        query: String,
        category: String,
        startTime: Long,
        endTime: Long
    ): Flow<List<Transaction>>

    @Query("SELECT DISTINCT category FROM transactions ORDER BY category ASC")
    fun getAllCategories(): Flow<List<String>>

    @Query("SELECT * FROM transactions WHERE id = :id")
    suspend fun getById(id: Long): Transaction?

    @Insert
    suspend fun insert(transaction: Transaction): Long

    @Update
    suspend fun update(transaction: Transaction)

    @Delete
    suspend fun delete(transaction: Transaction)

    @Query("""
        SELECT COALESCE(SUM(amount), 0) FROM transactions
        WHERE direction = :direction
        AND timestamp >= :startTime AND timestamp <= :endTime
    """)
    suspend fun getTotalInRange(
        direction: TransactionDirection,
        startTime: Long,
        endTime: Long
    ): Double

    @Query("""
        SELECT category, COALESCE(SUM(amount), 0) as total FROM transactions
        WHERE direction = 'SPENT'
        AND timestamp >= :startTime AND timestamp <= :endTime
        GROUP BY category
        ORDER BY total DESC
    """)
    suspend fun getSpendingByCategory(startTime: Long, endTime: Long): List<CategoryTotal>

    @Query("""
        SELECT strftime('%Y-%m', datetime(timestamp / 1000, 'unixepoch')) as month,
               COALESCE(SUM(amount), 0) as total
        FROM transactions
        WHERE direction = 'SPENT'
        AND timestamp >= :startTime AND timestamp <= :endTime
        GROUP BY month
        ORDER BY month ASC
    """)
    suspend fun getMonthlySpending(startTime: Long, endTime: Long): List<MonthTotal>
}

data class CategoryTotal(
    val category: String,
    val total: Double
)

data class MonthTotal(
    val month: String,
    val total: Double
)

@Dao
interface ParserPatternDao {

    @Query("SELECT * FROM parser_patterns WHERE enabled = 1")
    suspend fun getEnabledPatterns(): List<ParserPattern>

    @Query("SELECT * FROM parser_patterns ORDER BY sourceName ASC")
    fun getAllPatterns(): Flow<List<ParserPattern>>

    @Query("SELECT * FROM parser_patterns WHERE packageName = :packageName AND enabled = 1 LIMIT 1")
    suspend fun findByPackage(packageName: String): ParserPattern?

    @Insert
    suspend fun insert(pattern: ParserPattern): Long

    @Update
    suspend fun update(pattern: ParserPattern)

    @Delete
    suspend fun delete(pattern: ParserPattern)
}
