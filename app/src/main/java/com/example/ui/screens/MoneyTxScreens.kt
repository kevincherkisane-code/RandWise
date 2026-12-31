package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.Formatters
import com.example.data.db.AccountEntity
import com.example.data.db.HouseholdMemberEntity
import com.example.data.db.InvestmentEntity
import com.example.data.db.TransactionEntity
import com.example.ml.TransactionCategoriser
import com.example.ui.components.*
import com.example.ui.state.MainUiState
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MoneyMediumStyle
import kotlin.math.abs

@Composable
fun AccountsScreen(
    state: MainUiState,
    onUpsertAccount: (AccountEntity) -> Unit,
    onDeleteAccount: (Long) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var bank by remember { mutableStateOf("Capitec") }
    var type by remember { mutableStateOf("CHECKING") }
    var isLiability by remember { mutableStateOf(false) }
    var balText by remember { mutableStateOf("") }

    if (showAdd) {
        val types = listOf("CHECKING", "SAVINGS", "INVESTMENT", "CASH", "CREDIT_CARD", "LOAN")
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Account / Liability") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Account name") }, singleLine = true)
                    OutlinedTextField(value = bank, onValueChange = { bank = it }, label = { Text("Institution") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        types.forEach { t ->
                            FilterChip(selected = type == t, onClick = {
                                type = t
                                isLiability = t in listOf("CREDIT_CARD", "LOAN")
                            }, label = { Text(t) })
                        }
                    }
                    OutlinedTextField(value = balText, onValueChange = { balText = it }, label = { Text("Current Balance ($cur)") }, singleLine = true)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(checked = isLiability, onCheckedChange = { isLiability = it })
                        Text("Liability (preserved across imports)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    val cents = abs(Formatters.parseMoneyToCents(balText) ?: 0L)
                    onUpsertAccount(AccountEntity(name = name.trim(), bankName = bank.trim(), accountType = type, isLiability = isLiability, currentBalanceCents = cents))
                    name = ""; balText = ""; showAdd = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = { showAdd = true }, modifier = Modifier.testTag("add_account_button")) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Account")
                }
            }
        }
        if (state.accounts.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No accounts added",
                    message = "Add checking, savings, investment, or manual liability accounts. Liabilities are preserved whenever new statements arrive.",
                    icon = Icons.Filled.CreditCard,
                    actionLabel = "Add First Account",
                    onAction = { showAdd = true },
                )
            }
        } else {
            items(state.accounts) { acc ->
                SectionCard(
                    title = acc.name,
                    subtitle = "${acc.bankName} • ${acc.accountType}",
                    trailing = {
                        IconButton(onClick = { onDeleteAccount(acc.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = semantic.over)
                        }
                    },
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        StatusBadge(
                            if (acc.isLiability) "Liability" else "Asset",
                            if (acc.isLiability) semantic.over else semantic.good,
                            if (acc.isLiability) semantic.overContainer else semantic.goodContainer,
                        )
                        Text(
                            Formatters.formatMoney(if (acc.isLiability) -acc.currentBalanceCents else acc.currentBalanceCents, cur),
                            style = MoneyMediumStyle,
                            color = if (acc.isLiability) semantic.over else semantic.good,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun InvestmentsScreen(
    state: MainUiState,
    onUpsertInvestment: (InvestmentEntity) -> Unit,
    onDeleteInvestment: (Long) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var symbol by remember { mutableStateOf("") }
    var units by remember { mutableStateOf("100") }
    var avgCost by remember { mutableStateOf("70.00") }
    var curPrice by remember { mutableStateOf("78.50") }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Holding") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("ETF / Fund name") }, singleLine = true)
                    OutlinedTextField(value = symbol, onValueChange = { symbol = it }, label = { Text("Ticker (e.g. STX40)") }, singleLine = true)
                    OutlinedTextField(value = units, onValueChange = { units = it }, label = { Text("Units held") }, singleLine = true)
                    OutlinedTextField(value = avgCost, onValueChange = { avgCost = it }, label = { Text("Avg cost per unit ($cur)") }, singleLine = true)
                    OutlinedTextField(value = curPrice, onValueChange = { curPrice = it }, label = { Text("Current price per unit ($cur)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    onUpsertInvestment(
                        InvestmentEntity(
                            name = name.trim(),
                            symbol = symbol.trim().uppercase(),
                            units = units.toDoubleOrNull() ?: 0.0,
                            avgCostCentsPerUnit = abs(Formatters.parseMoneyToCents(avgCost) ?: 0L),
                            currentPriceCentsPerUnit = abs(Formatters.parseMoneyToCents(curPrice) ?: 0L),
                        ),
                    )
                    name = ""; symbol = ""; showAdd = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }

    val totalCost = state.investments.sumOf { (it.units * it.avgCostCentsPerUnit).toLong() }
    val totalValue = state.investments.sumOf { (it.units * it.currentPriceCentsPerUnit).toLong() }
    val totalGain = totalValue - totalCost

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = { showAdd = true }, modifier = Modifier.testTag("add_investment_button")) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Holding")
                }
            }
        }
        if (state.investments.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No investments tracked",
                    message = "Log your EasyEquities ETFs, Satrix funds, or unit trusts to track units, cost basis, and gain/loss.",
                    icon = Icons.AutoMirrored.Filled.ShowChart,
                    actionLabel = "Add First Holding",
                    onAction = { showAdd = true },
                )
            }
        } else {
            item {
                SectionCard(title = "Portfolio Summary") {
                    KeyValueRow("Total Cost Basis", Formatters.formatMoney(totalCost, cur))
                    KeyValueRow("Current Market Value", Formatters.formatMoney(totalValue, cur), MaterialTheme.colorScheme.primary)
                    val pct = if (totalCost > 0) (totalGain.toDouble() / totalCost) * 100 else 0.0
                    KeyValueRow(
                        "Unrealised Gain / Loss",
                        "${Formatters.formatMoney(totalGain, cur, showPlus = true)} (${Formatters.formatPercent(pct)})",
                        if (totalGain >= 0) semantic.good else semantic.over,
                    )
                }
            }
            items(state.investments) { inv ->
                val cost = (inv.units * inv.avgCostCentsPerUnit).toLong()
                val value = (inv.units * inv.currentPriceCentsPerUnit).toLong()
                val gain = value - cost
                SectionCard(
                    title = "${inv.name} (${inv.symbol})",
                    trailing = {
                        IconButton(onClick = { onDeleteInvestment(inv.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = semantic.over)
                        }
                    },
                ) {
                    KeyValueRow("Units", "%.2f".format(java.util.Locale.US, inv.units))
                    KeyValueRow("Avg Cost → Current", "${Formatters.formatMoney(inv.avgCostCentsPerUnit, cur)} → ${Formatters.formatMoney(inv.currentPriceCentsPerUnit, cur)}")
                    KeyValueRow("Gain / Loss", Formatters.formatMoney(gain, cur, showPlus = true), if (gain >= 0) semantic.good else semantic.over)
                }
            }
        }
    }
}

