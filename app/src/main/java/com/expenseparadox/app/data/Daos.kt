package com.expenseparadox.app.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY isMisc DESC, sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY isMisc DESC, sortOrder ASC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Query("SELECT * FROM categories WHERE isMisc = 1 LIMIT 1")
    suspend fun getMiscCategory(): CategoryEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(items: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(item: CategoryEntity): Long

    @Query("DELETE FROM categories WHERE id = :id AND isMisc = 0")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun forceDeleteById(id: Long)
}

@Dao
interface MerchantRuleDao {
    @Query("SELECT * FROM merchant_rules ORDER BY LENGTH(pattern) DESC, createdAt DESC")
    fun observeAll(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules ORDER BY LENGTH(pattern) DESC")
    suspend fun getAll(): List<MerchantRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(rule: MerchantRuleEntity): Long

    @Query("DELETE FROM merchant_rules WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE merchant_rules SET categoryId = :toCategoryId WHERE categoryId = :fromCategoryId")
    suspend fun reassignCategory(fromCategoryId: Long, toCategoryId: Long)
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions WHERE isDeleted = 0 ORDER BY smsTimestamp DESC")
    fun observeAllActive(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions WHERE isDeleted = 0 AND categoryId = :miscCategoryId ORDER BY smsTimestamp DESC")
    fun observeMisc(miscCategoryId: Long): Flow<List<TransactionEntity>>

    @Query("SELECT COUNT(*) FROM transactions WHERE isDeleted = 0 AND categoryId = :miscCategoryId")
    suspend fun countMisc(miscCategoryId: Long): Int

    @Query(
        "SELECT * FROM transactions WHERE isDeleted = 0 AND type = 'DEBIT' " +
            "AND smsTimestamp >= :startMs AND smsTimestamp <= :endMs"
    )
    suspend fun getDebitsInRange(startMs: Long, endMs: Long): List<TransactionEntity>

    @Query(
        "SELECT COUNT(*) FROM transactions WHERE isDeleted = 0 " +
            "AND amount = :amount AND type = :type " +
            "AND smsTimestamp BETWEEN :minTs AND :maxTs"
    )
    suspend fun countDuplicate(amount: Double, type: String, minTs: Long, maxTs: Long): Int

    @Query("SELECT MAX(smsTimestamp) FROM transactions WHERE source = 'SMS'")
    suspend fun getLastSmsTimestamp(): Long?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insert(tx: TransactionEntity): Long

    @Update
    suspend fun update(tx: TransactionEntity)

    @Query("UPDATE transactions SET categoryId = :categoryId WHERE id = :txId")
    suspend fun updateCategory(txId: Long, categoryId: Long)

    @Query(
        "UPDATE transactions SET amount = :amount, type = :type, merchantRaw = :merchantRaw, " +
            "merchantNormalized = :merchantNormalized, categoryId = :categoryId WHERE id = :txId"
    )
    suspend fun updateDetails(
        txId: Long,
        amount: Double,
        type: String,
        merchantRaw: String,
        merchantNormalized: String,
        categoryId: Long
    )

    @Query(
        "UPDATE transactions SET categoryId = :categoryId " +
            "WHERE categoryId = :miscCategoryId AND merchantNormalized = :merchantNormalized AND isDeleted = 0"
    )
    suspend fun reassignMatchingMisc(
        miscCategoryId: Long,
        merchantNormalized: String,
        categoryId: Long
    ): Int

    @Query("UPDATE transactions SET categoryId = :miscCategoryId WHERE categoryId = :deletedCategoryId")
    suspend fun moveCategoryToMisc(deletedCategoryId: Long, miscCategoryId: Long)

    @Query("UPDATE transactions SET categoryId = :toCategoryId WHERE categoryId = :fromCategoryId")
    suspend fun reassignCategory(fromCategoryId: Long, toCategoryId: Long)

    @Query("UPDATE transactions SET isDeleted = 1 WHERE id = :txId")
    suspend fun softDelete(txId: Long)
}

@Dao
interface BudgetConfigDao {
    @Query("SELECT * FROM budget_config WHERE id = 1")
    fun observeConfig(): Flow<BudgetConfigEntity?>

    @Query("SELECT * FROM budget_config WHERE id = 1")
    suspend fun getConfig(): BudgetConfigEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(config: BudgetConfigEntity)
}
