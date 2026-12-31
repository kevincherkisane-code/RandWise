package com.example.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.FinanceCalculator
import com.example.core.Formatters
import com.example.ui.components.*
import com.example.ui.state.MainUiState
import com.example.ui.theme.ChartPalette
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MoneyMediumStyle

@Composable
fun ReportsScreen(
    state: MainUiState,
    onSelectMonth: (String) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val cur = state.settings.currencySymbol
    var treemapMode by remember { mutableStateOf("CATEGORY") } // CATEGORY, BUDGET, CHANGE
    var usePaydayCycle by remember { mutableStateOf(false) }

    val summaries = state.monthSummaries
    val monthDebits = state.transactions.filter {
        !it.isTransfer && it.isDebit && it.dateIso.startsWith(state.selectedMonth)
    }
    val prevMonthIso = FinanceCalculator.addMonthsIso(state.selectedMonth, -1)
    val prevDebits = state.transactions.filter {
        !it.isTransfer && it.isDebit && it.dateIso.startsWith(prevMonthIso)
    }
    val paceMap = state.budgetPaceResults.associateBy { it.categoryId }

    val treemapCells = monthDebits.groupBy { it.categoryId }.entries.mapIndexed { idx, (cid, txs) ->
        val cat = cid?.let { state.categoryMap[it] }
        val spent = txs.sumOf { it.amountCents }
        val prevSpent = prevDebits.filter { it.categoryId == cid }.sumOf { it.amountCents }
        val color = when (treemapMode) {
            "BUDGET" -> when (paceMap[cid]?.status) {
                FinanceCalculator.PaceStatus.RED -> semantic.over
                FinanceCalculator.PaceStatus.AMBER -> semantic.caution
                else -> semantic.good
            }
            "CHANGE" -> when {
                prevSpent == 0L -> Color(0xFF475569)
                spent > prevSpent * 1.05 -> semantic.over
                spent < prevSpent * 0.95 -> semantic.good
                else -> semantic.caution
            }
            else -> cat?.let { parseHexColor(it.colorHex, ChartPalette[idx % ChartPalette.size]) } ?: ChartPalette[idx % ChartPalette.size]
        }
        TreemapCell(
            label = cat?.name ?: "Uncategorised",
            valueCents = spent,
            color = color,
            subtitle = Formatters.formatMoney(spent, cur, showDecimals = false),
        )
    }

    val weekly = FinanceCalculator.computeWeeklyBreakdown(
        transactions = state.txInputs,
        monthIso = state.selectedMonth,
        paydayDay = state.settings.paydayDay,
        usePaydayCycle = usePaydayCycle,
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (state.transactions.isEmpty()) {
            item {
                EmptyStateView(
                    title = "No report data yet",
                    message = "Upload bank statements to generate monthly cash flow charts, treemaps, and payday cycle breakdowns.",
                    icon = Icons.Filled.BarChart,
                )
            }
            return@LazyColumn
        }

        item {
            PeriodSelectorRow(state.availableMonths, state.selectedMonth, onSelectMonth)
        }

        item {
            SectionCard(title = "Income vs Expenses by Month") {
                val pts = summaries.takeLast(6).map {
                    GroupedBarPoint(it.monthIso.takeLast(2) + "/" + it.monthIso.take(4).takeLast(2), it.incomeCents, it.spendingCents)
                }
                GroupedBarChart(pts, semantic.good, semantic.over, "Income", "Spending")
            }
        }

        item {
            var running = 0L
            val cumValues = summaries.takeLast(6).map {
                running += it.netCashFlowCents
                running
            }
            SectionCard(title = "Cumulative Net Cash Flow") {
                LineTrendChart(
                    labels = summaries.takeLast(6).map { it.monthIso.takeLast(2) + "/" + it.monthIso.take(4).takeLast(2) },
                    values = cumValues,
                    lineColor = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item {
            SectionCard(title = "Spending Treemap", subtitle = "Colour by category, budget use, or month-on-month change") {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CATEGORY" to "Category", "BUDGET" to "Budget Use", "CHANGE" to "MoM Change").forEach { (k, label) ->
                        FilterChip(selected = treemapMode == k, onClick = { treemapMode = k }, label = { Text(label) })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                SpendingTreemap(cells = treemapCells)
            }
        }

        item {
            SectionCard(
                title = "Weekly Breakdown",
                subtitle = if (usePaydayCycle) "Payday cycle starting on day ${state.settings.paydayDay}" else "Calendar weeks",
                trailing = {
                    FilterChip(
                        selected = usePaydayCycle,
                        onClick = { usePaydayCycle = !usePaydayCycle },
                        label = { Text(if (usePaydayCycle) "Payday" else "Calendar") },
                        modifier = Modifier.testTag("toggle_payday_cycle"),
                    )
                },
            ) {
                weekly.forEach { w ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column {
                            Text(w.label, style = MaterialTheme.typography.titleSmall)
                            Text("${Formatters.formatDate(w.startIso, state.settings.dateFormat)} – ${Formatters.formatDate(w.endIso, state.settings.dateFormat)}", style = MaterialTheme.typography.labelSmall, color = semantic.textMuted)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Spend: ${Formatters.formatMoney(w.spendingCents, cur)}", style = MaterialTheme.typography.bodySmall, color = semantic.over)
                            Text("Net: ${Formatters.formatMoney(w.netCents, cur, showPlus = true)}", style = MoneyMediumStyle, color = if (w.netCents >= 0) semantic.good else semantic.over)
                        }
                    }
                    if (w != weekly.last()) HorizontalDivider(color = semantic.border)
                }
            }
        }
    }
}

@Composable
fun SmartTipsScreen(state: MainUiState) {
    val semantic = LocalSemanticColors.current
    val tips = FinanceCalculator.generateSmartTips(
        summary = state.activeSummary,
        paceResults = state.budgetPaceResults,
        recurring = state.recurringPayments,
        uncategorisedCount = state.uncategorisedCount,
        currency = state.settings.currencySymbol,
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(tips) { tip ->
            SectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = semantic.caution, modifier = Modifier.size(22.dp))
                    Text(tip, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

@Composable
fun FinancialAuditScreen(
    state: MainUiState,
    onSelectMonth: (String) -> Unit,
    onNavigateKey: (String) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val audit = FinanceCalculator.computeFinancialAudit(state.txInputs, state.activeSummary)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            PeriodSelectorRow(state.availableMonths, state.selectedMonth, onSelectMonth)
        }
        if (state.activeSummary.incomeCents == 0L && state.activeSummary.spendingCents == 0L) {
            item {
                EmptyStateView(
                    title = "No figures to audit yet",
                    message = "Upload statements for this month to grade savings rate, housing (≤30%), food (≤15%), transport (≤10%), cash flow, and investing.",
                    icon = Icons.AutoMirrored.Filled.FactCheck,
                )
            }
            return@LazyColumn
        }
        items(audit) { m ->
            val color = when (m.status) {
                FinanceCalculator.PaceStatus.GREEN -> semantic.good
                FinanceCalculator.PaceStatus.AMBER -> semantic.caution
                FinanceCalculator.PaceStatus.RED -> semantic.over
            }
            val bg = when (m.status) {
                FinanceCalculator.PaceStatus.GREEN -> semantic.goodContainer
                FinanceCalculator.PaceStatus.AMBER -> semantic.cautionContainer
                FinanceCalculator.PaceStatus.RED -> semantic.overContainer
            }
            SectionCard(
                modifier = Modifier.clickable { onNavigateKey(m.targetRoute) },
                title = m.title,
                subtitle = m.summary,
                trailing = {
                    Surface(shape = MaterialTheme.shapes.small, color = bg) {
                        Text(
                            text = "Grade ${m.grade}",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = color,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                },
            ) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Actual: ${Formatters.formatPercent(m.actualPct)} • ${m.targetLabel}", style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(m.actionText, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }
    }
}
