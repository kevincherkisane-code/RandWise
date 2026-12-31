package com.example.ui.state

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.ai.AnthropicClient
import com.example.core.FinanceCalculator
import com.example.core.Formatters
import com.example.data.db.*
import com.example.data.repository.BudgetRepository
import com.example.data.repository.StatementSaveResult
import com.example.ml.TransactionCategoriser
import com.example.ui.navigation.AppRoute
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.Calendar

data class AppSettingsState(
    val firstRunComplete: Boolean = true,
    val currencySymbol: String = "R",
    val dateFormat: String = "DD/MM/YYYY",
    val darkMode: Boolean = false,
    val accentColor: String = "teal",
    val targetNeedPct: Int = 50,
    val targetWantPct: Int = 30,
    val targetInvestPct: Int = 20,
    val paydayDay: Int = 25,
    val aiEnabled: Boolean = false,
    val aiModel: String = "claude-3-5-sonnet-20241022",
    val aiKeyStorageBackend: String = "OS_KEYSTORE",
    val hasAiKey: Boolean = false,
)

data class ImportStatusState(
    val isImporting: Boolean = false,
    val progressLabel: String = "",
    val lastResult: StatementSaveResult? = null,
)

data class MainUiState(
    val isReady: Boolean = false,
    val currentRoute: AppRoute = AppRoute.DASHBOARD,
    val selectedMonth: String = "2026-12",
    val statements: List<StatementEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val categories: List<CategoryEntity> = emptyList(),
    val keywords: List<CategoryKeywordEntity> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val goals: List<GoalEntity> = emptyList(),
    val investments: List<InvestmentEntity> = emptyList(),
    val netWorthSnapshots: List<NetWorthSnapshotEntity> = emptyList(),
    val creditScores: List<CreditScoreEntity> = emptyList(),
    val householdMembers: List<HouseholdMemberEntity> = emptyList(),
    val aiMessages: List<AiMessageEntity> = emptyList(),
    val auditCount: Int = 0,
    val settings: AppSettingsState = AppSettingsState(),
    val importStatus: ImportStatusState = ImportStatusState(),
    val isAiSending: Boolean = false,
    val aiError: String? = null,
    val onceOffForecastAdjustments: Map<String, Long> = emptyMap(),
    val toastMessage: String? = null,
    val todayIso: String = "2026-12-27",
) {
    val categoryMap: Map<Long, CategoryEntity> get() = categories.associateBy { it.id }

    val availableMonths: List<String>
        get() {
            val months = transactions.map { it.dateIso.take(7) }.distinct().sortedDescending()
            return if (months.isEmpty()) listOf(selectedMonth) else months
        }

    val txInputs: List<FinanceCalculator.TxInput>
        get() {
            val cm = categoryMap
            return transactions.map { tx ->
                val cat = tx.categoryId?.let { cm[it] }
                FinanceCalculator.TxInput(
                    id = tx.id,
                    accountId = tx.accountId,
                    dateIso = tx.dateIso,
                    description = tx.description,
                    amountCents = tx.amountCents,
                    isDebit = tx.isDebit,
                    categoryId = tx.categoryId,
                    categoryName = cat?.name ?: "Uncategorised",
                    bucket = cat?.bucket ?: "WANT",
                    isTransfer = tx.isTransfer,
                )
            }
        }

    val monthSummaries: List<FinanceCalculator.MonthSummary>
        get() = FinanceCalculator.computeMonthSummaries(txInputs, todayIso)

    val activeSummary: FinanceCalculator.MonthSummary
        get() = monthSummaries.firstOrNull { it.monthIso == selectedMonth }
            ?: FinanceCalculator.MonthSummary(
                monthIso = selectedMonth,
                incomeCents = 0L,
                spendingCents = 0L,
                savingsAndInvestCents = 0L,
                netCashFlowCents = 0L,
                trueSavingsRatePct = 0.0,
                netCashFlowRatePct = 0.0,
                needCents = 0L,
                wantCents = 0L,
                investCents = 0L,
                isComplete = false,
            )

    val netWorthTriple: Triple<Long, Long, Long>
        get() = FinanceCalculator.computeNetWorth(
            accounts.map { FinanceCalculator.AccountInput(it.id, it.isLiability, it.currentBalanceCents) },
        )

    val budgetPaceResults: List<FinanceCalculator.BudgetPaceResult>
        get() {
            val cm = categoryMap
            val monthDebits = transactions.filter {
                !it.isTransfer && it.isDebit && it.dateIso.startsWith(selectedMonth)
            }
            val dayOfMonth = if (selectedMonth == todayIso.take(7)) {
                todayIso.substringAfterLast("-").toIntOrNull() ?: 15
            } else {
                FinanceCalculator.daysInMonth(selectedMonth)
            }
            val daysInMonth = FinanceCalculator.daysInMonth(selectedMonth)
            return budgets.map { b ->
                val catName = cm[b.categoryId]?.name ?: "Category"
                val spent = monthDebits.filter { it.categoryId == b.categoryId }.sumOf { it.amountCents }
                FinanceCalculator.computeBudgetPace(b.categoryId, catName, b.monthlyLimitCents, spent, dayOfMonth, daysInMonth)
            }
        }

    val recurringPayments: List<FinanceCalculator.RecurringPaymentItem>
        get() = FinanceCalculator.detectRecurringPayments(txInputs)

    val uncategorisedCount: Int
        get() = transactions.count { it.categorisationSource == "UNCATEGORISED" }

    val lowConfidenceCount: Int
        get() = transactions.count { !it.isManualOverride && it.confidence in 0.01..0.79 }
}

