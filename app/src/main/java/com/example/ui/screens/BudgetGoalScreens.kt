package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.FinanceCalculator
import com.example.core.Formatters
import com.example.data.db.BudgetEntity
import com.example.data.db.GoalEntity
import com.example.ui.components.*
import com.example.ui.state.MainUiState
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MoneyLargeStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle
import kotlin.math.abs

private data class StatusPopupMeta(
    val title: String,
    val subtitle: String,
    val accent: Color,
    val badgeBg: Color,
    val filterKey: String,
)

/**
 * Unified "Budgets & Pace" screen combining Budget vs Actual and Budget Pace
 * into one executive experience with zero duplication.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BudgetsAndPaceScreen(
    state: MainUiState,
    onSelectMonth: (String) -> Unit,
    onUpsertBudget: (Long, Long, Boolean) -> Unit,
    onDeleteBudget: (Long) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol

    // Add / Quick-Edit dialog state
    var showEditor by remember { mutableStateOf(false) }
    var editingExisting by remember { mutableStateOf<BudgetEntity?>(null) }
    var selectedCatId by remember { mutableStateOf<Long?>(null) }
    var limitText by remember { mutableStateOf("2500") }
    var isFixed by remember { mutableStateOf(false) }

    // View controls
    var filterMode by remember { mutableStateOf("ALL") } // ALL, ON_TRACK, CAUTION, OVER, FIXED, VARIABLE
    var chartMode by remember { mutableStateOf("ACTUAL") } // ACTUAL, PROJECTED
    var popupStatus by remember { mutableStateOf<FinanceCalculator.PaceStatus?>(null) }
    var purchasesCategoryId by remember { mutableStateOf<Long?>(null) }
    var returnToPopupStatus by remember { mutableStateOf<FinanceCalculator.PaceStatus?>(null) }
    var returnToPurchasesCategoryId by remember { mutableStateOf<Long?>(null) }

    fun openBudgetEditor(
        b: BudgetEntity,
        fromStatus: FinanceCalculator.PaceStatus? = null,
        fromPurchasesCatId: Long? = null,
    ) {
        returnToPopupStatus = fromStatus
        returnToPurchasesCategoryId = fromPurchasesCatId
        editingExisting = b
        selectedCatId = b.categoryId
        limitText = "%.2f".format(java.util.Locale.US, b.monthlyLimitCents / 100.0)
        isFixed = b.isFixed
        showEditor = true
    }

    fun cancelBudgetEditor() {
        showEditor = false
        editingExisting = null
        popupStatus = returnToPopupStatus
        purchasesCategoryId = returnToPurchasesCategoryId
        returnToPopupStatus = null
        returnToPurchasesCategoryId = null
    }

    val spendableCategories = state.categories.filter { it.bucket !in listOf("INCOME", "TRANSFER") }

    if (showEditor) {
        val cat = spendableCategories.firstOrNull { it.id == selectedCatId } ?: spendableCategories.firstOrNull()
        AlertDialog(
            onDismissRequest = { cancelBudgetEditor() },
            title = { Text(if (editingExisting != null) "Edit Monthly Budget" else "Set Monthly Budget") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    var expanded by remember { mutableStateOf(false) }
                    ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { if (editingExisting == null) expanded = !expanded }) {
                        OutlinedTextField(
                            value = cat?.name ?: "Select category",
                            onValueChange = {},
                            readOnly = true,
                            enabled = editingExisting == null,
                            label = { Text("Category") },
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = editingExisting == null)
                                .fillMaxWidth(),
                        )
                        ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                            spendableCategories.forEach { c ->
                                DropdownMenuItem(
                                    text = { Text(c.name) },
                                    onClick = {
                                        selectedCatId = c.id
                                        isFixed = c.isFixedBudget
                                        expanded = false
                                    },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = limitText,
                        onValueChange = { limitText = it },
                        label = { Text("Monthly Limit ($cur)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Checkbox(checked = isFixed, onCheckedChange = { isFixed = it })
                        Text("Fixed budget (rent, debit orders, etc.)")
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    val cid = cat?.id ?: return@Button
                    val cents = Formatters.parseMoneyToCents(limitText) ?: return@Button
                    onUpsertBudget(cid, abs(cents), isFixed)
                    showEditor = false
                    editingExisting = null
                    returnToPopupStatus = null
                    returnToPurchasesCategoryId = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { cancelBudgetEditor() }) { Text("Cancel") }
            },
        )
    }

    val dayOfMonth = if (state.selectedMonth == state.todayIso.take(7)) {
        state.todayIso.substringAfterLast("-").toIntOrNull() ?: 15
    } else {
        FinanceCalculator.daysInMonth(state.selectedMonth)
    }
    val daysInMonth = FinanceCalculator.daysInMonth(state.selectedMonth)
    val expectedFraction = (dayOfMonth.toFloat() / daysInMonth.toFloat()).coerceIn(0.03f, 0.97f)

    val paceResults = state.budgetPaceResults
    val paceMap = paceResults.associateBy { it.categoryId }

    val totalLimit = state.budgets.sumOf { it.monthlyLimitCents }
    val totalSpent = paceResults.sumOf { it.spentCents }
    val totalProjected = paceResults.sumOf { it.projectedMonthEndCents }
    val totalRemaining = totalLimit - totalSpent
    val overallStatus = when {
        totalLimit > 0 && totalSpent > totalLimit -> FinanceCalculator.PaceStatus.RED
        totalLimit > 0 && (totalProjected.toDouble() / totalLimit) > 1.05 -> FinanceCalculator.PaceStatus.AMBER
        else -> FinanceCalculator.PaceStatus.GREEN
    }
    val greenCount = paceResults.count { it.status == FinanceCalculator.PaceStatus.GREEN }
    val amberCount = paceResults.count { it.status == FinanceCalculator.PaceStatus.AMBER }
    val redCount = paceResults.count { it.status == FinanceCalculator.PaceStatus.RED }

    val filteredBudgets = remember(state.budgets, paceMap, filterMode) {
        val base = when (filterMode) {
            "ON_TRACK" -> state.budgets.filter { paceMap[it.categoryId]?.status == FinanceCalculator.PaceStatus.GREEN }
            "CAUTION" -> state.budgets.filter { paceMap[it.categoryId]?.status == FinanceCalculator.PaceStatus.AMBER }
            "OVER" -> state.budgets.filter { paceMap[it.categoryId]?.status == FinanceCalculator.PaceStatus.RED }
            "RISK" -> state.budgets.filter { paceMap[it.categoryId]?.status != FinanceCalculator.PaceStatus.GREEN }
            "FIXED" -> state.budgets.filter { it.isFixed }
            "VARIABLE" -> state.budgets.filter { !it.isFixed }
            else -> state.budgets
        }
        // Sort highest urgency / projected % first so risks float naturally to top
        base.sortedByDescending { paceMap[it.categoryId]?.projectedPct ?: 0.0 }
    }

    // Pop-up dialog showing categories matching the tapped status (On track / Caution / Over)
    popupStatus?.let { targetStatus ->
        val matchingBudgets = state.budgets
            .filter { (paceMap[it.categoryId]?.status ?: FinanceCalculator.PaceStatus.GREEN) == targetStatus }
            .sortedByDescending { paceMap[it.categoryId]?.projectedPct ?: 0.0 }

        val popupStyle = when (targetStatus) {
            FinanceCalculator.PaceStatus.GREEN -> StatusPopupMeta("On Track Categories", "Spending within budget & projected pace", semantic.good, semantic.goodContainer, "ON_TRACK")
            FinanceCalculator.PaceStatus.AMBER -> StatusPopupMeta("Caution Categories", "Projected month-end exceeds budget by >5%", semantic.caution, semantic.cautionContainer, "CAUTION")
            FinanceCalculator.PaceStatus.RED -> StatusPopupMeta("Over Budget Categories", "Already over your monthly limit", semantic.over, semantic.overContainer, "OVER")
        }
        val titleStr = popupStyle.title
        val subtitleStr = popupStyle.subtitle
        val accent = popupStyle.accent
        val badgeBg = popupStyle.badgeBg
        val filterKey = popupStyle.filterKey

        AlertDialog(
            onDismissRequest = { popupStatus = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = titleStr,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        StatusBadge("${matchingBudgets.size}", accent, badgeBg)
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = subtitleStr,
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.textMuted,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tap name/amount to edit • Tap bar for purchases",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.85f),
                    )
                }
            },
            text = {
                if (matchingBudgets.isEmpty()) {
                    Text(
                        text = when (targetStatus) {
                            FinanceCalculator.PaceStatus.GREEN -> "No categories are currently on track."
                            FinanceCalculator.PaceStatus.AMBER -> "No categories are in the caution zone right now."
                            FinanceCalculator.PaceStatus.RED -> "No categories are over budget — great discipline!"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.textMuted,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(matchingBudgets, key = { it.id }) { b ->
                            val cat = state.categoryMap[b.categoryId]
                            val catName = cat?.name ?: "Category"
                            val swatchColor = cat?.let { parseHexColor(it.colorHex, ChartPalette[0]) } ?: ChartPalette[0]
                            val pace = paceMap[b.categoryId]
                            val spent = pace?.spentCents ?: 0L
                            val projected = pace?.projectedMonthEndCents ?: spent
                            val projPct = pace?.projectedPct ?: 0.0
                            val remaining = b.monthlyLimitCents - spent

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                border = BorderStroke(0.75.dp, semantic.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column {
                                    // Top tap zone: Name -> edit budget amount
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                val fromStatus = popupStatus
                                                popupStatus = null
                                                openBudgetEditor(b, fromStatus = fromStatus)
                                            }
                                            .padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 4.dp)
                                            .testTag("popup_edit_name_${b.categoryId}"),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor),
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = catName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            modifier = Modifier.weight(1f),
                                        )
                                        Text(
                                            text = Formatters.formatPercent(projPct, 0) + " proj.",
                                            style = MoneySmallStyle.copy(fontWeight = FontWeight.Bold),
                                            color = accent,
                                        )
                                    }

                                    // Middle tap zone: Flow bar -> show all purchases for this category
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable { purchasesCategoryId = b.categoryId }
                                            .padding(horizontal = 12.dp)
                                            .testTag("popup_flow_bar_${b.categoryId}"),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        EnhancedPaceProgressBar(
                                            spentFraction = if (b.monthlyLimitCents > 0) spent.toFloat() / b.monthlyLimitCents.toFloat() else 0f,
                                            projectedFraction = if (b.monthlyLimitCents > 0) projected.toFloat() / b.monthlyLimitCents.toFloat() else 0f,
                                            expectedTodayFraction = expectedFraction,
                                            status = targetStatus,
                                        )
                                    }

                                    // Bottom tap zone: Amounts -> edit budget amount
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(min = 48.dp)
                                            .clickable {
                                                val fromStatus = popupStatus
                                                popupStatus = null
                                                openBudgetEditor(b, fromStatus = fromStatus)
                                            }
                                            .padding(start = 12.dp, end = 12.dp, top = 4.dp, bottom = 8.dp)
                                            .testTag("popup_edit_amount_${b.categoryId}"),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = "${Formatters.formatMoney(spent, cur, showDecimals = false)} / ${Formatters.formatMoney(b.monthlyLimitCents, cur, showDecimals = false)}",
                                            style = MoneySmallStyle.copy(fontSize = 11.5.sp),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                        Text(
                                            text = if (remaining >= 0) "${Formatters.formatMoney(remaining, cur, showDecimals = false)} left" else "${Formatters.formatMoney(abs(remaining), cur, showDecimals = false)} over",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = if (remaining >= 0) semantic.good else semantic.over,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { popupStatus = null },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("status_popup_close"),
                ) {
                    Text("Close")
                }
            },
            dismissButton = {
                if (matchingBudgets.isNotEmpty()) {
                    TextButton(
                        onClick = {
                            filterMode = filterKey
                            popupStatus = null
                        },
                        modifier = Modifier.testTag("status_popup_filter_page"),
                    ) {
                        Text("Filter Page")
                    }
                }
            },
        )
    }

    // Pop-up dialog showing all purchases linked to a category when clicking its flow bar
    purchasesCategoryId?.let { catId ->
        val cat = state.categoryMap[catId]
        val catName = cat?.name ?: "Category"
        val swatchColor = cat?.let { parseHexColor(it.colorHex, ChartPalette[0]) } ?: ChartPalette[0]
        val budgetForCat = state.budgets.firstOrNull { it.categoryId == catId }
        val purchases = state.transactions
            .filter { !it.isTransfer && it.isDebit && it.categoryId == catId && it.dateIso.startsWith(state.selectedMonth) }
            .sortedByDescending { it.dateIso }
        val totalSpentCat = purchases.sumOf { it.amountCents }

        AlertDialog(
            onDismissRequest = { purchasesCategoryId = null },
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(22.dp),
            title = {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(swatchColor),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = catName,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        StatusBadge(
                            "${purchases.size} ${if (purchases.size == 1) "item" else "items"}",
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${Formatters.formatMonthLabel(state.selectedMonth)} • Total spent: ${Formatters.formatMoney(totalSpentCat, cur)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.textMuted,
                    )
                }
            },
            text = {
                if (purchases.isEmpty()) {
                    Text(
                        text = "No purchases recorded for $catName in ${Formatters.formatMonthLabel(state.selectedMonth)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.textMuted,
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(purchases, key = { it.id }) { tx ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                border = BorderStroke(0.6.dp, semantic.border),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tx.description,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 2,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${Formatters.formatDate(tx.dateIso, state.settings.dateFormat)} • ${tx.categorisationSource.lowercase().replaceFirstChar(Char::uppercase)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.textMuted,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = Formatters.formatMoney(tx.amountCents, cur),
                                        style = MoneySmallStyle.copy(fontWeight = FontWeight.Bold),
                                        color = semantic.over,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { purchasesCategoryId = null },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("purchases_popup_close"),
                ) {
                    Text("Close")
                }
            },
            dismissButton = {
                budgetForCat?.let { b ->
                    TextButton(
                        onClick = {
                            val fromStatus = popupStatus
                            val fromCatId = purchasesCategoryId
                            purchasesCategoryId = null
                            popupStatus = null
                            openBudgetEditor(b, fromStatus = fromStatus, fromPurchasesCatId = fromCatId)
                        },
                        modifier = Modifier.testTag("purchases_popup_edit_budget"),
                    ) {
                        Text("Edit Budget")
                    }
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    PeriodSelectorRow(state.availableMonths, state.selectedMonth, onSelectMonth)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = {
                        editingExisting = null
                        selectedCatId = spendableCategories.firstOrNull()?.id
                        limitText = "2500"
                        isFixed = false
                        showEditor = true
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("add_budget_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Set")
                }
            }
        }

        if (state.budgets.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No budgets configured yet",
                    message = "Add fixed or variable monthly category limits to track actual spend, daily pace, and projected month-end totals in one view.",
                    icon = Icons.Filled.AccountBalanceWallet,
                    actionLabel = "Add First Budget",
                    onAction = {
                        editingExisting = null
                        selectedCatId = spendableCategories.firstOrNull()?.id
                        showEditor = true
                    },
                )
            }
            return@LazyColumn
        }

        // Executive Hero Card combining Total Actual + Pace Projection + Month Progress
        item {
            HeroGradientCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "MONTHLY BUDGET PULSE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.0.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFF99F6E4),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "Day $dayOfMonth / $daysInMonth",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(
                            text = Formatters.formatMoney(totalSpent, cur),
                            style = MoneyLargeStyle.copy(fontSize = 26.sp, lineHeight = 30.sp),
                            color = Color.White,
                        )
                        Text(
                            text = "of ${Formatters.formatMoney(totalLimit, cur)} budgeted",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = if (totalRemaining >= 0) "Remaining" else "Over by",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.7f),
                        )
                        Text(
                            text = Formatters.formatMoney(abs(totalRemaining), cur, showDecimals = false),
                            style = MoneyMediumStyle.copy(fontSize = 16.sp),
                            color = if (totalRemaining >= 0) Color(0xFF6EE7B7) else Color(0xFFFCA5A5),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                EnhancedPaceProgressBar(
                    spentFraction = if (totalLimit > 0) totalSpent.toFloat() / totalLimit.toFloat() else 0f,
                    projectedFraction = if (totalLimit > 0) totalProjected.toFloat() / totalLimit.toFloat() else 0f,
                    expectedTodayFraction = expectedFraction,
                    status = overallStatus,
                    onDarkSurface = true,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Marker = expected today (${Formatters.formatPercent(expectedFraction * 100.0, 0)})",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.65f),
                    )
                    Text(
                        text = "Proj: ${Formatters.formatMoney(totalProjected, cur, showDecimals = false)}",
                        style = MoneySmallStyle.copy(fontSize = 11.sp),
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(12.dp))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroStatChip(
                        text = "$greenCount On track",
                        dotColor = Color(0xFF6EE7B7),
                        selected = popupStatus == FinanceCalculator.PaceStatus.GREEN,
                        onClick = { popupStatus = FinanceCalculator.PaceStatus.GREEN },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_filter_on_track"),
                    )
                    HeroStatChip(
                        text = "$amberCount Caution",
                        dotColor = Color(0xFFFCD34D),
                        selected = popupStatus == FinanceCalculator.PaceStatus.AMBER,
                        onClick = { popupStatus = FinanceCalculator.PaceStatus.AMBER },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_filter_caution"),
                    )
                    HeroStatChip(
                        text = "$redCount Over",
                        dotColor = Color(0xFFFCA5A5),
                        selected = popupStatus == FinanceCalculator.PaceStatus.RED,
                        onClick = { popupStatus = FinanceCalculator.PaceStatus.RED },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("hero_filter_over"),
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Tap On track, Caution, or Over for a quick breakdown",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.62f),
                )
            }
        }

        // Unified Comparison Chart with Actual vs Projected toggle
        item {
            SectionCard(
                title = "Category Comparison",
                subtitle = if (chartMode == "ACTUAL") "Actual spend so far vs monthly budget" else "Projected month-end vs monthly budget",
                trailing = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = chartMode == "ACTUAL",
                            onClick = { chartMode = "ACTUAL" },
                            label = { Text("Actual") },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("chart_mode_actual"),
                        )
                        FilterChip(
                            selected = chartMode == "PROJECTED",
                            onClick = { chartMode = "PROJECTED" },
                            label = { Text("Pace") },
                            shape = RoundedCornerShape(999.dp),
                            modifier = Modifier.testTag("chart_mode_projected"),
                        )
                    }
                },
            ) {
                val topItems = filteredBudgets.take(6).mapNotNull { paceMap[it.categoryId] }
                if (topItems.isNotEmpty()) {
                    val pts = topItems.map {
                        GroupedBarPoint(
                            label = it.categoryName.take(6),
                            seriesA = it.limitCents,
                            seriesB = if (chartMode == "ACTUAL") it.spentCents else it.projectedMonthEndCents,
                        )
                    }
                    GroupedBarChart(
                        points = pts,
                        seriesAColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.52f),
                        seriesBColor = if (chartMode == "ACTUAL") semantic.over else semantic.caution,
                        seriesALabel = "Budget",
                        seriesBLabel = if (chartMode == "ACTUAL") "Actual" else "Projected End",
                    )
                }
            }
        }

        // Quick Filter Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    "ALL" to "All (${state.budgets.size})",
                    "ON_TRACK" to "On track ($greenCount)",
                    "CAUTION" to "Caution ($amberCount)",
                    "OVER" to "Over ($redCount)",
                    "FIXED" to "Fixed (${state.budgets.count { it.isFixed }})",
                    "VARIABLE" to "Variable (${state.budgets.count { !it.isFixed }})",
                ).forEach { (k, label) ->
                    FilterChip(
                        selected = filterMode == k,
                        onClick = { filterMode = k },
                        label = { Text(label) },
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("budget_filter_$k"),
                    )
                }
            }
        }

        if (filteredBudgets.isEmpty()) {
            item {
                val emptyText = when (filterMode) {
                    "ON_TRACK" -> "No categories are currently on track."
                    "CAUTION" -> "No categories are in the caution zone right now."
                    "OVER" -> "No categories are over budget — great discipline!"
                    else -> "No budgets match this filter."
                }
                SectionCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = emptyText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.textMuted,
                            modifier = Modifier.weight(1f),
                        )
                        if (filterMode != "ALL") {
                            TextButton(onClick = { filterMode = "ALL" }) {
                                Text("Show All")
                            }
                        }
                    }
                }
            }
        } else {
            items(filteredBudgets, key = { it.id }) { b ->
                val cat = state.categoryMap[b.categoryId]
                val catName = cat?.name ?: "Category"
                val swatchColor = cat?.let { parseHexColor(it.colorHex, ChartPalette[0]) } ?: ChartPalette[0]
                val pace = paceMap[b.categoryId]
                val spent = pace?.spentCents ?: 0L
                val expectedToday = pace?.expectedTodayCents ?: 0L
                val projected = pace?.projectedMonthEndCents ?: spent
                val projPct = pace?.projectedPct ?: 0.0
                val utilPct = pace?.utilizationPct ?: 0.0
                val status = pace?.status ?: FinanceCalculator.PaceStatus.GREEN
                val remaining = b.monthlyLimitCents - spent

                val statusAccent = when (status) {
                    FinanceCalculator.PaceStatus.GREEN -> semantic.good
                    FinanceCalculator.PaceStatus.AMBER -> semantic.caution
                    FinanceCalculator.PaceStatus.RED -> semantic.over
                }

                SectionCard {
                    // Header Row: Swatch + Name (click to edit) + Pace Badge + Delete
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clickable { openBudgetEditor(b) }
                                .padding(end = 6.dp)
                                .testTag("card_edit_name_${b.categoryId}"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = catName,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "${if (b.isFixed) "Fixed" else "Variable"} • Tap name/amount to edit • bar for purchases",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.textMuted,
                                )
                            }
                        }
                        PaceStatusBadge(status)
                        IconButton(
                            onClick = { onDeleteBudget(b.id) },
                            modifier = Modifier.testTag("delete_budget_${b.id}"),
                        ) {
                            Icon(
                                Icons.Filled.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_delete),
                                tint = semantic.textMuted,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    // Primary Spend vs Limit Figures (click to edit)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { openBudgetEditor(b) }
                            .testTag("card_edit_amount_${b.categoryId}"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = Formatters.formatMoney(spent, cur),
                                style = MoneyLargeStyle.copy(fontSize = 18.sp),
                                color = if (spent > b.monthlyLimitCents) semantic.over else MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "/ ${Formatters.formatMoney(b.monthlyLimitCents, cur)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.textMuted,
                                modifier = Modifier.padding(bottom = 2.dp),
                            )
                        }
                        Text(
                            text = "${Formatters.formatPercent(utilPct, 0)} used",
                            style = MoneySmallStyle.copy(fontWeight = FontWeight.SemiBold),
                            color = statusAccent,
                        )
                    }

                    // Combined Actual + Ghost Projected + Today Marker Bar (click to view purchases)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { purchasesCategoryId = b.categoryId }
                            .testTag("card_flow_bar_${b.categoryId}"),
                        contentAlignment = Alignment.Center,
                    ) {
                        EnhancedPaceProgressBar(
                            spentFraction = if (b.monthlyLimitCents > 0) spent.toFloat() / b.monthlyLimitCents.toFloat() else 0f,
                            projectedFraction = if (b.monthlyLimitCents > 0) projected.toFloat() / b.monthlyLimitCents.toFloat() else 0f,
                            expectedTodayFraction = expectedFraction,
                            status = status,
                        )
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Clean 3-column micro-metrics strip
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            MiniStatColumn(
                                label = "Should be today",
                                value = Formatters.formatMoney(expectedToday, cur, showDecimals = false),
                                valueColor = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            MiniStatColumn(
                                label = if (remaining >= 0) "Remaining" else "Over by",
                                value = Formatters.formatMoney(abs(remaining), cur, showDecimals = false),
                                valueColor = if (remaining >= 0) semantic.good else semantic.over,
                                modifier = Modifier.weight(1f),
                            )
                            MiniStatColumn(
                                label = "Proj. end (${Formatters.formatPercent(projPct, 0)})",
                                value = Formatters.formatMoney(projected, cur, showDecimals = false),
                                valueColor = statusAccent,
                                alignEnd = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatChip(
    text: String,
    dotColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        shape = RoundedCornerShape(12.dp),
        color = if (selected) dotColor.copy(alpha = 0.24f) else Color.White.copy(alpha = 0.10f),
        border = BorderStroke(
            width = if (selected) 1.5.dp else 0.6.dp,
            color = if (selected) dotColor else Color.White.copy(alpha = 0.14f),
        ),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                ),
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun MiniStatColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier,
    alignEnd: Boolean = false,
) {
    val semantic = LocalSemanticColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = if (alignEnd) Alignment.End else Alignment.Start,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = semantic.textMuted,
            maxLines = 1,
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MoneySmallStyle.copy(fontWeight = FontWeight.Bold),
            color = valueColor,
            maxLines = 1,
        )
    }
}

private fun formatCentsForInput(cents: Long): String {
    return if (cents % 100L == 0L) {
        (cents / 100L).toString()
    } else {
        "%.2f".format(java.util.Locale.US, cents / 100.0)
    }
}

@Composable
fun GoalsScreen(
    state: MainUiState,
    onUpsertGoal: (GoalEntity) -> Unit,
    onDeleteGoal: (Long) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    var showEditor by remember { mutableStateOf(false) }
    var editingGoal by remember { mutableStateOf<GoalEntity?>(null) }
    var name by remember { mutableStateOf("") }
    var target by remember { mutableStateOf("50000") }
    var saved by remember { mutableStateOf("10000") }
    var monthly by remember { mutableStateOf("2500") }
    var rate by remember { mutableStateOf("7.25") }
    var priority by remember { mutableIntStateOf(1) }
    var validationError by remember { mutableStateOf<String?>(null) }

    fun openNewGoal() {
        editingGoal = null
        name = ""
        target = "50000"
        saved = "0"
        monthly = "2500"
        rate = "7.25"
        priority = 1
        validationError = null
        showEditor = true
    }

    fun openEditGoal(goal: GoalEntity) {
        editingGoal = goal
        name = goal.name
        target = formatCentsForInput(goal.targetCents)
        saved = formatCentsForInput(goal.savedCents)
        monthly = formatCentsForInput(goal.monthlyContributionCents)
        rate = goal.annualInterestRatePct.toString()
        priority = goal.priority
        validationError = null
        showEditor = true
    }

    fun closeEditor() {
        showEditor = false
        editingGoal = null
        validationError = null
    }

    if (showEditor) {
        val isEditing = editingGoal != null
        AlertDialog(
            onDismissRequest = { closeEditor() },
            title = { Text(if (isEditing) "Edit Savings Goal" else "New Savings Goal") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = {
                            name = it
                            validationError = null
                        },
                        label = { Text("Goal name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_name_input"),
                    )
                    OutlinedTextField(
                        value = target,
                        onValueChange = {
                            target = it
                            validationError = null
                        },
                        label = { Text("Target ($cur)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_target_input"),
                    )
                    OutlinedTextField(
                        value = saved,
                        onValueChange = { saved = it },
                        label = { Text("Saved so far ($cur)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_saved_input"),
                    )
                    OutlinedTextField(
                        value = monthly,
                        onValueChange = { monthly = it },
                        label = { Text("Monthly contribution ($cur)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_monthly_input"),
                    )
                    OutlinedTextField(
                        value = rate,
                        onValueChange = { rate = it },
                        label = { Text("Annual interest rate (%)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("goal_rate_input"),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1 to "High", 2 to "Med", 3 to "Low").forEach { (p, lbl) ->
                            FilterChip(
                                selected = priority == p,
                                onClick = { priority = p },
                                label = { Text(lbl) },
                                modifier = Modifier.testTag("goal_priority_$p"),
                            )
                        }
                    }
                    validationError?.let { err ->
                        Text(
                            text = err,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val trimmedName = name.trim()
                        if (trimmedName.isBlank()) {
                            validationError = "Please enter a goal name."
                            return@Button
                        }
                        val parsedTarget = Formatters.parseMoneyToCents(target)?.let(::abs)
                        if (parsedTarget == null || parsedTarget <= 0L) {
                            validationError = "Enter a valid target amount greater than 0."
                            return@Button
                        }
                        val parsedSaved = Formatters.parseMoneyToCents(saved)?.let(::abs) ?: 0L
                        val parsedMonthly = Formatters.parseMoneyToCents(monthly)?.let(::abs) ?: 0L
                        val parsedRate = rate.trim().replace(",", ".").toDoubleOrNull()?.coerceAtLeast(0.0) ?: 0.0
                        val existing = editingGoal
                        onUpsertGoal(
                            GoalEntity(
                                id = existing?.id ?: 0L,
                                name = trimmedName,
                                targetCents = parsedTarget,
                                savedCents = parsedSaved,
                                monthlyContributionCents = parsedMonthly,
                                annualInterestRatePct = parsedRate,
                                priority = priority,
                                targetDateIso = existing?.targetDateIso,
                            ),
                        )
                        closeEditor()
                    },
                    modifier = Modifier.testTag("goal_save_button"),
                ) {
                    Text(if (isEditing) "Save Changes" else "Save")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { closeEditor() },
                    modifier = Modifier.testTag("goal_cancel_button"),
                ) {
                    Text("Cancel")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = { openNewGoal() }, shape = RoundedCornerShape(12.dp), modifier = Modifier.testTag("add_goal_button")) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Goal")
                }
            }
        }
        if (state.goals.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No savings goals yet",
                    message = "Add an emergency fund, holiday, deposit, or solar backup goal with compound interest projections.",
                    icon = Icons.Filled.Flag,
                    actionLabel = "Create First Goal",
                    onAction = { openNewGoal() },
                )
            }
        } else {
            items(state.goals, key = { it.id }) { g ->
                val proj = FinanceCalculator.projectGoal(
                    targetCents = g.targetCents,
                    savedCents = g.savedCents,
                    monthlyContributionCents = g.monthlyContributionCents,
                    annualInterestRatePct = g.annualInterestRatePct,
                    todayIso = state.todayIso,
                )
                val prioLabel = when (g.priority) { 1 -> "High"; 2 -> "Medium"; else -> "Low" }
                SectionCard(
                    title = g.name,
                    modifier = Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { openEditGoal(g) }
                        .testTag("goal_card_${g.id}"),
                    trailing = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            StatusBadge(prioLabel, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                            IconButton(
                                onClick = { openEditGoal(g) },
                                modifier = Modifier.testTag("edit_goal_${g.id}"),
                            ) {
                                Icon(
                                    Icons.Filled.Edit,
                                    contentDescription = stringResource(R.string.cd_edit),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDeleteGoal(g.id) },
                                modifier = Modifier.testTag("delete_goal_${g.id}"),
                            ) {
                                Icon(
                                    Icons.Filled.DeleteOutline,
                                    contentDescription = stringResource(R.string.cd_delete),
                                    tint = semantic.over,
                                )
                            }
                        }
                    },
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(Formatters.formatMoney(g.savedCents, cur), style = MoneyMediumStyle, color = semantic.good)
                        Text("of ${Formatters.formatMoney(g.targetCents, cur)}", style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (proj.progressPct / 100.0).toFloat().coerceIn(0f, 1f) },
                        color = semantic.good,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth().height(9.dp).clip(RoundedCornerShape(999.dp)),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    KeyValueRow("Monthly + Interest", "${Formatters.formatMoney(g.monthlyContributionCents, cur)} @ ${g.annualInterestRatePct}%")
                    KeyValueRow(
                        "Interest-Adjusted Finish",
                        when {
                            proj.monthsRemaining == 0 -> "Goal reached!"
                            proj.finishDateIso != null -> "${Formatters.formatMonthLabel(proj.finishDateIso.take(7))} (${proj.monthsRemaining} mo)"
                            else -> "Increase contribution"
                        },
                        MaterialTheme.colorScheme.primary,
                    )
                    KeyValueRow("Est. Compound Interest Earned", Formatters.formatMoney(proj.interestEarnedCents, cur), semantic.good)
                    KeyValueRow("Est. Maturity Amount", Formatters.formatMoney(proj.maturityAmountCents, cur), MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}
