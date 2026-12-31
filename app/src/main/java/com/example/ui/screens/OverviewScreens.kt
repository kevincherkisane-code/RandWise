package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import com.example.data.db.TransactionEntity
import com.example.ui.components.*
import com.example.ui.navigation.AppRoute
import com.example.ui.state.MainUiState
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MoneyLargeStyle
import com.example.ui.theme.MoneyMediumStyle
import com.example.ui.theme.MoneySmallStyle

@Composable
fun DashboardScreen(
    state: MainUiState,
    onSelectMonth: (String) -> Unit,
    onNavigate: (AppRoute) -> Unit,
    onLoadSample: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    val summary = state.activeSummary
    val (assets, liabilities, netWorth) = state.netWorthTriple

    var spendingBarMode by remember { mutableStateOf(false) }
    var incomeBarMode by remember { mutableStateOf(false) }
    var drilldownTitle by remember { mutableStateOf<String?>(null) }
    var drilldownColor by remember { mutableStateOf(ChartPalette[0]) }
    var drilldownIsDebit by remember { mutableStateOf(true) }
    var drilldownItems by remember { mutableStateOf<List<TransactionEntity>>(emptyList()) }

    drilldownTitle?.let { title ->
        val totalDrill = drilldownItems.sumOf { it.amountCents }
        AlertDialog(
            onDismissRequest = { drilldownTitle = null },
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
                                .background(drilldownColor),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        StatusBadge(
                            "${drilldownItems.size} ${if (drilldownItems.size == 1) "item" else "items"}",
                            MaterialTheme.colorScheme.primary,
                            MaterialTheme.colorScheme.primaryContainer,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "${Formatters.formatMonthLabel(state.selectedMonth)} • Total: ${Formatters.formatMoney(totalDrill, cur)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.textMuted,
                    )
                }
            },
            text = {
                if (drilldownItems.isEmpty()) {
                    Text(
                        text = "No matching transactions for this month.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.textMuted,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(drilldownItems, key = { it.id }) { tx ->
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
                                            text = Formatters.formatDate(tx.dateIso, state.settings.dateFormat),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.textMuted,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = Formatters.formatMoney(tx.amountCents, cur),
                                        style = MoneySmallStyle.copy(fontWeight = FontWeight.Bold),
                                        color = if (drilldownIsDebit) semantic.over else semantic.good,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { drilldownTitle = null },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("dashboard_drilldown_close"),
                ) {
                    Text("Close")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        drilldownTitle = null
                        onNavigate(AppRoute.TRANSACTIONS)
                    },
                    modifier = Modifier.testTag("dashboard_drilldown_all_tx"),
                ) {
                    Text("All Transactions")
                }
            },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.transactions.isEmpty()) {
            item {
                EmptyStateView(
                    title = "Your calm finance hub is ready",
                    message = "Upload your first South African bank statement PDF to see income, spending, donuts, savings rate, and smart insights — or load sample data to explore right away.",
                    icon = Icons.Filled.Dashboard,
                    actionLabel = "Upload Statement PDF",
                    onAction = { onNavigate(AppRoute.UPLOAD) },
                )
            }
            item {
                OutlinedButton(
                    onClick = onLoadSample,
                    modifier = Modifier.fillMaxWidth().testTag("dashboard_load_sample"),
                ) {
                    Text("Load Made-Up SA Sample Data (Oct–Dec 2026)")
                }
            }
            return@LazyColumn
        }

        item {
            PeriodSelectorRow(
                months = state.availableMonths,
                selectedMonth = state.selectedMonth,
                onSelect = onSelectMonth,
            )
        }

        item {
            HeroGradientCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (summary.isComplete) "MONTHLY SNAPSHOT • COMPLETE" else "MONTHLY SNAPSHOT • IN PROGRESS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 0.9.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        color = Color(0xFF99F6E4),
                    )
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = "Savings ${Formatters.formatPercent(summary.trueSavingsRatePct)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = Formatters.formatMoney(summary.netCashFlowCents, cur, showPlus = true),
                    style = MoneyLargeStyle.copy(fontSize = 28.sp, lineHeight = 32.sp),
                    color = if (summary.netCashFlowCents >= 0) Color.White else Color(0xFFFCA5A5),
                )
                Text(
                    text = "Net cash flow • Rate ${Formatters.formatPercent(summary.netCashFlowRatePct)} (excl. internal transfers)",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("INCOME", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp), color = Color.White.copy(alpha = 0.65f))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(Formatters.formatMoney(summary.incomeCents, cur, showDecimals = false), style = MoneyMediumStyle, color = Color(0xFF6EE7B7))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("SPENDING", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp), color = Color.White.copy(alpha = 0.65f))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(Formatters.formatMoney(summary.spendingCents, cur, showDecimals = false), style = MoneyMediumStyle, color = Color.White)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("NET WORTH", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp), color = Color.White.copy(alpha = 0.65f))
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(Formatters.formatMoney(netWorth, cur, showDecimals = false), style = MoneyMediumStyle, color = Color(0xFF99F6E4))
                    }
                }
            }
        }

        // Budget Pulse preview linking straight to unified Budgets & Pace screen
        if (state.budgetPaceResults.isNotEmpty()) {
            item {
                val topRisk = state.budgetPaceResults.maxBy { it.projectedPct }
                val dayOfMonth = if (state.selectedMonth == state.todayIso.take(7)) {
                    state.todayIso.substringAfterLast("-").toIntOrNull() ?: 15
                } else {
                    FinanceCalculator.daysInMonth(state.selectedMonth)
                }
                val expectedFraction = (dayOfMonth.toFloat() / FinanceCalculator.daysInMonth(state.selectedMonth).toFloat()).coerceIn(0.03f, 0.97f)
                SectionCard(
                    title = "Budget & Pace Pulse",
                    subtitle = "Top focus: ${topRisk.categoryName} (${Formatters.formatPercent(topRisk.projectedPct, 0)} projected)",
                    trailing = {
                        TextButton(onClick = { onNavigate(AppRoute.BUDGETS) }) {
                            Text("View All")
                            Spacer(modifier = Modifier.width(2.dp))
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(15.dp))
                        }
                    },
                ) {
                    EnhancedPaceProgressBar(
                        spentFraction = if (topRisk.limitCents > 0) topRisk.spentCents.toFloat() / topRisk.limitCents.toFloat() else 0f,
                        projectedFraction = if (topRisk.limitCents > 0) topRisk.projectedMonthEndCents.toFloat() / topRisk.limitCents.toFloat() else 0f,
                        expectedTodayFraction = expectedFraction,
                        status = topRisk.status,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "${Formatters.formatMoney(topRisk.spentCents, cur)} of ${Formatters.formatMoney(topRisk.limitCents, cur)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.textMuted,
                        )
                        PaceStatusBadge(topRisk.status)
                    }
                }
            }
        }

        item {
            SectionCard(
                title = "Balance Sheet",
                trailing = {
                    TextButton(onClick = { onNavigate(AppRoute.NET_WORTH) }) {
                        Text("Details")
                    }
                },
            ) {
                KeyValueRow("Total Assets", Formatters.formatMoney(assets, cur), semantic.good)
                KeyValueRow("Total Liabilities", Formatters.formatMoney(liabilities, cur), semantic.over)
                HorizontalDivider(color = semantic.border, modifier = Modifier.padding(vertical = 4.dp))
                KeyValueRow("Net Worth", Formatters.formatMoney(netWorth, cur), MaterialTheme.colorScheme.primary)
            }
        }

        item {
            val catMap = state.categoryMap
            val spendingGrouped = remember(state.transactions, state.selectedMonth) {
                state.transactions
                    .filter { !it.isTransfer && it.isDebit && it.dateIso.startsWith(state.selectedMonth) }
                    .groupBy { it.categoryId }
            }
            val spendingSlices = spendingGrouped.entries.mapIndexed { idx, (cid, txs) ->
                val cat = cid?.let { catMap[it] }
                DonutSlice(
                    label = cat?.name ?: "Uncategorised",
                    valueCents = txs.sumOf { it.amountCents },
                    color = cat?.let { parseHexColor(it.colorHex, ChartPalette[idx % ChartPalette.size]) } ?: ChartPalette[idx % ChartPalette.size],
                    id = "spend_${cid ?: "uncat"}",
                    count = txs.size,
                )
            }
            SectionCard(
                title = "Spending by Category",
                subtitle = "Internal transfers excluded",
                trailing = {
                    ChartViewToggle(
                        isBarMode = spendingBarMode,
                        onToggle = { spendingBarMode = it },
                        testTagPrefix = "spending_chart_toggle",
                    )
                },
            ) {
                DonutChartWithLegend(
                    slices = spendingSlices,
                    currencySymbol = cur,
                    centerLabel = "Total",
                    centerValue = Formatters.formatMoney(summary.spendingCents, cur, showDecimals = false),
                    isBarMode = spendingBarMode,
                    emptyMessage = "No spending data for this period yet.",
                    onSliceAction = { slice ->
                        val match = spendingGrouped.entries.firstOrNull { (cid, _) ->
                            "spend_${cid ?: "uncat"}" == slice.id
                        }?.value.orEmpty().sortedByDescending { it.dateIso }
                        drilldownTitle = slice.label
                        drilldownColor = slice.color
                        drilldownIsDebit = true
                        drilldownItems = match
                    },
                    actionLabel = "View Items",
                )
            }
        }

        item {
            val incomeGrouped = remember(state.transactions, state.selectedMonth) {
                state.transactions
                    .filter { !it.isTransfer && !it.isDebit && it.dateIso.startsWith(state.selectedMonth) }
                    .groupBy { it.description.take(18) }
            }
            val incomeSlices = incomeGrouped.entries.mapIndexed { idx, (label, txs) ->
                DonutSlice(
                    label = label,
                    valueCents = txs.sumOf { it.amountCents },
                    color = ChartPalette[idx % ChartPalette.size],
                    id = "inc_$label",
                    count = txs.size,
                )
            }
            SectionCard(
                title = "Income Sources",
                subtitle = "Deposits & salary this month",
                trailing = {
                    ChartViewToggle(
                        isBarMode = incomeBarMode,
                        onToggle = { incomeBarMode = it },
                        testTagPrefix = "income_chart_toggle",
                    )
                },
            ) {
                DonutChartWithLegend(
                    slices = incomeSlices,
                    currencySymbol = cur,
                    centerLabel = "Income",
                    centerValue = Formatters.formatMoney(summary.incomeCents, cur, showDecimals = false),
                    isBarMode = incomeBarMode,
                    emptyMessage = "No income recorded for this period yet.",
                    onSliceAction = { slice ->
                        val match = incomeGrouped.entries.firstOrNull { (label, _) ->
                            "inc_$label" == slice.id
                        }?.value.orEmpty().sortedByDescending { it.dateIso }
                        drilldownTitle = slice.label
                        drilldownColor = slice.color
                        drilldownIsDebit = false
                        drilldownItems = match
                    },
                    actionLabel = "View Deposits",
                )
            }
        }

        item {
            val tips = FinanceCalculator.generateSmartTips(
                summary = summary,
                paceResults = state.budgetPaceResults,
                recurring = state.recurringPayments,
                uncategorisedCount = state.uncategorisedCount,
                currency = cur,
            )
            SectionCard(
                title = "Key Insights",
                trailing = {
                    TextButton(onClick = { onNavigate(AppRoute.AUDIT) }) { Text("Full Audit") }
                },
            ) {
                tips.forEach { tip ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = semantic.caution, modifier = Modifier.size(18.dp))
                        Text(tip, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
    }
}

private data class BucketPopupMeta(
    val title: String,
    val color: Color,
    val actualCents: Long,
    val actualPct: Double,
    val targetPct: Int,
)

@Composable
fun NeedWantInvestScreen(
    state: MainUiState,
    onSelectMonth: (String) -> Unit,
    onUpdateTargets: (Int, Int, Int) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    val summary = state.activeSummary
    var needTarget by remember(state.settings.targetNeedPct) { mutableIntStateOf(state.settings.targetNeedPct) }
    var wantTarget by remember(state.settings.targetWantPct) { mutableIntStateOf(state.settings.targetWantPct) }
    var investTarget by remember(state.settings.targetInvestPct) { mutableIntStateOf(state.settings.targetInvestPct) }

    val total = (summary.needCents + summary.wantCents + summary.investCents).coerceAtLeast(1L).toDouble()
    val needPct = (summary.needCents / total) * 100
    val wantPct = (summary.wantCents / total) * 100
    val invPct = (summary.investCents / total) * 100

    var showBars by remember { mutableStateOf(false) }
    var selectedBucketPopup by remember { mutableStateOf<String?>(null) }

    val bucketColors = Triple(
        MaterialTheme.colorScheme.primary,
        semantic.caution,
        semantic.good,
    )
    val catMap = state.categoryMap
    val monthDebits = remember(state.transactions, state.selectedMonth, catMap) {
        state.transactions.filter {
            !it.isTransfer && it.isDebit && it.dateIso.startsWith(state.selectedMonth)
        }
    }
    fun txsForBucket(bucketKey: String): List<TransactionEntity> = monthDebits.filter { tx ->
        val b = tx.categoryId?.let { catMap[it]?.bucket } ?: "WANT"
        when (bucketKey) {
            "NEED" -> b == "NEED"
            "INVEST" -> b == "INVEST" || b == "SAVINGS"
            else -> b == "WANT"
        }
    }.sortedByDescending { it.dateIso }

    selectedBucketPopup?.let { bucketKey ->
        val meta = when (bucketKey) {
            "NEED" -> BucketPopupMeta("Needs Breakdown", bucketColors.first, summary.needCents, needPct, needTarget)
            "INVEST" -> BucketPopupMeta("Invest & Save Breakdown", bucketColors.third, summary.investCents, invPct, investTarget)
            else -> BucketPopupMeta("Wants Breakdown", bucketColors.second, summary.wantCents, wantPct, wantTarget)
        }
        val bTitle = meta.title
        val bColor = meta.color
        val bCents = meta.actualCents
        val bPct = meta.actualPct
        val bTarget = meta.targetPct
        val delta = bPct - bTarget
        val bucketTxs = txsForBucket(bucketKey)
        val byCategory = bucketTxs.groupBy { it.categoryId }
            .entries
            .map { (cid, list) ->
                val catName = cid?.let { catMap[it]?.name } ?: "Uncategorised"
                Triple(catName, list.sumOf { it.amountCents }, list.size)
            }
            .sortedByDescending { it.second }

        AlertDialog(
            onDismissRequest = { selectedBucketPopup = null },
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
                                .background(bColor),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = bTitle,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                            modifier = Modifier.weight(1f),
                        )
                        StatusBadge(
                            Formatters.formatPercent(bPct, 1),
                            bColor,
                            bColor.copy(alpha = 0.14f),
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val deltaSign = if (delta >= 0) "+" else ""
                    Text(
                        text = "${Formatters.formatMoney(bCents, cur)} • Target $bTarget% ($deltaSign${Formatters.formatPercent(delta, 1)})",
                        style = MaterialTheme.typography.bodySmall,
                        color = semantic.textMuted,
                    )
                }
            },
            text = {
                if (byCategory.isEmpty()) {
                    Text(
                        text = "No transactions recorded in this bucket for ${Formatters.formatMonthLabel(state.selectedMonth)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = semantic.textMuted,
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(byCategory, key = { it.first }) { (catName, sumCents, count) ->
                            val share = if (bCents > 0) (sumCents.toDouble() / bCents.toDouble()) * 100.0 else 0.0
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
                                            text = catName,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "$count ${if (count == 1) "item" else "items"} • ${Formatters.formatPercent(share, 0)} of bucket",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = semantic.textMuted,
                                        )
                                    }
                                    Text(
                                        text = Formatters.formatMoney(sumCents, cur),
                                        style = MoneySmallStyle.copy(fontWeight = FontWeight.Bold),
                                        color = bColor,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = { selectedBucketPopup = null },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.testTag("nwi_popup_close"),
                ) {
                    Text("Close")
                }
            },
        )
    }

    val totalAllocated = summary.needCents + summary.wantCents + summary.investCents
    val nwiSlices = listOf(
        DonutSlice(
            label = "Needs",
            valueCents = summary.needCents,
            color = bucketColors.first,
            id = "NEED",
            count = txsForBucket("NEED").size,
        ),
        DonutSlice(
            label = "Wants",
            valueCents = summary.wantCents,
            color = bucketColors.second,
            id = "WANT",
            count = txsForBucket("WANT").size,
        ),
        DonutSlice(
            label = "Invest & Save",
            valueCents = summary.investCents,
            color = bucketColors.third,
            id = "INVEST",
            count = txsForBucket("INVEST").size,
        ),
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            PeriodSelectorRow(state.availableMonths, state.selectedMonth, onSelectMonth)
        }
        item {
            SectionCard(
                title = "Need / Want / Invest Split",
                subtitle = "Target: $needTarget% / $wantTarget% / $investTarget%",
                trailing = {
                    ChartViewToggle(
                        isBarMode = showBars,
                        onToggle = { showBars = it },
                        testTagPrefix = "nwi_chart_toggle",
                    )
                },
            ) {
                AnimatedContent(
                    targetState = showBars,
                    transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
                    label = "nwi_mode_switch",
                ) { bars ->
                    if (bars) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            BucketComparisonRow(
                                label = "Needs",
                                cents = summary.needCents,
                                actualPct = needPct,
                                targetPct = needTarget.toDouble(),
                                cur = cur,
                                color = bucketColors.first,
                                onClick = { selectedBucketPopup = "NEED" },
                            )
                            BucketComparisonRow(
                                label = "Wants",
                                cents = summary.wantCents,
                                actualPct = wantPct,
                                targetPct = wantTarget.toDouble(),
                                cur = cur,
                                color = bucketColors.second,
                                onClick = { selectedBucketPopup = "WANT" },
                            )
                            BucketComparisonRow(
                                label = "Invest & Save",
                                cents = summary.investCents,
                                actualPct = invPct,
                                targetPct = investTarget.toDouble(),
                                cur = cur,
                                color = bucketColors.third,
                                onClick = { selectedBucketPopup = "INVEST" },
                            )
                            Text(
                                text = "Tap any bar to view categories inside that bucket",
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.textMuted.copy(alpha = 0.78f),
                            )
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            DonutChartWithLegend(
                                slices = nwiSlices,
                                currencySymbol = cur,
                                centerLabel = "Total",
                                centerValue = Formatters.formatMoney(totalAllocated, cur, showDecimals = false),
                                isBarMode = false,
                                emptyMessage = "No spending or savings recorded for this month yet.",
                                onSliceAction = { slice -> selectedBucketPopup = slice.id },
                                actionLabel = "Categories",
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                listOf(
                                    Triple("NEED", "Needs" to (needPct - needTarget), bucketColors.first),
                                    Triple("WANT", "Wants" to (wantPct - wantTarget), bucketColors.second),
                                    Triple("INVEST", "Invest" to (invPct - investTarget), bucketColors.third),
                                ).forEach { (key, nameDelta, col) ->
                                    val (name, delta) = nameDelta
                                    val sign = if (delta >= 0) "+" else ""
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = col.copy(alpha = 0.08f),
                                        border = BorderStroke(0.6.dp, col.copy(alpha = 0.25f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable { selectedBucketPopup = key }
                                            .testTag("nwi_pill_$key"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Text(
                                                text = "$name vs target",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = semantic.textMuted,
                                                maxLines = 1,
                                            )
                                            Text(
                                                text = "$sign${Formatters.formatPercent(delta, 0)}",
                                                style = MoneySmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 12.sp),
                                                color = col,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            val paretoItems = remember(monthDebits, catMap, bucketColors) {
                monthDebits.groupBy { it.categoryId }.entries.map { (cid, list) ->
                    val cat = cid?.let { catMap[it] }
                    val rawBucket = cat?.bucket ?: "WANT"
                    val (bucketLabel, bucketColor) = when (rawBucket) {
                        "NEED" -> "Need" to bucketColors.first
                        "INVEST", "SAVINGS" -> "Invest" to bucketColors.third
                        else -> "Want" to bucketColors.second
                    }
                    ParetoItem(
                        id = "p_${cid ?: "uncat"}",
                        label = cat?.name ?: "Uncategorised",
                        valueCents = list.sumOf { it.amountCents },
                        bucketLabel = bucketLabel,
                        color = bucketColor,
                        count = list.size,
                    )
                }
            }
            ParetoAnalysisCard(
                allItems = paretoItems,
                currencySymbol = cur,
            )
        }
        item {
            SectionCard(title = "Monthly Trend") {
                val points = state.monthSummaries.takeLast(6).map {
                    GroupedBarPoint(it.monthIso.takeLast(2) + "/" + it.monthIso.take(4).takeLast(2), it.needCents, it.wantCents + it.investCents)
                }
                if (points.isNotEmpty()) {
                    GroupedBarChart(points, MaterialTheme.colorScheme.primary, semantic.caution, "Needs", "Wants+Invest")
                } else {
                    Text("No trend history yet.", style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
                }
            }
        }
        item {
            SectionCard(title = "Edit Target Percentages", subtitle = "Keep total equal to 100%") {
                Text("Needs: $needTarget%", style = MaterialTheme.typography.labelLarge)
                Slider(value = needTarget.toFloat(), onValueChange = { needTarget = it.toInt() }, valueRange = 20f..80f)
                Text("Wants: $wantTarget%", style = MaterialTheme.typography.labelLarge)
                Slider(value = wantTarget.toFloat(), onValueChange = { wantTarget = it.toInt() }, valueRange = 5f..60f)
                Text("Invest / Save: $investTarget%", style = MaterialTheme.typography.labelLarge)
                Slider(value = investTarget.toFloat(), onValueChange = { investTarget = it.toInt() }, valueRange = 5f..60f)
                val sum = needTarget + wantTarget + investTarget
                Button(
                    onClick = { onUpdateTargets(needTarget, wantTarget, investTarget) },
                    enabled = sum == 100,
                    modifier = Modifier.fillMaxWidth().testTag("save_503020_targets"),
                ) {
                    Text(if (sum == 100) "Save Split ($needTarget/$wantTarget/$investTarget)" else "Total must be 100% (currently $sum%)")
                }
            }
        }
    }
}

@Composable
private fun BucketComparisonRow(
    label: String,
    cents: Long,
    actualPct: Double,
    targetPct: Double,
    cur: String,
    color: Color,
    onClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 2.dp)
            .testTag("nwi_bar_$label"),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("$label (${Formatters.formatPercent(actualPct)})", style = MaterialTheme.typography.titleSmall)
            Text("${Formatters.formatMoney(cents, cur)} • Target ${targetPct.toInt()}%", style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
        }
        Spacer(modifier = Modifier.height(6.dp))
        LinearProgressIndicator(
            progress = { (actualPct / 100.0).toFloat().coerceIn(0f, 1f) },
            color = color,
            trackColor = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .fillMaxWidth()
                .height(10.dp)
                .clip(RoundedCornerShape(999.dp)),
        )
    }
}

@Composable
fun NetWorthScreen(
    state: MainUiState,
    onNavigateAccounts: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    val (assets, liabilities, netWorth) = state.netWorthTriple

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.accounts.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No accounts tracked yet",
                    message = "Add bank accounts, savings, investments, or manual liabilities like vehicle finance and credit cards.",
                    icon = Icons.Filled.AccountBalance,
                    actionLabel = "Add Account",
                    onAction = onNavigateAccounts,
                )
            }
            return@LazyColumn
        }
        item {
            HeroGradientCard {
                Text(
                    text = "TOTAL NET WORTH",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.0.sp, fontWeight = FontWeight.Bold),
                    color = Color(0xFF99F6E4),
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = Formatters.formatMoney(netWorth, cur),
                    style = MoneyLargeStyle.copy(fontSize = 28.sp, lineHeight = 32.sp),
                    color = Color.White,
                )
                Text(
                    text = "Combined latest account balances minus manual liabilities",
                    style = MaterialTheme.typography.bodySmall,
                    color = Color.White.copy(alpha = 0.72f),
                )
                Spacer(modifier = Modifier.height(14.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
                Spacer(modifier = Modifier.height(12.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("TOTAL ASSETS", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp), color = Color.White.copy(alpha = 0.65f))
                        Text(Formatters.formatMoney(assets, cur), style = MoneyMediumStyle, color = Color(0xFF6EE7B7))
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("TOTAL LIABILITIES", style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp), color = Color.White.copy(alpha = 0.65f))
                        Text(Formatters.formatMoney(liabilities, cur), style = MoneyMediumStyle, color = Color(0xFFFCA5A5))
                    }
                }
            }
        }
        item {
            val snaps = state.netWorthSnapshots
            SectionCard(title = "Monthly Net Worth History") {
                if (snaps.isNotEmpty()) {
                    LineTrendChart(
                        labels = snaps.map { it.monthIso.takeLast(2) + "/" + it.monthIso.take(4).takeLast(2) },
                        values = snaps.map { it.netWorthCents },
                        lineColor = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Text("Upload statements across months to build your net worth timeline.", style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
                }
            }
        }
        item {
            SectionCard(
                title = "Accounts Included",
                trailing = { TextButton(onClick = onNavigateAccounts) { Text("Manage") } },
            ) {
                state.accounts.forEach { acc ->
                    KeyValueRow(
                        label = "${acc.name} (${acc.accountType})",
                        value = Formatters.formatMoney(if (acc.isLiability) -acc.currentBalanceCents else acc.currentBalanceCents, cur),
                        valueColor = if (acc.isLiability) semantic.over else semantic.good,
                    )
                }
            }
        }
    }
}

@Composable
fun ForecastScreen(
    state: MainUiState,
    onSetOnceOff: (String, Long) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    val (avgIncome, avgSpend) = FinanceCalculator.averageCompleteMonthStats(state.monthSummaries)
    val (_, _, netWorth) = state.netWorthTriple
    val liquidStart = state.accounts.filter { !it.isLiability && it.accountType in listOf("CHECKING", "SAVINGS", "CASH") }.sumOf { it.currentBalanceCents }
    val forecast = FinanceCalculator.forecastCashFlow(
        startingBalanceCents = liquidStart,
        avgMonthlyIncomeCents = avgIncome,
        avgMonthlyExpenseCents = avgSpend,
        startMonthIso = state.selectedMonth,
        onceOffByMonth = state.onceOffForecastAdjustments,
        months = 6,
    )

    var showDialog by remember { mutableStateOf(false) }
    var dialogMonth by remember { mutableStateOf(forecast.firstOrNull()?.monthIso ?: state.selectedMonth) }
    var dialogAmount by remember { mutableStateOf("") }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("Add Once-Off Item ($dialogMonth)") },
            text = {
                OutlinedTextField(
                    value = dialogAmount,
                    onValueChange = { dialogAmount = it },
                    label = { Text("Amount in R (negative = expense)") },
                    singleLine = true,
                )
            },
            confirmButton = {
                Button(onClick = {
                    val cents = Formatters.parseMoneyToCents(dialogAmount) ?: 0L
                    onSetOnceOff(dialogMonth, cents)
                    showDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionCard(
                title = "6-Month Cash Flow Forecast",
                subtitle = "Uses complete-month averages only (${state.monthSummaries.count { it.isComplete }} complete month(s))",
            ) {
                KeyValueRow("Avg Complete Monthly Income", Formatters.formatMoney(avgIncome, cur), semantic.good)
                KeyValueRow("Avg Complete Monthly Spend", Formatters.formatMoney(avgSpend, cur), semantic.over)
                KeyValueRow("Starting Liquid Cash", Formatters.formatMoney(liquidStart, cur))
                KeyValueRow("Total Net Worth (ref)", Formatters.formatMoney(netWorth, cur), MaterialTheme.colorScheme.primary)
            }
        }
        item {
            SectionCard(title = "Projected Liquid Balance") {
                LineTrendChart(
                    labels = forecast.map { it.monthIso.takeLast(2) + "/" + it.monthIso.take(4).takeLast(2) },
                    values = forecast.map { it.cumulativeBalanceCents },
                    lineColor = semantic.good,
                )
            }
        }
        items(forecast) { f ->
            SectionCard(
                title = Formatters.formatMonthLabel(f.monthIso),
                trailing = {
                    TextButton(onClick = {
                        dialogMonth = f.monthIso
                        dialogAmount = ((state.onceOffForecastAdjustments[f.monthIso] ?: 0L) / 100.0).toString()
                        showDialog = true
                    }) {
                        Text("+ Once-off")
                    }
                },
            ) {
                KeyValueRow("Projected Net", Formatters.formatMoney(f.projectedNetCents, cur, showPlus = true), if (f.projectedNetCents >= 0) semantic.good else semantic.over)
                if (f.onceOffCents != 0L) {
                    KeyValueRow("Known Once-Off", Formatters.formatMoney(f.onceOffCents, cur, showPlus = true), semantic.caution)
                }
                KeyValueRow("Projected Balance", Formatters.formatMoney(f.cumulativeBalanceCents, cur))
            }
        }
    }
}

@Composable
fun CreditScoreScreen(
    state: MainUiState,
    onAddScore: (String, Int, String, String) -> Unit,
    onDeleteScore: (Long) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    var showAdd by remember { mutableStateOf(false) }
    var bureau by remember { mutableStateOf("ClearScore") }
    var scoreText by remember { mutableStateOf("690") }
    var notes by remember { mutableStateOf("") }

    if (showAdd) {
        val bureaus = listOf("ClearScore", "TransUnion", "Experian", "XDS", "DirectAxis")
        AlertDialog(
            onDismissRequest = { showAdd = false },
            title = { Text("Add Credit Score Snapshot") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    bureaus.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            row.forEach { b ->
                                FilterChip(
                                    selected = bureau == b,
                                    onClick = { bureau = b },
                                    label = { Text(b) },
                                    modifier = Modifier.minimumInteractiveComponentSize(),
                                )
                            }
                        }
                    }
                    OutlinedTextField(value = scoreText, onValueChange = { scoreText = it.filter(Char::isDigit) }, label = { Text("Score (300–850)") }, singleLine = true)
                    OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Notes (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    val s = scoreText.toIntOrNull()?.coerceIn(300, 850) ?: 650
                    onAddScore(bureau, s, state.todayIso, notes.trim())
                    showAdd = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAdd = false }) { Text("Cancel") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                Button(onClick = { showAdd = true }, modifier = Modifier.testTag("add_credit_score_button")) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Log Score")
                }
            }
        }
        if (state.creditScores.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No credit score snapshots",
                    message = "Log manual scores from ClearScore, TransUnion, Experian, or XDS to track your progress locally.",
                    icon = Icons.Filled.Speed,
                    actionLabel = "Log First Score",
                    onAction = { showAdd = true },
                )
            }
        } else {
            item {
                val latest = state.creditScores.maxBy { it.recordedDate }
                val band = when {
                    latest.score >= 700 -> "Excellent" to semantic.good
                    latest.score >= 640 -> "Good" to semantic.good
                    latest.score >= 580 -> "Fair" to semantic.caution
                    else -> "Needs work" to semantic.over
                }
                SectionCard(title = "Latest Score (${latest.bureau})") {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(latest.score.toString(), style = MoneyLargeStyle, color = band.second)
                        StatusBadge(band.first, band.second, band.second.copy(alpha = 0.14f))
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    LineTrendChart(
                        labels = state.creditScores.map { it.recordedDate.take(7) },
                        values = state.creditScores.map { it.score.toLong() },
                        lineColor = band.second,
                    )
                }
            }
            item {
                SectionCard(title = "Score Tips") {
                    Text("• Keep credit card utilization under 30% of your limit.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Pay every debit order and account on time before the due date.", style = MaterialTheme.typography.bodyMedium)
                    Text("• Avoid opening multiple new credit lines in the same 6 months.", style = MaterialTheme.typography.bodyMedium)
                }
            }
            items(state.creditScores.reversed()) { s ->
                SectionCard {
                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("${s.bureau} • ${s.score}", style = MaterialTheme.typography.titleSmall)
                            Text("${Formatters.formatDate(s.recordedDate, state.settings.dateFormat)} ${if (s.notes.isNotBlank()) "— ${s.notes}" else ""}", style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
                        }
                        IconButton(onClick = { onDeleteScore(s.id) }) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = stringResource(R.string.cd_delete), tint = semantic.over)
                        }
                    }
                }
            }
        }
    }
}