private data class CoreFlowBundle(
    val statements: List<StatementEntity>,
    val accounts: List<AccountEntity>,
    val transactions: List<TransactionEntity>,
    val categories: List<CategoryEntity>,
    val keywords: List<CategoryKeywordEntity>,
)

private data class PlanFlowBundle(
    val budgets: List<BudgetEntity>,
    val goals: List<GoalEntity>,
    val investments: List<InvestmentEntity>,
    val snapshots: List<NetWorthSnapshotEntity>,
    val scores: List<CreditScoreEntity>,
)

private data class MetaFlowBundle(
    val members: List<HouseholdMemberEntity>,
    val settings: List<SettingEntity>,
    val aiMsgs: List<AiMessageEntity>,
    val audits: List<RecategorisationAuditEntity>,
)

class MainViewModel(val repository: BudgetRepository) : ViewModel() {

    private val todayIso: String = run {
        val cal = Calendar.getInstance()
        "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH),
        )
    }

    private val _currentRoute = MutableStateFlow(AppRoute.DASHBOARD)
    private val _selectedMonth = MutableStateFlow(todayIso.take(7))
    private val _importStatus = MutableStateFlow(ImportStatusState())
    private val _isAiSending = MutableStateFlow(false)
    private val _aiError = MutableStateFlow<String?>(null)
    private val _toastMessage = MutableStateFlow<String?>(null)
    private val _onceOff = MutableStateFlow<Map<String, Long>>(emptyMap())
    private val _isReady = MutableStateFlow(false)

    private val coreBundle = combine(
        repository.statements,
        repository.accounts,
        repository.transactions,
        repository.categories,
        repository.keywords,
    ) { st, acc, tx, cat, kw -> CoreFlowBundle(st, acc, tx, cat, kw) }

    private val planBundle = combine(
        repository.budgets,
        repository.goals,
        repository.investments,
        repository.netWorthSnapshots,
        repository.creditScores,
    ) { b, g, i, s, c -> PlanFlowBundle(b, g, i, s, c) }

    private val metaBundle = combine(
        repository.householdMembers,
        repository.settings,
        repository.aiMessages,
        repository.auditEntries,
    ) { m, set, ai, au -> MetaFlowBundle(m, set, ai, au) }

    private val localUiBundle = combine(
        _currentRoute,
        _selectedMonth,
        _importStatus,
        _isAiSending,
        combine(_aiError, _toastMessage, _onceOff, _isReady) { e, t, o, r -> arrayOf<Any?>(e, t, o, r) },
    ) { route, month, imp, aiSend, arr ->
        Triple(Triple(route, month, imp), aiSend, arr)
    }

    val uiState: StateFlow<MainUiState> = combine(
        coreBundle,
        planBundle,
        metaBundle,
        localUiBundle,
    ) { core, plan, meta, ui ->
        val sm = meta.settings.associate { it.key to it.value }
        val appSettings = AppSettingsState(
            firstRunComplete = sm["first_run_complete"] == "true",
            currencySymbol = sm["currency_symbol"] ?: "R",
            dateFormat = sm["date_format"] ?: "DD/MM/YYYY",
            darkMode = sm["dark_mode"] == "true",
            accentColor = sm["accent_color"] ?: "teal",
            targetNeedPct = sm["target_need_pct"]?.toIntOrNull() ?: 50,
            targetWantPct = sm["target_want_pct"]?.toIntOrNull() ?: 30,
            targetInvestPct = sm["target_invest_pct"]?.toIntOrNull() ?: 20,
            paydayDay = sm["payday_day"]?.toIntOrNull() ?: 25,
            aiEnabled = sm["ai_enabled"] == "true",
            aiModel = sm["ai_model"] ?: "claude-3-5-sonnet-20241022",
            aiKeyStorageBackend = sm["ai_key_storage_backend"] ?: "OS_KEYSTORE",
            hasAiKey = !sm["ai_key_encrypted"].isNullOrBlank(),
        )
        val arr = ui.third
        @Suppress("UNCHECKED_CAST")
        val onceOffMap = (arr[2] as? Map<String, Long>) ?: emptyMap()

        val activeMonth = ui.first.second.let { sel ->
            val available = core.transactions.map { it.dateIso.take(7) }.distinct()
            if (available.isNotEmpty() && sel !in available) available.max() else sel
        }

        MainUiState(
            isReady = (arr[3] as? Boolean) ?: false,
            currentRoute = ui.first.first,
            selectedMonth = activeMonth,
            statements = core.statements,
            accounts = core.accounts,
            transactions = core.transactions,
            categories = core.categories,
            keywords = core.keywords,
            budgets = plan.budgets,
            goals = plan.goals,
            investments = plan.investments,
            netWorthSnapshots = plan.snapshots,
            creditScores = plan.scores,
            householdMembers = meta.members,
            aiMessages = meta.aiMsgs,
            auditCount = meta.audits.size,
            settings = appSettings,
            importStatus = ui.first.third,
            isAiSending = ui.second,
            aiError = arr[0] as? String,
            onceOffForecastAdjustments = onceOffMap,
            toastMessage = arr[1] as? String,
            todayIso = todayIso,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), MainUiState(todayIso = todayIso))

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            _isReady.value = true
        }
    }

    fun navigate(route: AppRoute) {
        _currentRoute.value = route
    }

    fun navigateByKey(key: String) {
        val target = when (key) {
            "budget_pace" -> AppRoute.BUDGETS
            else -> AppRoute.entries.firstOrNull { it.route == key } ?: AppRoute.DASHBOARD
        }
        navigate(target)
    }

    fun selectMonth(monthIso: String) {
        _selectedMonth.value = monthIso
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun toast(msg: String) {
        _toastMessage.value = msg
    }

    fun completeFirstRun(loadSamples: Boolean) {
        viewModelScope.launch {
            if (loadSamples) {
                repository.loadSampleDataset()
                toast("Sample South African dataset loaded.")
            } else {
                repository.setSetting("first_run_complete", "true")
            }
            _currentRoute.value = if (loadSamples) AppRoute.DASHBOARD else AppRoute.UPLOAD
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            repository.loadSampleDataset()
            toast("Sample data loaded (Oct–Dec 2026).")
        }
    }

    fun importStatementPdf(uri: Uri, preferredBank: String?) {
        viewModelScope.launch {
            _importStatus.value = ImportStatusState(isImporting = true, progressLabel = "Reading & parsing PDF locally...")
            val result = repository.importPdf(uri, preferredBank)
            _importStatus.value = ImportStatusState(isImporting = false, lastResult = result)
            when (result) {
                is StatementSaveResult.Success -> toast("Imported ${result.importedCount} transactions from ${result.bankName}.")
                is StatementSaveResult.Error -> toast(result.message)
            }
        }
    }

    fun deleteStatement(id: Long) {
        viewModelScope.launch {
            repository.deleteStatement(id)
            toast("Statement deleted.")
        }
    }

    fun clearAllData() {
        viewModelScope.launch {
            repository.clearAllUserData()
            toast("All local data cleared.")
        }
    }

    fun recategorise(txId: Long, categoryId: Long) {
        viewModelScope.launch {
            repository.recategoriseTransaction(txId, categoryId)
            toast("Updated category (5x ML weight).")
        }
    }

    fun bulkRecategorise(keyword: String, categoryId: Long) {
        viewModelScope.launch {
            val count = repository.bulkRecategoriseByKeyword(keyword, categoryId)
            toast(if (count > 0) "Updated $count matching transactions." else "No matching transactions found.")
        }
    }

    fun flipDebitCredit(txId: Long) {
        viewModelScope.launch {
            repository.flipDebitCredit(txId)
            toast("Flipped debit/credit direction.")
        }
    }

    fun undoLastChange() {
        viewModelScope.launch {
            val n = repository.undoLastBatch()
            toast(if (n > 0) "Undid last change ($n item(s))." else "Nothing to undo.")
        }
    }

    fun rerunAutoCategorise() {
        viewModelScope.launch {
            val updated = repository.runAutoCategorise()
            toast("Auto-categorised $updated non-manual transactions.")
        }
    }

    fun testRuleMatch(sampleText: String): TransactionCategoriser.ClassificationResult {
        val rules = uiState.value.keywords.map {
            TransactionCategoriser.KeywordRule(it.id, it.categoryId, it.normalizedKeyword, it.priority)
        }
        return repository.categoriser.classify(sampleText, rules)
    }

    fun detectRuleConflicts(): List<TransactionCategoriser.RuleConflict> {
        val rules = uiState.value.keywords.map {
            TransactionCategoriser.KeywordRule(it.id, it.categoryId, it.normalizedKeyword, it.priority)
        }
        return repository.categoriser.detectRuleConflicts(rules)
    }

    fun addKeyword(categoryId: Long, keyword: String, priority: Int) {
        viewModelScope.launch {
            repository.addKeywordRule(categoryId, keyword, priority)
            toast("Keyword rule added.")
        }
    }

    fun deleteKeyword(id: Long) {
        viewModelScope.launch {
            repository.deleteKeywordRule(id)
            toast("Rule deleted.")
        }
    }

    fun addCategory(name: String, bucket: String, isFixed: Boolean, colorHex: String) {
        viewModelScope.launch {
            repository.upsertCategory(CategoryEntity(name = name.trim(), bucket = bucket, isFixedBudget = isFixed, colorHex = colorHex))
            toast("Category saved.")
        }
    }

    fun upsertAccount(account: AccountEntity) {
        viewModelScope.launch {
            repository.upsertAccount(account)
            toast("Account saved.")
        }
    }

    fun deleteAccount(id: Long) {
        viewModelScope.launch {
            repository.deleteAccount(id)
            toast("Account removed.")
        }
    }

    fun upsertBudget(categoryId: Long, limitCents: Long, isFixed: Boolean) {
        viewModelScope.launch {
            repository.upsertBudget(BudgetEntity(categoryId = categoryId, monthlyLimitCents = limitCents, isFixed = isFixed))
            toast("Budget saved.")
        }
    }

    fun deleteBudget(id: Long) {
        viewModelScope.launch {
            repository.deleteBudget(id)
            toast("Budget removed.")
        }
    }

    fun upsertGoal(goal: GoalEntity) {
        viewModelScope.launch {
            repository.upsertGoal(goal)
            toast("Goal saved.")
        }
    }

    fun deleteGoal(id: Long) {
        viewModelScope.launch {
            repository.deleteGoal(id)
            toast("Goal deleted.")
        }
    }

    fun upsertInvestment(inv: InvestmentEntity) {
        viewModelScope.launch {
            repository.upsertInvestment(inv)
            toast("Investment saved.")
        }
    }

    fun deleteInvestment(id: Long) {
        viewModelScope.launch {
            repository.deleteInvestment(id)
            toast("Investment removed.")
        }
    }

    fun addCreditScore(bureau: String, score: Int, dateIso: String, notes: String) {
        viewModelScope.launch {
            repository.addCreditScore(CreditScoreEntity(bureau = bureau, score = score, recordedDate = dateIso, notes = notes))
            toast("Credit score snapshot saved.")
        }
    }

    fun deleteCreditScore(id: Long) {
        viewModelScope.launch {
            repository.deleteCreditScore(id)
        }
    }

    fun upsertMember(member: HouseholdMemberEntity) {
        viewModelScope.launch {
            repository.upsertMember(member)
            toast("Household member saved.")
        }
    }

    fun deleteMember(id: Long) {
        viewModelScope.launch {
            repository.deleteMember(id)
        }
    }

    fun setOnceOffForecastItem(monthIso: String, cents: Long) {
        _onceOff.value = _onceOff.value + (monthIso to cents)
    }

    fun updateSetting(key: String, value: String) {
        viewModelScope.launch {
            repository.setSetting(key, value)
        }
    }

    fun saveAiConfig(enabled: Boolean, model: String, newKey: String?) {
        viewModelScope.launch {
            repository.setSetting("ai_enabled", enabled.toString())
            repository.setSetting("ai_model", model.trim().ifEmpty { "claude-3-5-sonnet-20241022" })
            if (!newKey.isNullOrBlank()) {
                val backend = repository.saveAiApiKey(newKey)
                val label = if (backend == "OS_KEYSTORE") "OS Keystore" else "SQLite fallback"
                toast("API key saved in $label.")
            } else {
                toast("AI settings updated.")
            }
        }
    }

    fun sendAiMessage(text: String) {
        if (text.isBlank()) return
        val s = uiState.value
        val cur = s.settings.currencySymbol
        val summary = s.activeSummary
        val (assets, liab, nw) = s.netWorthTriple
        val contextSummary = buildString {
            appendLine("Period: ${summary.monthIso}")
            appendLine("Income: ${Formatters.formatMoney(summary.incomeCents, cur)}")
            appendLine("Spending: ${Formatters.formatMoney(summary.spendingCents, cur)}")
            appendLine("Net Cash Flow: ${Formatters.formatMoney(summary.netCashFlowCents, cur)}")
            appendLine("True Savings Rate: ${Formatters.formatPercent(summary.trueSavingsRatePct)}")
            appendLine("Assets: ${Formatters.formatMoney(assets, cur)}, Liabilities: ${Formatters.formatMoney(liab, cur)}, Net Worth: ${Formatters.formatMoney(nw, cur)}")
            appendLine("Need/Want/Invest: ${Formatters.formatMoney(summary.needCents, cur)} / ${Formatters.formatMoney(summary.wantCents, cur)} / ${Formatters.formatMoney(summary.investCents, cur)}")
            val topPace = s.budgetPaceResults.take(6).joinToString("; ") {
                "${it.categoryName}: ${Formatters.formatMoney(it.spentCents, cur)} of ${Formatters.formatMoney(it.limitCents, cur)} (${it.status})"
            }
            if (topPace.isNotEmpty()) appendLine("Budgets: $topPace")
        }
        viewModelScope.launch {
            _isAiSending.value = true
            _aiError.value = null
            when (val res = repository.sendAiMessage(text, contextSummary)) {
                is AnthropicClient.AiResult.Success -> _aiError.value = null
                is AnthropicClient.AiResult.Error -> _aiError.value = res.message
            }
            _isAiSending.value = false
        }
    }

    fun clearAiHistory() {
        viewModelScope.launch {
            repository.clearAiHistory()
            toast("Chat history cleared.")
        }
    }

    fun exportCsv(uri: Uri) {
        val s = uiState.value
        viewModelScope.launch {
            val ok = repository.exportCsv(uri, s.transactions, s.categoryMap, s.settings.dateFormat)
            toast(if (ok) "CSV exported successfully." else "CSV export failed.")
        }
    }

    fun exportXlsx(uri: Uri) {
        val s = uiState.value
        viewModelScope.launch {
            val ok = repository.exportXlsx(uri, s.transactions, s.categoryMap, s.settings.currencySymbol, s.todayIso)
            toast(if (ok) "Excel (.xlsx) exported successfully." else "Excel export failed.")
        }
    }

    fun exportPdf(uri: Uri) {
        val s = uiState.value
        val (assets, liab, nw) = s.netWorthTriple
        viewModelScope.launch {
            val ok = repository.exportPdf(uri, s.monthSummaries, s.settings.currencySymbol, nw, assets, liab)
            toast(if (ok) "PDF report exported successfully." else "PDF export failed.")
        }
    }

    class Factory(private val repo: BudgetRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(repo) as T
        }
    }
}
