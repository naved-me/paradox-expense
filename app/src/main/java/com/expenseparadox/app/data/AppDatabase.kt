package com.expenseparadox.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

@Database(
    entities = [
        CategoryEntity::class,
        MerchantRuleEntity::class,
        TransactionEntity::class,
        BudgetConfigEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun merchantRuleDao(): MerchantRuleDao
    abstract fun transactionDao(): TransactionDao
    abstract fun budgetConfigDao(): BudgetConfigDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val seedMutex = Mutex()

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Reassign transactions & rules from duplicate category rows to the canonical (lowest id) row
                db.execSQL(
                    """
                    UPDATE transactions SET categoryId = (
                        SELECT MIN(c2.id) FROM categories c2
                        JOIN categories c1 ON LOWER(c1.name) = LOWER(c2.name)
                        WHERE c1.id = transactions.categoryId
                    ) WHERE categoryId IN (SELECT id FROM categories)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    UPDATE merchant_rules SET categoryId = (
                        SELECT MIN(c2.id) FROM categories c2
                        JOIN categories c1 ON LOWER(c1.name) = LOWER(c2.name)
                        WHERE c1.id = merchant_rules.categoryId
                    ) WHERE categoryId IN (SELECT id FROM categories)
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM categories WHERE id NOT IN (
                        SELECT MIN(id) FROM categories GROUP BY LOWER(name)
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS index_categories_name ON categories (name)"
                )
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Remove duplicate SMS transactions (same amount, type, and timestamp within 3 min)
                db.execSQL(
                    """
                    DELETE FROM transactions WHERE source = 'SMS' AND id NOT IN (
                        SELECT MIN(id) FROM transactions
                        WHERE source = 'SMS'
                        GROUP BY amount, type, smsTimestamp
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    DELETE FROM transactions WHERE source = 'SMS' AND EXISTS (
                        SELECT 1 FROM transactions t2
                        WHERE t2.source = 'SMS'
                          AND t2.id < transactions.id
                          AND t2.amount = transactions.amount
                          AND t2.type = transactions.type
                          AND ABS(t2.smsTimestamp - transactions.smsTimestamp) <= 180000
                    )
                    """.trimIndent()
                )
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    "UPDATE categories SET name = 'Unknown' WHERE isMisc = 1 AND LOWER(name) = 'misc'"
                )
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "expense_paradox.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .build()
                    .also { INSTANCE = it }
            }
        }

        suspend fun seedDefaults(db: AppDatabase) {
            seedMutex.withLock {
                val catDao = db.categoryDao()
                val existing = catDao.getAll()
                // Extra safety: merge any duplicates if somehow present
                val byLowerName = existing.groupBy { it.name.lowercase() }
                for ((_, group) in byLowerName) {
                    if (group.size > 1) {
                        val keep = group.minBy { it.id }
                        for (dup in group) {
                            if (dup.id != keep.id) {
                                db.transactionDao().reassignCategory(dup.id, keep.id)
                                db.merchantRuleDao().reassignCategory(dup.id, keep.id)
                                catDao.forceDeleteById(dup.id)
                            }
                        }
                    }
                }

                if (catDao.getAll().isEmpty()) {
                    catDao.insertAll(
                        listOf(
                            CategoryEntity(id = 1, name = "Unknown", isMisc = true, colorHex = 0xFF78909C, sortOrder = 0),
                            CategoryEntity(name = "Food", isMisc = false, colorHex = 0xFFE65100, sortOrder = 1),
                            CategoryEntity(name = "Groceries", isMisc = false, colorHex = 0xFF2E7D32, sortOrder = 2),
                            CategoryEntity(name = "Travel", isMisc = false, colorHex = 0xFF1565C0, sortOrder = 3),
                            CategoryEntity(name = "Bills & Utilities", isMisc = false, colorHex = 0xFF6A1B9A, sortOrder = 4),
                            CategoryEntity(name = "Shopping", isMisc = false, colorHex = 0xFFC2185B, sortOrder = 5),
                            CategoryEntity(name = "Health", isMisc = false, colorHex = 0xFF00838F, sortOrder = 6),
                            CategoryEntity(name = "Entertainment", isMisc = false, colorHex = 0xFFF9A825, sortOrder = 7),
                            CategoryEntity(name = "Transfers", isMisc = false, colorHex = 0xFF455A64, sortOrder = 8)
                        )
                    )
                }

                val budgetDao = db.budgetConfigDao()
                if (budgetDao.getConfig() == null) {
                    budgetDao.upsert(BudgetConfigEntity(id = 1, monthlyBudget = 20000.0, cycleStartDay = 1))
                }
            }
        }
    }
}
