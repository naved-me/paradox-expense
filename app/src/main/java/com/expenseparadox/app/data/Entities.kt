package com.expenseparadox.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

enum class TxType {
    DEBIT,
    CREDIT
}

enum class TxSource {
    SMS,
    NOTIFICATION,
    MANUAL
}

@Entity(
    tableName = "categories",
    indices = [Index(value = ["name"], unique = true)]
)
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val isMisc: Boolean = false,
    val colorHex: Long = 0xFF607D8B,
    val sortOrder: Int = 100
)

@Entity(
    tableName = "merchant_rules",
    indices = [Index(value = ["pattern"], unique = true)]
)
data class MerchantRuleEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val pattern: String,
    val categoryId: Long,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["smsTimestamp"]),
        Index(value = ["categoryId"])
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val amount: Double,
    val type: String, // DEBIT or CREDIT
    val merchantRaw: String,
    val merchantNormalized: String,
    val accountHint: String = "",
    val smsBodySnippet: String = "",
    val smsAddress: String = "",
    val smsTimestamp: Long,
    val categoryId: Long,
    val source: String = TxSource.SMS.name,
    val isDeleted: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "budget_config")
data class BudgetConfigEntity(
    @PrimaryKey val id: Int = 1,
    val monthlyBudget: Double = 20000.0,
    val cycleStartDay: Int = 1
)
