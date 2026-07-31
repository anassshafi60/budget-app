package com.budgetapp.tracker.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverter
import androidx.room.TypeConverters
import com.budgetapp.tracker.data.dao.ParserPatternDao
import com.budgetapp.tracker.data.dao.TransactionDao
import com.budgetapp.tracker.data.entity.ParserPattern
import com.budgetapp.tracker.data.entity.Transaction
import com.budgetapp.tracker.data.entity.TransactionDirection

@Database(
    entities = [Transaction::class, ParserPattern::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class BudgetDatabase : RoomDatabase() {

    abstract fun transactionDao(): TransactionDao
    abstract fun parserPatternDao(): ParserPatternDao

    companion object {
        @Volatile
        private var INSTANCE: BudgetDatabase? = null

        fun getInstance(context: Context): BudgetDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    BudgetDatabase::class.java,
                    "budget_tracker.db"
                )
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedDefaultPatternsIfNeeded(context: Context) {
            val dao = getInstance(context).parserPatternDao()
            if (dao.getEnabledPatterns().isNotEmpty()) return
            seedDefaultPatterns(dao)
        }

        private suspend fun seedDefaultPatterns(dao: ParserPatternDao) {
            val defaults = listOf(
            ParserPattern(
                sourceName = "JazzCash",
                packageName = "com.techlogix.mobilinkcustomer",
                smsSenderPattern = "JazzCash|8558",
                amountRegex = """(?:Rs\.?|PKR)\s*([\d,]+(?:\.\d{1,2})?)""",
                merchantRegex = """(?:to|at|for)\s+([A-Za-z0-9\s\-.]+?)(?:\.|,|\s+on|\s+Ref|$)""",
                debitKeywords = "sent,paid,debited,transfer",
                creditKeywords = "received,credited"
            ),
            ParserPattern(
                sourceName = "EasyPaisa",
                packageName = "pk.com.telenor.phoenix",
                smsSenderPattern = "EasyPaisa|3737",
                amountRegex = """(?:Rs\.?|PKR)\s*([\d,]+(?:\.\d{1,2})?)""",
                merchantRegex = """(?:to|at)\s+([A-Za-z0-9\s\-.]+?)(?:\.|,|\s|$)""",
                debitKeywords = "sent,paid,debited",
                creditKeywords = "received,credited"
            ),
            ParserPattern(
                sourceName = "Generic Bank SMS",
                smsSenderPattern = "BANK|HBL|UBL|MCB|ABL|MEEZAN",
                amountRegex = """(?:Rs\.?|PKR|Amount)\s*[:\s]*([\d,]+(?:\.\d{1,2})?)""",
                merchantRegex = """(?:at|from|to)\s+([A-Za-z0-9\s\-.]+?)(?:\.|,|\s|$)""",
                debitKeywords = "debited,withdrawn,paid,purchase",
                creditKeywords = "credited,deposited,received"
            )
            defaults.forEach { dao.insert(it) }
        }
    }
}

class Converters {
    @TypeConverter
    fun fromDirection(value: TransactionDirection): String = value.name

    @TypeConverter
    fun toDirection(value: String): TransactionDirection =
        TransactionDirection.valueOf(value)
}
