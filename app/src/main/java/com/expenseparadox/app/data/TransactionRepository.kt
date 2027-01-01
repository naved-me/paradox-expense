package com.expenseparadox.app.data

import android.content.Context
import android.net.Uri
import android.provider.Telephony
import com.expenseparadox.app.sms.IndianSmsParser
import com.expenseparadox.app.widget.BudgetWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.ZoneId

class TransactionRepository(private val context: Context) {

    private val db = AppDatabase.getInstance(context)
    private val categoryDao = db.categoryDao()
    private val ruleDao = db.merchantRuleDao()
    private val txDao = db.transactionDao()
    private val budgetDao = db.budgetConfigDao()

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()
    fun observeRules(): Flow<List<MerchantRuleEntity>> = ruleDao.observeAll()
    fun observeAllTransactions(): Flow<List<TransactionEntity>> = txDao.observeAllActive()
    fun observeBudgetConfig(): Flow<BudgetConfigEntity?> = budgetDao.observeConfig()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        AppDatabase.seedDefaults(db)
    }

    suspend fun getBudgetSummary(): BudgetSummary = withContext(Dispatchers.IO) {
        ensureSeeded()
        val config = budgetDao.getConfig() ?: BudgetConfigEntity()
        val today = LocalDate.now()
        val (cycleStart, cycleEnd) = BudgetCalculator.currentCycleBounds(today, config.cycleStartDay)
        val zone = ZoneId.systemDefault()
        val startMs = cycleStart.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = cycleEnd.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        val debits = txDao.getDebitsInRange(startMs, endMs)
        BudgetCalculator.compute(config, debits, today = today)
    }

    suspend fun getMiscCount(): Int = withContext(Dispatchers.IO) {
        ensureSeeded()
        val miscId = categoryDao.getMiscCategory()?.id ?: 1L
        txDao.countMisc(miscId)
    }

    companion object {
        private val ingestMutex = Mutex()
    }

    suspend fun ingestSingleSms(
        address: String,
        body: String,
        timestamp: Long,
        source: TxSource = TxSource.SMS
    ): Boolean =
        withContext(Dispatchers.IO) {
            ingestMutex.withLock {
                ingestSingleSmsLocked(address, body, timestamp, source)
            }
        }

    private suspend fun ingestSingleSmsLocked(
        address: String,
        body: String,
        timestamp: Long,
        source: TxSource = TxSource.SMS
    ): Boolean {
        ensureSeeded()
        val parsed = IndianSmsParser.parse(address, body) ?: return false

        // Deduplicate: same amount + type within ±3 minutes (handles Bank + UPI double SMS & re-syncs)
        val windowMs = 180_000L
        val dupCount = txDao.countDuplicate(
            amount = parsed.amount,
            type = parsed.type.name,
            minTs = timestamp - windowMs,
            maxTs = timestamp + windowMs
        )
        if (dupCount > 0) return false

        val categoryId = resolveCategoryId(parsed.merchantNormalized, parsed.snippet)
        val tx = TransactionEntity(
            amount = parsed.amount,
            type = parsed.type.name,
            merchantRaw = parsed.merchantRaw,
            merchantNormalized = parsed.merchantNormalized,
            accountHint = parsed.accountHint,
            smsBodySnippet = parsed.snippet,
            smsAddress = address,
            smsTimestamp = timestamp,
            categoryId = categoryId,
            source = source.name
        )
        txDao.insert(tx)
        BudgetWidgetUpdater.refresh(context)
        return true
    }

    /**
     * Scans SMS inbox for any transactions since last synced SMS (or last 30 days on first run).
     */
    suspend fun syncSmsInbox(lookbackDaysOnFirstRun: Int = 30): Int = withContext(Dispatchers.IO) {
        ingestMutex.withLock {
            ensureSeeded()
            val lastTs = txDao.getLastSmsTimestamp()
            val defaultStart = System.currentTimeMillis() - lookbackDaysOnFirstRun * 24L * 60L * 60L * 1000L
            val sinceTs = if (lastTs != null) (lastTs - 60_000L).coerceAtLeast(0L) else defaultStart

            var imported = 0
            val uri: Uri = Telephony.Sms.Inbox.CONTENT_URI
            val projection = arrayOf(
                Telephony.Sms.ADDRESS,
                Telephony.Sms.BODY,
                Telephony.Sms.DATE
            )
            val selection = "${Telephony.Sms.DATE} >= ?"
            val selectionArgs = arrayOf(sinceTs.toString())
            val sortOrder = "${Telephony.Sms.DATE} ASC"

            context.contentResolver.query(uri, projection, selection, selectionArgs, sortOrder)?.use { cursor ->
                val addrIdx = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val bodyIdx = cursor.getColumnIndex(Telephony.Sms.BODY)
                val dateIdx = cursor.getColumnIndex(Telephony.Sms.DATE)
                while (cursor.moveToNext()) {
                    val address = if (addrIdx >= 0) cursor.getString(addrIdx).orEmpty() else ""
                    val body = if (bodyIdx >= 0) cursor.getString(bodyIdx).orEmpty() else ""
                    val date = if (dateIdx >= 0) cursor.getLong(dateIdx) else System.currentTimeMillis()
                    if (ingestSingleSmsLocked(address, body, date)) {
                        imported++
                    }
                }
            }
            if (imported > 0) {
                BudgetWidgetUpdater.refresh(context)
            }
            imported
        }
    }

    private suspend fun resolveCategoryId(merchantNormalized: String, snippet: String): Long {
        val rules = ruleDao.getAll()
        val matchedRule = rules.firstOrNull { rule ->
            merchantNormalized.contains(rule.pattern) || snippet.uppercase().contains(rule.pattern)
        }
        if (matchedRule != null) return matchedRule.categoryId

        val categories = categoryDao.getAll()
        val guessedName = IndianSmsParser.guessDefaultCategoryName(merchantNormalized, snippet)
        if (guessedName != null) {
            val cat = categories.firstOrNull { it.name.equals(guessedName, ignoreCase = true) }
            if (cat != null) return cat.id
        }

        return categories.firstOrNull { it.isMisc }?.id ?: 1L
    }

    suspend fun assignCategory(
        tx: TransactionEntity,
        newCategoryId: Long,
        rememberRule: Boolean,
        applyToOtherMisc: Boolean = true
    ) = withContext(Dispatchers.IO) {
        txDao.updateCategory(tx.id, newCategoryId)
        val miscId = categoryDao.getMiscCategory()?.id ?: 1L

        if (rememberRule && tx.merchantNormalized.isNotBlank() && newCategoryId != miscId) {
            ruleDao.upsert(
                MerchantRuleEntity(
                    pattern = tx.merchantNormalized,
                    categoryId = newCategoryId
                )
            )
            if (applyToOtherMisc) {
                txDao.reassignMatchingMisc(miscId, tx.merchantNormalized, newCategoryId)
            }
        }
        BudgetWidgetUpdater.refresh(context)
    }

    suspend fun updateTransaction(
        tx: TransactionEntity,
        newAmount: Double,
        newType: TxType,
        newMerchant: String,
        newCategoryId: Long,
        rememberRule: Boolean,
        applyToOtherMisc: Boolean = true
    ) = withContext(Dispatchers.IO) {
        val cleanMerchant = newMerchant.trim().ifBlank { tx.merchantRaw }
        val normalized = IndianSmsParser.normalizeMerchant(cleanMerchant)
        txDao.updateDetails(
            txId = tx.id,
            amount = newAmount,
            type = newType.name,
            merchantRaw = cleanMerchant,
            merchantNormalized = normalized,
            categoryId = newCategoryId
        )
        val miscId = categoryDao.getMiscCategory()?.id ?: 1L
        val ruleKey = tx.merchantNormalized.ifBlank { normalized }
        if (rememberRule && ruleKey.isNotBlank() && newCategoryId != miscId) {
            ruleDao.upsert(
                MerchantRuleEntity(
                    pattern = ruleKey,
                    categoryId = newCategoryId
                )
            )
            if (applyToOtherMisc) {
                txDao.reassignMatchingMisc(miscId, ruleKey, newCategoryId)
            }
        }
        BudgetWidgetUpdater.refresh(context)
    }

    suspend fun addManualTransaction(
        amount: Double,
        type: TxType,
        merchant: String,
        categoryId: Long
    ) = withContext(Dispatchers.IO) {
        ensureSeeded()
        val cleanMerchant = merchant.trim().ifBlank { "Manual Entry" }
        val tx = TransactionEntity(
            amount = amount,
            type = type.name,
            merchantRaw = cleanMerchant,
            merchantNormalized = IndianSmsParser.normalizeMerchant(cleanMerchant),
            smsTimestamp = System.currentTimeMillis(),
            categoryId = categoryId,
            source = TxSource.MANUAL.name
        )
        txDao.insert(tx)
        BudgetWidgetUpdater.refresh(context)
    }

    suspend fun deleteTransaction(txId: Long) = withContext(Dispatchers.IO) {
        txDao.softDelete(txId)
        BudgetWidgetUpdater.refresh(context)
    }

    suspend fun updateBudget(monthlyBudget: Double, cycleStartDay: Int) = withContext(Dispatchers.IO) {
        budgetDao.upsert(
            BudgetConfigEntity(
                id = 1,
                monthlyBudget = monthlyBudget.coerceAtLeast(0.0),
                cycleStartDay = cycleStartDay.coerceIn(1, 28)
            )
        )
        BudgetWidgetUpdater.refresh(context)
    }

    suspend fun addCategory(name: String) = withContext(Dispatchers.IO) {
        val trimmed = name.trim()
        if (trimmed.isNotEmpty()) {
            categoryDao.insert(CategoryEntity(name = trimmed, isMisc = false))
        }
    }

    suspend fun deleteCategory(categoryId: Long) = withContext(Dispatchers.IO) {
        val miscId = categoryDao.getMiscCategory()?.id ?: 1L
        if (categoryId != miscId) {
            txDao.moveCategoryToMisc(categoryId, miscId)
            categoryDao.deleteById(categoryId)
            BudgetWidgetUpdater.refresh(context)
        }
    }

    suspend fun deleteRule(ruleId: Long) = withContext(Dispatchers.IO) {
        ruleDao.deleteById(ruleId)
    }
}
