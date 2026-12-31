package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.FinanceCalculator
import com.example.core.Formatters
import com.example.data.db.StatementEntity
import com.example.data.db.TransactionEntity
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MoneySmallStyle
import java.util.Calendar
import java.util.Locale

@Composable
fun StatementCoverageCalendar(
    displayedMonthIso: String,
    statements: List<StatementEntity>,
    transactions: List<TransactionEntity>,
    currencySymbol: String,
    dateFormat: String,
    onChangeMonth: (String) -> Unit,
    modifier: Modifier = Modifier,
    accountKey: String = "ALL",
    accountContextLabel: String? = null,
) {
    val semantic = LocalSemanticColors.current
    var selectedDateIso by remember(displayedMonthIso, accountKey, statements) {
        mutableStateOf<String?>(null)
    }

    val year = displayedMonthIso.take(4).toIntOrNull() ?: 2026
    val month = displayedMonthIso.substringAfter("-").take(2).toIntOrNull() ?: 1
    val daysInMonth = FinanceCalculator.daysInMonth(displayedMonthIso)

    // Monday = 0 ... Sunday = 6 offset (API 24+ safe using Calendar)
    val startOffset = remember(year, month) {
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month - 1, 1)
        }
        when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
    }

    val txByDate = remember(transactions, displayedMonthIso) {
        transactions
            .filter { it.dateIso.startsWith(displayedMonthIso) }
            .groupBy { it.dateIso }
    }

    val normalizedStatements = remember(statements) {
        statements
            .filter { it.periodStart.isNotBlank() && it.periodEnd.isNotBlank() }
            .map { s ->
                val start = minOf(s.periodStart, s.periodEnd)
                val end = maxOf(s.periodStart, s.periodEnd)
                Triple(s, start, end)
            }
    }

    val latestStatementMonth = remember(normalizedStatements) {
        normalizedStatements.maxOfOrNull { it.third.take(7) }
    }

    val coveredDates = remember(normalizedStatements, displayedMonthIso, daysInMonth) {
        val covered = mutableSetOf<String>()
        val boundaries = mutableSetOf<String>()
        for (day in 1..daysInMonth) {
            val iso = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
            for ((_, start, end) in normalizedStatements) {
                if (iso in start..end) {
                    covered.add(iso)
                }
                if (iso == start || iso == end) {
                    boundaries.add(iso)
                }
            }
        }
        covered to boundaries
    }
    val coveredSet = coveredDates.first
    val boundarySet = coveredDates.second

    val coverageRatioText = "${coveredSet.size} / $daysInMonth days"
    val badgeColor = when {
        coveredSet.size == daysInMonth -> semantic.good
        coveredSet.isEmpty() -> semantic.over
        else -> MaterialTheme.colorScheme.primary
    }
    val badgeContainer = when {
        coveredSet.size == daysInMonth -> semantic.goodContainer
        coveredSet.isEmpty() -> semantic.overContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val calendarSubtitle = if (!accountContextLabel.isNullOrBlank()) {
        "$accountContextLabel • green = updated, red = not updated"
    } else {
        "Green = updated, red = not updated"
    }

    SectionCard(
        title = "Coverage Calendar",
        subtitle = calendarSubtitle,
        trailing = {
            StatusBadge(
                text = coverageRatioText,
                color = badgeColor,
                containerColor = badgeContainer,
            )
        },
        modifier = modifier,
    ) {
        // Month switcher row
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            IconButton(
                onClick = { onChangeMonth(FinanceCalculator.addMonthsIso(displayedMonthIso, -1)) },
                modifier = Modifier.testTag("calendar_prev_month"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = "Previous month",
                )
            }
            Text(
                text = Formatters.formatMonthLabel(displayedMonthIso),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            IconButton(
                onClick = { onChangeMonth(FinanceCalculator.addMonthsIso(displayedMonthIso, 1)) },
                modifier = Modifier.testTag("calendar_next_month"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Next month",
                )
            }
        }

        if (coveredSet.isEmpty() && latestStatementMonth != null && latestStatementMonth != displayedMonthIso) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
            ) {
                TextButton(
                    onClick = { onChangeMonth(latestStatementMonth) },
                    modifier = Modifier.testTag("calendar_jump_latest"),
                ) {
                    Text("Jump to latest (${Formatters.formatMonthLabel(latestStatementMonth)})")
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Weekday headers (Monday first)
        Row(modifier = Modifier.fillMaxWidth()) {
            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { dayName ->
                Text(
                    text = dayName,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = semantic.textMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val totalCells = startOffset + daysInMonth
        val weeks = (totalCells + 6) / 7

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            for (week in 0 until weeks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    for (dow in 0..6) {
                        val cellIndex = week * 7 + dow
                        val day = cellIndex - startOffset + 1
                        if (day !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).height(48.dp))
                        } else {
                            val dateIso = String.format(Locale.US, "%04d-%02d-%02d", year, month, day)
                            val isCovered = dateIso in coveredSet
                            val isBoundary = dateIso in boundarySet
                            val isSelected = selectedDateIso == dateIso
                            val dayTxs = txByDate[dateIso].orEmpty()
                            val hasDebit = dayTxs.any { it.isDebit }
                            val hasCredit = dayTxs.any { !it.isDebit }

                            val coveredBg = semantic.good
                            val coveredFg = if (coveredBg.luminance() > 0.45f) Color(0xFF06281F) else Color.White
                            val missingBg = semantic.over
                            val missingFg = if (missingBg.luminance() > 0.45f) Color(0xFF2D0A0A) else Color.White
                            val cellBg = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isCovered -> coveredBg
                                else -> missingBg
                            }
                            val textColor = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isCovered -> coveredFg
                                else -> missingFg
                            }
                            val borderColor = when {
                                isSelected -> MaterialTheme.colorScheme.onSurface
                                isBoundary -> if (coveredBg.luminance() > 0.45f) Color(0xFF06281F) else Color.White.copy(alpha = 0.85f)
                                else -> Color.Transparent
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(cellBg)
                                    .then(
                                        if (borderColor != Color.Transparent) {
                                            Modifier.border(
                                                width = if (isSelected) 2.dp else 1.5.dp,
                                                color = borderColor,
                                                shape = RoundedCornerShape(8.dp),
                                            )
                                        } else {
                                            Modifier
                                        },
                                    )
                                    .clickable {
                                        selectedDateIso = if (selectedDateIso == dateIso) null else dateIso
                                    }
                                    .testTag("calendar_day_$day"),
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(
                                        text = day.toString(),
                                        style = MaterialTheme.typography.bodySmall.copy(
                                            fontWeight = FontWeight.Bold,
                                        ),
                                        color = textColor,
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                        modifier = Modifier.height(5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (hasCredit) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isSelected -> MaterialTheme.colorScheme.onPrimary
                                                            isCovered -> coveredFg
                                                            else -> missingFg
                                                        },
                                                    ),
                                            )
                                        }
                                        if (hasDebit) {
                                            Box(
                                                modifier = Modifier
                                                    .size(4.5.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            isSelected -> MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                                                            isCovered -> coveredFg.copy(alpha = 0.72f)
                                                            else -> missingFg.copy(alpha = 0.72f)
                                                        },
                                                    ),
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

        Spacer(modifier = Modifier.height(10.dp))

        // Compact legend row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot("Updated", semantic.good)
            LegendDot("Not updated", semantic.over)
            LegendDot("Selected", MaterialTheme.colorScheme.primary)
        }

        // Selected day details panel
        AnimatedVisibility(visible = selectedDateIso != null) {
            selectedDateIso?.let { iso ->
                val coveringStmts = normalizedStatements
                    .filter { (_, start, end) -> iso in start..end }
                    .map { it.first }
                val dayTxs = txByDate[iso].orEmpty()
                val isCovered = coveringStmts.isNotEmpty()

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    border = BorderStroke(0.75.dp, semantic.border),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp)
                        .testTag("calendar_day_detail"),
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(
                                    text = Formatters.formatDate(iso, dateFormat),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                StatusBadge(
                                    text = if (isCovered) "Updated" else "Not updated",
                                    color = if (isCovered) semantic.good else semantic.over,
                                    containerColor = if (isCovered) semantic.goodContainer else semantic.overContainer,
                                )
                            }
                            IconButton(
                                onClick = { selectedDateIso = null },
                                modifier = Modifier.testTag("calendar_day_close"),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Close day details",
                                    tint = semantic.textMuted,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }

                        if (coveringStmts.isNotEmpty()) {
                            Text(
                                text = "Statements: " + coveringStmts.joinToString(", ") { "${it.bankName} ${it.accountNumberMasked}" },
                                style = MaterialTheme.typography.labelSmall,
                                color = semantic.textMuted,
                            )
                        } else {
                            Text(
                                text = if (!accountContextLabel.isNullOrBlank()) {
                                    "No uploaded statement for $accountContextLabel covers this date."
                                } else {
                                    "No uploaded statement covers this date."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.over,
                            )
                        }

                        if (dayTxs.isEmpty()) {
                            Text(
                                text = "No transactions recorded on this date.",
                                style = MaterialTheme.typography.bodySmall,
                                color = semantic.textMuted,
                            )
                        } else {
                            dayTxs.take(8).forEach { tx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = tx.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = Formatters.formatMoney(tx.amountCents, currencySymbol),
                                        style = MoneySmallStyle.copy(fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                                        color = if (tx.isDebit) semantic.over else semantic.good,
                                    )
                                }
                            }
                            if (dayTxs.size > 8) {
                                Text(
                                    text = "+${dayTxs.size - 8} more transactions on this date",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.textMuted,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
