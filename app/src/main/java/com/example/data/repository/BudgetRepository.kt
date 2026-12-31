package com.example.data.repository

import android.content.Context
import android.net.Uri
import com.example.ai.AnthropicClient
import com.example.core.FinanceCalculator
import com.example.core.Formatters
import com.example.core.SecureKeyStore
import com.example.data.db.*
import com.example.export.DataExporter
import com.example.ml.TransactionCategoriser
import com.example.parser.ParsedStatement
import com.example.parser.PdfImportResult
import com.example.parser.PdfTextExtractor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.util.UUID

sealed class StatementSaveResult {
    data class Success(
        val bankName: String,
        val importedCount: Int,
        val skippedDuplicates: Int,
        val warning: String?,
        val transfersDetected: Int,
    ) : StatementSaveResult()

    data class Error(val message: String) : StatementSaveResult()
}

class BudgetRepository(
    private val context: Context,
    private val db: RandWiseDatabase,
) {
    val categoriser = TransactionCategoriser()

    val statements: Flow<List<StatementEntity>> = db.statementDao().observeAll()
    val accounts: Flow<List<AccountEntity>> = db.accountDao().observeAll()
    val transactions: Flow<List<TransactionEntity>> = db.transactionDao().observeAll()
    val categories: Flow<List<CategoryEntity>> = db.categoryDao().observeAll()
    val keywords: Flow<List<CategoryKeywordEntity>> = db.categoryKeywordDao().observeAll()
    val budgets: Flow<List<BudgetEntity>> = db.budgetDao().observeAll()
    val goals: Flow<List<GoalEntity>> = db.goalDao().observeAll()
    val investments: Flow<List<InvestmentEntity>> = db.investmentDao().observeAll()
    val netWorthSnapshots: Flow<List<NetWorthSnapshotEntity>> = db.netWorthSnapshotDao().observeAll()
    val creditScores: Flow<List<CreditScoreEntity>> = db.creditScoreDao().observeAll()
    val householdMembers: Flow<List<HouseholdMemberEntity>> = db.householdMemberDao().observeAll()
    val settings: Flow<List<SettingEntity>> = db.settingDao().observeAll()
    val aiMessages: Flow<List<AiMessageEntity>> = db.aiMessageDao().observeAll()
    val auditEntries: Flow<List<RecategorisationAuditEntity>> = db.auditDao().observeAll()

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (db.categoryDao().count() == 0) {
            val insertedIds = mutableMapOf<String, Long>()
            SeedData.southAfricanCategories.forEachIndexed { idx, seed ->
                val parentId = seed.parentName?.let { insertedIds[it] }
                val id = db.categoryDao().insert(
                    CategoryEntity(
                        name = seed.name,
                        parentId = parentId,
                        bucket = seed.bucket,
                        isFixedBudget = seed.isFixed,
                        colorHex = seed.colorHex,
                        sortOrder = idx,
                    ),
                )
                insertedIds[seed.name] = id
                if (seed.keywords.isNotEmpty()) {
                    db.categoryKeywordDao().insertAll(
                        seed.keywords.map { (kw, prio) ->
                            CategoryKeywordEntity(
                                categoryId = id,
                                keyword = kw,
                                normalizedKeyword = Formatters.normalizeText(kw),
                                priority = prio,
                            )
                        },
                    )
                }
            }
        }
        val firstRun = db.settingDao().getValue("first_run_complete")
        if (firstRun == null) {
            db.settingDao().setAll(SeedData.defaultSettings())
        }
        retrainMlBackground()
        refreshKeywordMatchCounts()
    }

    suspend fun loadSampleDataset() = withContext(Dispatchers.IO) {
        SeedData.loadSampleData(db)
        retrainMlBackground()
        refreshKeywordMatchCounts()
        setSetting("first_run_complete", "true")
    }

    suspend fun importPdf(uri: Uri, preferredBank: String? = null): StatementSaveResult {
        return when (val parsedResult = PdfTextExtractor.importStatementPdf(context, uri, preferredBank)) {
            is PdfImportResult.Error -> StatementSaveResult.Error(parsedResult.message)
            is PdfImportResult.Success -> persistParsedStatement(
                statement = parsedResult.statement,
                fileHash = parsedResult.fileHash,
                fileName = parsedResult.fileName,
            )
        }
    }

    suspend fun persistParsedStatement(
        statement: ParsedStatement,
        fileHash: String,
        fileName: String,
    ): StatementSaveResult = withContext(Dispatchers.IO) {
        // Reject duplicate statement PDF
        if (db.statementDao().findByHash(fileHash) != null) {
            return@withContext StatementSaveResult.Error(
                "This statement ($fileName) was already uploaded.",
            )
        }
        if (statement.transactions.isEmpty()) {
            return@withContext StatementSaveResult.Error(
                statement.warningMessage ?: "No transactions found in the statement.",
            )
        }

        // Match or create bank account (preserving all user-entered liabilities!)
        val existingAcc = db.accountDao().findByBank(statement.bankName)
        val accountId = if (existingAcc != null) {
            db.accountDao().update(
                existingAcc.copy(
                    currentBalanceCents = statement.closingBalanceCents,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
            existingAcc.id
        } else {
            db.accountDao().insert(
                AccountEntity(
                    name = "${statement.bankName} ${statement.accountNumberMasked}",
                    bankName = statement.bankName,
                    accountType = "CHECKING",
                    isLiability = false,
                    currentBalanceCents = statement.closingBalanceCents,
                    notes = statement.accountHolder,
                ),
            )
        }

        val statementId = db.statementDao().insert(
            StatementEntity(
                fileHash = fileHash,
                fileName = Formatters.sanitizeDisplayText(fileName),
                bankName = statement.bankName,
                accountHolder = statement.accountHolder,
                accountNumberMasked = statement.accountNumberMasked,
                periodStart = statement.periodStart,
                periodEnd = statement.periodEnd,
                openingBalanceCents = statement.openingBalanceCents,
                closingBalanceCents = statement.closingBalanceCents,
                importedAt = System.currentTimeMillis(),
                reconciled = statement.reconciled,
                warningMessage = statement.warningMessage,
                transactionCount = statement.transactions.size,
            ),
        )

        val categoriesList = db.categoryDao().getAll()
        val catByName = categoriesList.associateBy { it.name.lowercase(java.util.Locale.ROOT) }
        val uncatId = catByName["uncategorised"]?.id
        val rules = db.categoryKeywordDao().getAll().map {
            TransactionCategoriser.KeywordRule(it.id, it.categoryId, it.normalizedKeyword, it.priority)
        }

        // Track occurrence index within THIS statement to preserve genuine repeat purchases on the same day
        val occurrenceCounter = mutableMapOf<String, Int>()
        val txEntities = statement.transactions.map { parsed ->
            val normDesc = Formatters.normalizeText(parsed.description)
            val key = "${parsed.dateIso}|$normDesc|${parsed.amountCents}|${parsed.isDebit}"
            val occ = occurrenceCounter[key] ?: 0
            occurrenceCounter[key] = occ + 1

            val sourceCatId = parsed.sourceCategoryLabel?.lowercase(java.util.Locale.ROOT)?.let { catByName[it]?.id }
            val result = categoriser.classify(parsed.description, rules, sourceCatId)
            val finalCatId = result.categoryId ?: uncatId

            TransactionEntity(
                statementId = statementId,
                accountId = accountId,
                dateIso = parsed.dateIso,
                description = Formatters.sanitizeDisplayText(parsed.description),
                normalizedDescription = normDesc,
                amountCents = parsed.amountCents,
                isDebit = parsed.isDebit,
                balanceAfterCents = parsed.balanceAfterCents,
                categoryId = finalCatId,
                sourceCategoryLabel = parsed.sourceCategoryLabel,
                categorisationSource = result.source,
                confidence = result.confidence,
                isManualOverride = false,
                isTransfer = false,
                dedupHash = Formatters.transactionDedupHash(parsed.dateIso, parsed.description, parsed.amountCents, parsed.isDebit, occ),
            )
        }

        val insertedRows = db.transactionDao().insertAllIgnore(txEntities)
        val importedCount = insertedRows.count { it > 0 }
        val skippedDuplicates = insertedRows.size - importedCount

        val transfersDetected = runTransferDetection()
        recordCurrentNetWorthSnapshot(statement.periodEnd.take(7))
        refreshKeywordMatchCounts()
        retrainMlBackground()

        StatementSaveResult.Success(
            bankName = statement.bankName,
            importedCount = importedCount,
            skippedDuplicates = skippedDuplicates,
            warning = statement.warningMessage,
            transfersDetected = transfersDetected,
        )
    }

    suspend fun runTransferDetection(): Int = withContext(Dispatchers.IO) {
        val allTxs = db.transactionDao().getAll()
        val cats = db.categoryDao().getAll().associateBy { it.id }
        val inputs = allTxs.map { tx ->
            val cat = tx.categoryId?.let { cats[it] }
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
        val pairs = FinanceCalculator.detectInternalTransfers(inputs)
        val txMap = allTxs.associateBy { it.id }
        val toUpdate = mutableListOf<TransactionEntity>()
        for ((debitId, creditId) in pairs) {
            txMap[debitId]?.let { d ->
                if (!d.isTransfer || d.transferPairId != creditId) {
                    toUpdate.add(d.copy(isTransfer = true, transferPairId = creditId))
                }
            }
            txMap[creditId]?.let { c ->
                if (!c.isTransfer || c.transferPairId != debitId) {
                    toUpdate.add(c.copy(isTransfer = true, transferPairId = debitId))
                }
            }
        }
        if (toUpdate.isNotEmpty()) {
            db.transactionDao().updateAll(toUpdate)
        }
        pairs.size
    }

    suspend fun recordCurrentNetWorthSnapshot(monthIso: String) = withContext(Dispatchers.IO) {
        val accs = db.accountDao().getAll()
        if (accs.isEmpty()) return@withContext
        val (assets, liabilities, net) = FinanceCalculator.computeNetWorth(
            accs.map { FinanceCalculator.AccountInput(it.id, it.isLiability, it.currentBalanceCents) },
        )
        db.netWorthSnapshotDao().upsert(
            NetWorthSnapshotEntity(
                monthIso = monthIso,
                assetsCents = assets,
                liabilitiesCents = liabilities,
                netWorthCents = net,
            ),
        )
    }

    suspend fun recategoriseTransaction(txId: Long, newCategoryId: Long, reason: String = "Manual edit") = withContext(Dispatchers.IO) {
        val tx = db.transactionDao().getById(txId) ?: return@withContext
        val batchId = UUID.randomUUID().toString()
        db.auditDao().insertAll(
            listOf(
                RecategorisationAuditEntity(
                    batchId = batchId,
                    transactionId = tx.id,
                    oldCategoryId = tx.categoryId,
                    newCategoryId = newCategoryId,
                    oldSource = tx.categorisationSource,
                    oldIsDebit = tx.isDebit,
                    newIsDebit = tx.isDebit,
                    oldIsManual = tx.isManualOverride,
                    reason = reason,
                ),
            ),
        )
        db.transactionDao().update(
            tx.copy(
                categoryId = newCategoryId,
                categorisationSource = "MANUAL",
                confidence = 1.0,
                isManualOverride = true,
            ),
        )
        retrainMlBackground()
    }

    suspend fun bulkRecategoriseByKeyword(keyword: String, newCategoryId: Long): Int = withContext(Dispatchers.IO) {
        val normKw = Formatters.normalizeText(keyword)
        if (normKw.isEmpty()) return@withContext 0
        val targets = db.transactionDao().getAll().filter {
            it.normalizedDescription.contains(normKw)
        }
        if (targets.isEmpty()) return@withContext 0
        val batchId = UUID.randomUUID().toString()
        val audits = targets.map { tx ->
            RecategorisationAuditEntity(
                batchId = batchId,
                transactionId = tx.id,
                oldCategoryId = tx.categoryId,
                newCategoryId = newCategoryId,
                oldSource = tx.categorisationSource,
                oldIsDebit = tx.isDebit,
                newIsDebit = tx.isDebit,
                oldIsManual = tx.isManualOverride,
                reason = "Bulk keyword: $keyword",
            )
        }
        db.auditDao().insertAll(audits)
        db.transactionDao().updateAll(
            targets.map {
                it.copy(
                    categoryId = newCategoryId,
                    categorisationSource = "MANUAL",
                    confidence = 1.0,
                    isManualOverride = true,
                )
            },
        )
        retrainMlBackground()
        targets.size
    }

    suspend fun flipDebitCredit(txId: Long) = withContext(Dispatchers.IO) {
        val tx = db.transactionDao().getById(txId) ?: return@withContext
        val batchId = UUID.randomUUID().toString()
        db.auditDao().insertAll(
            listOf(
                RecategorisationAuditEntity(
                    batchId = batchId,
                    transactionId = tx.id,
                    oldCategoryId = tx.categoryId,
                    newCategoryId = tx.categoryId,
                    oldSource = tx.categorisationSource,
                    oldIsDebit = tx.isDebit,
                    newIsDebit = !tx.isDebit,
                    oldIsManual = tx.isManualOverride,
                    reason = "Flip debit/credit",
                ),
            ),
        )
        db.transactionDao().update(tx.copy(isDebit = !tx.isDebit))
    }

    suspend fun undoLastBatch(): Int = withContext(Dispatchers.IO) {
        val batchId = db.auditDao().getLatestBatchId() ?: return@withContext 0
        val entries = db.auditDao().getBatch(batchId)
        val restored = entries.mapNotNull { entry ->
            val current = db.transactionDao().getById(entry.transactionId) ?: return@mapNotNull null
            current.copy(
                categoryId = entry.oldCategoryId,
                categorisationSource = entry.oldSource,
                isDebit = entry.oldIsDebit,
                isManualOverride = entry.oldIsManual,
            )
        }
        if (restored.isNotEmpty()) {
            db.transactionDao().updateAll(restored)
        }
        db.auditDao().deleteBatch(batchId)
        restored.size
    }

    /**
     * Re-runs keyword + ML rules ONLY on transactions without manual overrides.
     */
    suspend fun runAutoCategorise(): Int = withContext(Dispatchers.IO) {
        val rules = db.categoryKeywordDao().getAll().map {
            TransactionCategoriser.KeywordRule(it.id, it.categoryId, it.normalizedKeyword, it.priority)
        }
        val cats = db.categoryDao().getAll()
        val uncatId = cats.firstOrNull { it.name == "Uncategorised" }?.id
        val txs = db.transactionDao().getAll().filter { !it.isManualOverride }
        val updates = mutableListOf<TransactionEntity>()
        for (tx in txs) {
            val result = categoriser.classify(tx.description, rules)
            val newCat = result.categoryId ?: uncatId
            if (newCat != tx.categoryId || result.source != tx.categorisationSource) {
                updates.add(
                    tx.copy(
                        categoryId = newCat,
                        categorisationSource = result.source,
                        confidence = result.confidence,
                    ),
                )
            }
        }
        if (updates.isNotEmpty()) {
            db.transactionDao().updateAll(updates)
        }
        refreshKeywordMatchCounts()
        updates.size
    }

    suspend fun retrainMlBackground() = withContext(Dispatchers.IO) {
        val all = db.transactionDao().getAll()
        val examples = all
            .filter { it.categoryId != null && it.categorisationSource != "UNCATEGORISED" }
            .map {
                TransactionCategoriser.TrainingExample(
                    description = it.description,
                    categoryId = it.categoryId!!,
                    isManualOverride = it.isManualOverride,
                )
            }
        categoriser.train(examples)
    }

    suspend fun refreshKeywordMatchCounts() = withContext(Dispatchers.IO) {
        val allTxs = db.transactionDao().getAll()
        val allRules = db.categoryKeywordDao().getAll()
        for (rule in allRules) {
            val count = allTxs.count { it.normalizedDescription.contains(rule.normalizedKeyword) }
            if (count != rule.matchCount) {
                db.categoryKeywordDao().updateMatchCount(rule.id, count)
            }
        }
    }

    // CRUD Helpers
    suspend fun deleteStatement(id: Long) = withContext(Dispatchers.IO) {
        db.transactionDao().deleteByStatementId(id)
        db.statementDao().deleteById(id)
        refreshKeywordMatchCounts()
    }

    suspend fun clearAllUserData() = withContext(Dispatchers.IO) {
        db.transactionDao().deleteAll()
        db.statementDao().deleteAll()
        db.accountDao().deleteAll()
        db.budgetDao().deleteAll()
        db.goalDao().deleteAll()
        db.investmentDao().deleteAll()
        db.netWorthSnapshotDao().deleteAll()
        db.creditScoreDao().deleteAll()
        db.householdMemberDao().deleteAll()
        db.aiMessageDao().deleteAll()
        db.auditDao().deleteAll()
    }

    suspend fun upsertAccount(account: AccountEntity) = withContext(Dispatchers.IO) {
        db.accountDao().insert(account.copy(updatedAt = System.currentTimeMillis()))
        val monthIso = getCurrentMonthIso()
        recordCurrentNetWorthSnapshot(monthIso)
    }

    suspend fun deleteAccount(id: Long) = withContext(Dispatchers.IO) {
        db.accountDao().deleteById(id)
    }

    suspend fun upsertBudget(budget: BudgetEntity) = withContext(Dispatchers.IO) {
        db.budgetDao().upsert(budget)
    }

    suspend fun deleteBudget(id: Long) = withContext(Dispatchers.IO) {
        db.budgetDao().deleteById(id)
    }

    suspend fun upsertGoal(goal: GoalEntity) = withContext(Dispatchers.IO) {
        db.goalDao().upsert(goal)
    }

    suspend fun deleteGoal(id: Long) = withContext(Dispatchers.IO) {
        db.goalDao().deleteById(id)
    }

    suspend fun upsertInvestment(inv: InvestmentEntity) = withContext(Dispatchers.IO) {
        db.investmentDao().upsert(inv.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteInvestment(id: Long) = withContext(Dispatchers.IO) {
        db.investmentDao().deleteById(id)
    }

    suspend fun addCreditScore(score: CreditScoreEntity) = withContext(Dispatchers.IO) {
        db.creditScoreDao().insert(score)
    }

    suspend fun deleteCreditScore(id: Long) = withContext(Dispatchers.IO) {
        db.creditScoreDao().deleteById(id)
    }

    suspend fun upsertMember(member: HouseholdMemberEntity) = withContext(Dispatchers.IO) {
        db.householdMemberDao().upsert(member)
    }

    suspend fun deleteMember(id: Long) = withContext(Dispatchers.IO) {
        db.householdMemberDao().deleteById(id)
    }

    suspend fun upsertCategory(cat: CategoryEntity) = withContext(Dispatchers.IO) {
        db.categoryDao().insert(cat)
    }

    suspend fun addKeywordRule(categoryId: Long, keyword: String, priority: Int) = withContext(Dispatchers.IO) {
        val norm = Formatters.normalizeText(keyword)
        if (norm.isEmpty()) return@withContext
        db.categoryKeywordDao().insert(
            CategoryKeywordEntity(
                categoryId = categoryId,
                keyword = keyword.trim(),
                normalizedKeyword = norm,
                priority = priority,
            ),
        )
        refreshKeywordMatchCounts()
    }

    suspend fun deleteKeywordRule(id: Long) = withContext(Dispatchers.IO) {
        db.categoryKeywordDao().deleteById(id)
    }

    suspend fun setSetting(key: String, value: String) = withContext(Dispatchers.IO) {
        db.settingDao().set(SettingEntity(key, value))
    }

    suspend fun saveAiApiKey(plainKey: String): String = withContext(Dispatchers.IO) {
        val (encrypted, backend) = SecureKeyStore.encrypt(plainKey.trim())
        db.settingDao().set(SettingEntity("ai_key_encrypted", encrypted))
        db.settingDao().set(SettingEntity("ai_key_storage_backend", backend))
        backend
    }

    suspend fun loadAiApiKey(): Pair<String, String> = withContext(Dispatchers.IO) {
        val enc = db.settingDao().getValue("ai_key_encrypted").orEmpty()
        val backend = db.settingDao().getValue("ai_key_storage_backend") ?: "OS_KEYSTORE"
        SecureKeyStore.decrypt(enc, backend) to backend
    }

    suspend fun sendAiMessage(userText: String, financialSummary: String): AnthropicClient.AiResult {
        val enabled = db.settingDao().getValue("ai_enabled") == "true"
        if (!enabled) {
            return AnthropicClient.AiResult.Error("Enable the AI Assistant toggle first to send data to Anthropic.")
        }
        val (apiKey, _) = loadAiApiKey()
        val model = db.settingDao().getValue("ai_model") ?: "claude-3-5-sonnet-20241022"
        val userMsg = AiMessageEntity(role = "user", content = userText.trim())
        db.aiMessageDao().insert(userMsg)
        val history = db.aiMessageDao().getRecent(20).reversed()
        val result = AnthropicClient.sendChat(apiKey, model, financialSummary, history, userText.trim())
        if (result is AnthropicClient.AiResult.Success) {
            db.aiMessageDao().insert(AiMessageEntity(role = "assistant", content = result.reply))
        }
        return result
    }

    suspend fun clearAiHistory() = withContext(Dispatchers.IO) {
        db.aiMessageDao().deleteAll()
    }

    // Exports
    suspend fun exportCsv(uri: Uri, txs: List<TransactionEntity>, cats: Map<Long, CategoryEntity>, datePattern: String): Boolean {
        return DataExporter.exportCsv(context, uri, txs, cats, datePattern)
    }

    suspend fun exportXlsx(uri: Uri, txs: List<TransactionEntity>, cats: Map<Long, CategoryEntity>, currency: String, todayIso: String): Boolean {
        return DataExporter.exportXlsx(context, uri, txs, cats, currency, todayIso)
    }

    suspend fun exportPdf(
        uri: Uri,
        summaries: List<FinanceCalculator.MonthSummary>,
        currency: String,
        netWorth: Long,
        assets: Long,
        liabilities: Long,
    ): Boolean {
        return DataExporter.exportPdfReport(context, uri, "RandWise Financial Report", summaries, currency, netWorth, assets, liabilities)
    }

    private fun getCurrentMonthIso(): String {
        val cal = java.util.Calendar.getInstance()
        return "%04d-%02d".format(cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1)
    }
}
