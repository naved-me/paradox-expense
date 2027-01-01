package com.expenseparadox.app.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.expenseparadox.app.data.BudgetCalculator
import com.expenseparadox.app.data.BudgetConfigEntity
import com.expenseparadox.app.data.BudgetSummary
import com.expenseparadox.app.data.CategoryEntity
import com.expenseparadox.app.data.MerchantRuleEntity
import com.expenseparadox.app.data.TransactionEntity
import com.expenseparadox.app.data.TransactionRepository
import com.expenseparadox.app.data.TxType
import com.expenseparadox.app.widget.BudgetWidgetUpdater
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.ZoneId

data class AppUiState(
    val categories: List<CategoryEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val cycleTransactions: List<TransactionEntity> = emptyList(),
    val miscTransactions: List<TransactionEntity> = emptyList(),
    val rules: List<MerchantRuleEntity> = emptyList(),
    val budgetConfig: BudgetConfigEntity = BudgetConfigEntity(),
    val budgetSummary: BudgetSummary? = null,
    val cycleOffset: Int = 0,
    val statusMessage: String? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val appAccent: AppAccent = AppAccent.OCEAN,
    val customAccentHex: Long = 0xFFE11D48,
    val widgetOpacity: Int = 95
)

class MainViewModel(application: Application) : AndroidViewModel(application) {
    private val repo = TransactionRepository(application)
    private val statusMsg = MutableStateFlow<String?>(null)
    private val themeModeFlow = MutableStateFlow(ThemePrefs.load(application))
    private val appAccentFlow = MutableStateFlow(ThemePrefs.loadAccent(application))
    private val customAccentHexFlow = MutableStateFlow(ThemePrefs.loadCustomAccentHex(application))
    private val widgetOpacityFlow = MutableStateFlow(ThemePrefs.loadWidgetOpacity(application))
    private val cycleOffsetFlow = MutableStateFlow(0)

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
        }
    }

    val uiState: StateFlow<AppUiState> = combine(
        repo.observeCategories(),
        repo.observeAllTransactions(),
        repo.observeRules(),
        repo.observeBudgetConfig(),
        statusMsg,
        themeModeFlow,
        appAccentFlow,
        customAccentHexFlow,
        widgetOpacityFlow,
        cycleOffsetFlow
    ) { args ->
        @Suppress("UNCHECKED_CAST")
        val categories = args[0] as List<CategoryEntity>
        @Suppress("UNCHECKED_CAST")
        val txs = args[1] as List<TransactionEntity>
        @Suppress("UNCHECKED_CAST")
        val rules = args[2] as List<MerchantRuleEntity>
        val configOpt = args[3] as BudgetConfigEntity?
        val status = args[4] as String?
        val themeMode = args[5] as ThemeMode
        val appAccent = args[6] as AppAccent
        val customAccentHex = args[7] as Long
        val widgetOpacity = args[8] as Int
        val cycleOffset = args[9] as Int
        val config = configOpt ?: BudgetConfigEntity()
        val miscId = categories.firstOrNull { it.isMisc }?.id ?: 1L
        val miscTxs = txs.filter { it.categoryId == miscId }

        val today = LocalDate.now()
        val (cycleStart, cycleEnd) = BudgetCalculator.cycleBoundsForOffset(
            today,
            config.cycleStartDay,
            cycleOffset
        )
        val zone = ZoneId.systemDefault()
        val startMs = cycleStart.atStartOfDay(zone).toInstant().toEpochMilli()
        val endMs = cycleEnd.plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli() - 1
        val cycleTxs = txs.filter { it.smsTimestamp in startMs..endMs }
        val debitsInCycle = cycleTxs.filter { it.type == TxType.DEBIT.name }
        val creditsInCycle = cycleTxs.filter { it.type == TxType.CREDIT.name }
        val baseSummary = BudgetCalculator.compute(config, debitsInCycle, creditsInCycle, today)
        val summary = baseSummary.copy(cycleStart = cycleStart, cycleEnd = cycleEnd)

        AppUiState(
            categories = categories,
            transactions = txs,
            cycleTransactions = cycleTxs,
            miscTransactions = miscTxs,
            rules = rules,
            budgetConfig = config,
            budgetSummary = summary,
            cycleOffset = cycleOffset,
            statusMessage = status,
            themeMode = themeMode,
            appAccent = appAccent,
            customAccentHex = customAccentHex,
            widgetOpacity = widgetOpacity
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = AppUiState()
    )

    fun syncSms(lookbackDays: Int = 30) {
        viewModelScope.launch {
            val count = runCatching { repo.syncSmsInbox(lookbackDays) }.getOrElse { -1 }
            statusMsg.value = when {
                count < 0 -> "Failed to read SMS (check permission)"
                count == 0 -> "SMS up to date (0 new)"
                else -> "Imported $count new transaction(s) from SMS"
            }
        }
    }

    fun assignCategory(tx: TransactionEntity, categoryId: Long, rememberRule: Boolean) {
        viewModelScope.launch {
            repo.assignCategory(tx, categoryId, rememberRule)
            statusMsg.value = if (rememberRule) {
                "Updated & saved rule for ${tx.merchantRaw}"
            } else {
                "Updated category"
            }
        }
    }

    fun updateTransaction(
        tx: TransactionEntity,
        newAmount: Double,
        newType: TxType,
        newMerchant: String,
        newCategoryId: Long,
        rememberRule: Boolean
    ) {
        viewModelScope.launch {
            repo.updateTransaction(tx, newAmount, newType, newMerchant, newCategoryId, rememberRule)
            statusMsg.value = if (rememberRule) {
                "Updated & saved rule for $newMerchant"
            } else {
                "Transaction updated"
            }
        }
    }

    fun addManual(amount: Double, type: TxType, merchant: String, categoryId: Long) {
        viewModelScope.launch {
            repo.addManualTransaction(amount, type, merchant, categoryId)
            statusMsg.value = "Added manual transaction"
        }
    }

    fun deleteTransaction(txId: Long) {
        viewModelScope.launch {
            repo.deleteTransaction(txId)
        }
    }

    fun updateBudget(monthlyBudget: Double, cycleStartDay: Int) {
        viewModelScope.launch {
            repo.updateBudget(monthlyBudget, cycleStartDay)
            statusMsg.value = "Budget updated"
        }
    }

    fun addCategory(name: String) {
        viewModelScope.launch {
            repo.addCategory(name)
        }
    }

    fun deleteCategory(categoryId: Long) {
        viewModelScope.launch {
            repo.deleteCategory(categoryId)
        }
    }

    fun deleteRule(ruleId: Long) {
        viewModelScope.launch {
            repo.deleteRule(ruleId)
        }
    }

    fun testSampleSms(sampleBody: String) {
        viewModelScope.launch {
            val added = repo.ingestSingleSms("TEST-BANK", sampleBody, System.currentTimeMillis())
            statusMsg.value = if (added) "Parsed & added sample SMS" else "Ignored (not a valid txn or duplicate)"
        }
    }

    fun clearStatus() {
        statusMsg.value = null
    }

    fun setThemeMode(mode: ThemeMode) {
        ThemePrefs.save(getApplication(), mode)
        themeModeFlow.value = mode
    }

    fun setAppAccent(accent: AppAccent) {
        ThemePrefs.saveAccent(getApplication(), accent)
        appAccentFlow.value = accent
    }

    fun setCustomAccentHex(hex: Long) {
        ThemePrefs.saveCustomAccentHex(getApplication(), hex)
        ThemePrefs.saveAccent(getApplication(), AppAccent.CUSTOM)
        customAccentHexFlow.value = hex
        appAccentFlow.value = AppAccent.CUSTOM
    }

    fun setWidgetOpacity(opacity: Int) {
        val clamped = opacity.coerceIn(0, 100)
        ThemePrefs.saveWidgetOpacity(getApplication(), clamped)
        widgetOpacityFlow.value = clamped
        BudgetWidgetUpdater.refresh(getApplication())
    }

    fun prevCycle() {
        cycleOffsetFlow.value = (cycleOffsetFlow.value - 1).coerceAtLeast(-24)
    }

    fun nextCycle() {
        cycleOffsetFlow.value = (cycleOffsetFlow.value + 1).coerceAtMost(0)
    }
}