@Composable
fun HouseholdScreen(
    state: MainUiState,
    onUpsertMember: (HouseholdMemberEntity) -> Unit,
    onDeleteMember: (Long) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    var showAdd by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var role by remember { mutableStateOf("Member") }
    var income by remember { mutableStateOf("0") }

    if (showAdd) {
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Household Member") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = role, onValueChange = { role = it }, label = { Text("Role (Primary / Partner / Child)") }, singleLine = true)
                    OutlinedTextField(value = income, onValueChange = { income = it }, label = { Text("Monthly income target ($cur)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.isBlank()) return@Button
                    onUpsertMember(HouseholdMemberEntity(name = name.trim(), role = role.trim(), monthlyIncomeTargetCents = abs(Formatters.parseMoneyToCents(income) ?: 0L)))
                    name = ""; showAdd = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = { showAdd = true }, modifier = Modifier.testTag("add_member_button")) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Member")
                }
            }
        }
        if (state.householdMembers.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No household members",
                    message = "Track income targets and accounts across partners or family members.",
                    icon = Icons.Filled.Groups,
                    actionLabel = "Add Member",
                    onAction = { showAdd = true },
                )
            }
        } else {
            items(state.householdMembers) { m ->
                SectionCard(
                    title = m.name,
                    subtitle = m.role,
                    trailing = {
                        IconButton(onClick = { onDeleteMember(m.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = semantic.over)
                        }
                    },
                ) {
                    KeyValueRow("Monthly Income Target", Formatters.formatMoney(m.monthlyIncomeTargetCents, cur), semantic.good)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    state: MainUiState,
    onRecategorise: (Long, Long) -> Unit,
    onBulkRecategorise: (String, Long) -> Unit,
    onFlipDirection: (Long) -> Unit,
    onUndo: () -> Unit,
    onRerunAuto: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    var query by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") } // ALL, DEBIT, CREDIT, REVIEW, TRANSFER
    var editingTx by remember { mutableStateOf<TransactionEntity?>(null) }
    var showBulk by remember { mutableStateOf(false) }
    var bulkKeyword by remember { mutableStateOf("") }
    var bulkCatId by remember { mutableStateOf<Long?>(null) }

    val filtered = remember(state.transactions, query, typeFilter) {
        val normQ = Formatters.normalizeText(query)
        state.transactions.filter { tx ->
            val matchQ = normQ.isEmpty() || tx.normalizedDescription.contains(normQ)
            val matchT = when (typeFilter) {
                "DEBIT" -> tx.isDebit && !tx.isTransfer
                "CREDIT" -> !tx.isDebit && !tx.isTransfer
                "REVIEW" -> tx.categorisationSource == "UNCATEGORISED" || (!tx.isManualOverride && tx.confidence < 0.80)
                "TRANSFER" -> tx.isTransfer
                else -> true
            }
            matchQ && matchT
        }
    }

    editingTx?.let { tx ->
        AlertDialog(
            onDismissRequest = { editingTx = null },
            title = { Text("Categorise Transaction", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(tx.description, style = MaterialTheme.typography.titleSmall)
                    Text("${Formatters.formatDate(tx.dateIso, state.settings.dateFormat)} • ${Formatters.formatMoney(tx.amountCents, cur)}", style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
                    OutlinedButton(onClick = { onFlipDirection(tx.id); editingTx = null }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.SwapHoriz, contentDescription = stringResource(R.string.cd_flip_type), modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Flip to ${if (tx.isDebit) "Credit (Money In)" else "Debit (Money Out)"}")
                    }
                    HorizontalDivider()
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        items(state.categories) { cat ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .minimumInteractiveComponentSize()
                                    .clickable {
                                        onRecategorise(tx.id, cat.id)
                                        editingTx = null
                                    }
                                    .padding(vertical = 8.dp, horizontal = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(cat.name, style = MaterialTheme.typography.bodyMedium)
                                StatusBadge(cat.bucket, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { editingTx = null }) { Text("Close") } },
        )
    }

    if (showBulk) {
        val cat = state.categories.firstOrNull { it.id == bulkCatId } ?: state.categories.firstOrNull()
        AlertDialog(
            onDismissRequest = { showBulk = false },
            title = { Text("Bulk Recategorise by Keyword") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = bulkKeyword, onValueChange = { bulkKeyword = it }, label = { Text("Description contains...") }, singleLine = true)
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                        OutlinedTextField(value = cat?.name ?: "", onValueChange = {}, readOnly = true, label = { Text("Assign Category") }, modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            state.categories.forEach { c ->
                                DropdownMenuItem(text = { Text(c.name) }, onClick = { bulkCatId = c.id; expanded = false })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cid = cat?.id ?: return@Button
                    if (bulkKeyword.isNotBlank()) onBulkRecategorise(bulkKeyword, cid)
                    bulkKeyword = ""; showBulk = false
                }) { Text("Apply to Matches") }
            },
            dismissButton = { TextButton(onClick = { showBulk = false }) { Text("Cancel") } },
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Search merchant or description...") },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = stringResource(R.string.cd_search)) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) { Icon(Icons.Filled.Clear, contentDescription = stringResource(R.string.cd_clear_search)) }
                    }
                },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("tx_search_input"),
            )
        }
        item {
            Row(modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("ALL" to "All (${state.transactions.size})", "DEBIT" to "Debits", "CREDIT" to "Credits", "REVIEW" to "Review (${state.uncategorisedCount + state.lowConfidenceCount})", "TRANSFER" to "Transfers").forEach { (k, label) ->
                    FilterChip(selected = typeFilter == k, onClick = { typeFilter = k }, label = { Text(label) })
                }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = { showBulk = true }, modifier = Modifier.weight(1f).testTag("bulk_recat_button")) {
                    Text("Bulk Edit")
                }
                OutlinedButton(onClick = onRerunAuto, modifier = Modifier.weight(1f)) {
                    Text("Auto Run")
                }
                IconButton(onClick = onUndo, enabled = state.auditCount > 0, modifier = Modifier.testTag("undo_button")) {
                    Icon(Icons.AutoMirrored.Filled.Undo, contentDescription = stringResource(R.string.cd_undo))
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No matching transactions",
                    message = "Upload a bank statement PDF or broaden your search filter.",
                    icon = Icons.AutoMirrored.Filled.ReceiptLong,
                )
            }
        } else {
            items(filtered.take(250), key = { it.id }) { tx ->
                val catName = tx.categoryId?.let { state.categoryMap[it]?.name } ?: "Uncategorised"
                SectionCard(modifier = Modifier.clickable { editingTx = tx }) {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.description, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(modifier = Modifier.height(2.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(Formatters.formatDate(tx.dateIso, state.settings.dateFormat), style = MaterialTheme.typography.labelSmall, color = semantic.textMuted)
                                StatusBadge(
                                    catName,
                                    if (catName == "Uncategorised") semantic.caution else MaterialTheme.colorScheme.primary,
                                    if (catName == "Uncategorised") semantic.cautionContainer else MaterialTheme.colorScheme.primaryContainer,
                                )
                                if (tx.isTransfer) {
                                    StatusBadge("Transfer", semantic.textMuted, MaterialTheme.colorScheme.surfaceVariant)
                                } else if (tx.isManualOverride) {
                                    StatusBadge("Locked", semantic.good, semantic.goodContainer)
                                } else if (tx.categorisationSource == "ML") {
                                    StatusBadge("ML ${Formatters.formatPercent(tx.confidence * 100, 0)}", MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            Formatters.formatMoney(if (tx.isDebit) -tx.amountCents else tx.amountCents, cur, showPlus = !tx.isDebit),
                            style = MoneyMediumStyle,
                            color = if (tx.isTransfer) semantic.textMuted else if (tx.isDebit) semantic.over else semantic.good,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoryManagerScreen(
    state: MainUiState,
    onAddKeyword: (Long, String, Int) -> Unit,
    onDeleteKeyword: (Long) -> Unit,
    onAddCategory: (String, String, Boolean, String) -> Unit,
    onTestRule: (String) -> TransactionCategoriser.ClassificationResult,
    onDetectConflicts: () -> List<TransactionCategoriser.RuleConflict>,
) {
    val semantic = LocalSemanticColors.current
    var testInput by remember { mutableStateOf("") }
    var testResult by remember { mutableStateOf<TransactionCategoriser.ClassificationResult?>(null) }
    var showAddRule by remember { mutableStateOf(false) }
    var ruleKeyword by remember { mutableStateOf("") }
    var rulePrio by remember { mutableStateOf("25") }
    var ruleCatId by remember { mutableStateOf<Long?>(null) }
    var showAddCat by remember { mutableStateOf(false) }
    var catName by remember { mutableStateOf("") }
    var catBucket by remember { mutableStateOf("WANT") }

    val conflicts = remember(state.keywords) { onDetectConflicts() }

    if (showAddRule) {
        val cat = state.categories.firstOrNull { it.id == ruleCatId } ?: state.categories.firstOrNull()
        AlertDialog(
            onDismissRequest = { showAddRule = false },
            title = { Text("Add Keyword Rule") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = ruleKeyword, onValueChange = { ruleKeyword = it }, label = { Text("Keyword (e.g. woolworths)") }, singleLine = true)
                    OutlinedTextField(value = rulePrio, onValueChange = { rulePrio = it.filter(Char::isDigit) }, label = { Text("Priority (higher wins)") }, singleLine = true)
                    var exp by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = exp, onExpandedChange = { exp = !exp }) {
                        OutlinedTextField(value = cat?.name ?: "", onValueChange = {}, readOnly = true, label = { Text("Category") }, modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).fillMaxWidth())
                        ExposedDropdownMenu(expanded = exp, onDismissRequest = { exp = false }) {
                            state.categories.forEach { c ->
                                DropdownMenuItem(text = { Text(c.name) }, onClick = { ruleCatId = c.id; exp = false })
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cid = cat?.id ?: return@Button
                    if (ruleKeyword.isNotBlank()) onAddKeyword(cid, ruleKeyword, rulePrio.toIntOrNull() ?: 20)
                    ruleKeyword = ""; showAddRule = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddRule = false }) { Text("Cancel") } },
        )
    }

    if (showAddCat) {
        AlertDialog(
            onDismissRequest = { showAddCat = false },
            title = { Text("Add Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = catName, onValueChange = { catName = it }, label = { Text("Name") }, singleLine = true)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NEED", "WANT", "INVEST", "SAVINGS", "INCOME", "TRANSFER").forEach { b ->
                            FilterChip(selected = catBucket == b, onClick = { catBucket = b }, label = { Text(b) })
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (catName.isNotBlank()) onAddCategory(catName, catBucket, false, "#0F6E56")
                    catName = ""; showAddCat = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddCat = false }) { Text("Cancel") } },
        )
    }

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            SectionCard(title = "Rule & ML Tester", subtitle = "Keywords run first (highest priority, longest match), then local TF-IDF ML (≥75% confidence)") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = testInput,
                        onValueChange = { testInput = it },
                        label = { Text("Sample description") },
                        placeholder = { Text("e.g. CHECKERS SIXTY60 CAPE TOWN") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    Button(onClick = { testResult = onTestRule(testInput) }, modifier = Modifier.testTag("test_rule_button")) {
                        Text("Test")
                    }
                }
                testResult?.let { res ->
                    Spacer(modifier = Modifier.height(8.dp))
                    val cName = res.categoryId?.let { state.categoryMap[it]?.name } ?: "Uncategorised"
                    Text(
                        "Result: $cName • via ${res.source} (${Formatters.formatPercent(res.confidence * 100, 0)}) ${res.matchedKeyword?.let { "['$it']" } ?: ""}",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (res.source == "UNCATEGORISED") semantic.caution else semantic.good,
                    )
                }
            }
        }
        if (conflicts.isNotEmpty()) {
            item {
                SectionCard(title = "Conflict Warnings (${conflicts.size})") {
                    conflicts.take(5).forEach { c ->
                        Text("• '${c.keywordA}' vs '${c.keywordB}': ${c.reason}", style = MaterialTheme.typography.bodySmall, color = semantic.caution)
                    }
                }
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { showAddRule = true }, modifier = Modifier.weight(1f)) { Text("+ Keyword Rule") }
                OutlinedButton(onClick = { showAddCat = true }, modifier = Modifier.weight(1f)) { Text("+ Category") }
            }
        }
        items(state.categories) { cat ->
            val rules = state.keywords.filter { it.categoryId == cat.id }
            SectionCard(
                title = cat.name,
                subtitle = "${cat.bucket} • ${rules.size} rule(s)",
            ) {
                rules.forEach { kw ->
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("'${kw.keyword}' (p${kw.priority}) • ${kw.matchCount} match(es)", style = MaterialTheme.typography.bodySmall)
                        IconButton(onClick = { onDeleteKeyword(kw.id) }) {
                            Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cd_delete), modifier = Modifier.size(16.dp), tint = semantic.textMuted)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun RecurringPaymentsScreen(state: MainUiState) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    val recurring = state.recurringPayments

    LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (recurring.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No recurring payments detected",
                    message = "Upload statements spanning 2+ months to spot subscriptions, rent, debit orders, and salaries automatically.",
                    icon = Icons.Filled.Repeat,
                )
            }
        } else {
            item {
                val totalDebit = recurring.filter { it.isDebit }.sumOf { it.amountCents }
                SectionCard(title = "Monthly Recurring Footprint") {
                    Text(Formatters.formatMoney(totalDebit, cur), style = MoneyMediumStyle, color = MaterialTheme.colorScheme.primary)
                    Text("${recurring.size} detected pattern(s) across multiple months", style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
                }
            }
            items(recurring) { r ->
                SectionCard(title = r.description, subtitle = "${r.categoryName} • ~Day ${r.averageDayOfMonth} • ${r.occurrences}x") {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Seen: ${r.monthsSeen.joinToString(", ")}", style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
                        Text(
                            Formatters.formatMoney(if (r.isDebit) -r.amountCents else r.amountCents, cur),
                            style = MoneyMediumStyle,
                            color = if (r.isDebit) semantic.over else semantic.good,
                        )
                    }
                }
            }
        }
    }
}
