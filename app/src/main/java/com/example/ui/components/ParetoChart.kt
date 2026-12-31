package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.Formatters
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MoneySmallStyle
import kotlin.math.max

data class ParetoItem(
    val id: String,
    val label: String,
    val valueCents: Long,
    val bucketLabel: String,
    val color: Color,
    val count: Int,
)

private data class ComputedParetoBar(
    val item: ParetoItem,
    val sharePct: Double,
    val cumulativePct: Double,
    val isCore80: Boolean,
)

@Composable
fun ParetoAnalysisCard(
    allItems: List<ParetoItem>,
    currencySymbol: String,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    val haptic = LocalHapticFeedback.current
    var bucketFilter by remember { mutableStateOf("ALL") }
    var selectedId by remember { mutableStateOf<String?>(null) }

    val filteredSource = remember(allItems, bucketFilter) {
        val positive = allItems.filter { it.valueCents > 0 }
        when (bucketFilter) {
            "NEED" -> positive.filter { it.bucketLabel == "Need" }
            "WANT" -> positive.filter { it.bucketLabel == "Want" }
            "INVEST" -> positive.filter { it.bucketLabel == "Invest" }
            else -> positive
        }.sortedByDescending { it.valueCents }
    }

    val totalCents = remember(filteredSource) { filteredSource.sumOf { it.valueCents } }

    // Count true "vital few" categories reaching >= 80% before grouping into "Other"
    val (vitalCount, vitalSharePct) = remember(filteredSource, totalCents) {
        if (filteredSource.isEmpty() || totalCents <= 0L) 0 to 0.0
        else {
            var running = 0L
            var count = 0
            for (item in filteredSource) {
                running += item.valueCents
                count++
                if ((running.toDouble() / totalCents.toDouble()) * 100.0 >= 80.0) break
            }
            count to (running.toDouble() / totalCents.toDouble()) * 100.0
        }
    }

    val bars = remember(filteredSource, totalCents, semantic.textMuted) {
        if (filteredSource.isEmpty() || totalCents <= 0L) emptyList()
        else {
            val grouped = if (filteredSource.size > 7) {
                val top = filteredSource.take(6)
                val rest = filteredSource.drop(6)
                top + ParetoItem(
                    id = "pareto_other",
                    label = "Other (${rest.size})",
                    valueCents = rest.sumOf { it.valueCents },
                    bucketLabel = "Mixed",
                    color = semantic.textMuted,
                    count = rest.sumOf { it.count },
                )
            } else {
                filteredSource
            }

            var running = 0L
            var passed80 = false
            grouped.map { item ->
                running += item.valueCents
                val share = (item.valueCents.toDouble() / totalCents.toDouble()) * 100.0
                val cum = (running.toDouble() / totalCents.toDouble()) * 100.0
                val isCore = !passed80
                if (cum >= 80.0) passed80 = true
                ComputedParetoBar(
                    item = item,
                    sharePct = share,
                    cumulativePct = cum,
                    isCore80 = isCore,
                )
            }
        }
    }

    LaunchedEffect(bars) {
        if (selectedId != null && bars.none { it.item.id == selectedId }) {
            selectedId = null
        }
    }

    val growProgress = remember { Animatable(0f) }
    LaunchedEffect(bars.map { it.item.id to it.item.valueCents }) {
        growProgress.snapTo(0f)
        growProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 600, easing = FastOutSlowInEasing),
        )
    }

    val selectedBar = bars.firstOrNull { it.item.id == selectedId }
    val currentSelection by rememberUpdatedState(selectedId)
    val currentBars by rememberUpdatedState(bars)

    fun toggleBar(id: String?) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedId = if (id == null || currentSelection == id) null else id
    }

    SectionCard(
        title = "Pareto Analysis (80/20)",
        subtitle = "Biggest drivers ranked with cumulative share",
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("ALL" to "All", "NEED" to "Needs", "WANT" to "Wants", "INVEST" to "Invest").forEach { (key, label) ->
                FilterChip(
                    selected = bucketFilter == key,
                    onClick = { bucketFilter = key },
                    label = { Text(label) },
                    modifier = Modifier.testTag("pareto_filter_$key"),
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (bars.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 22.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "No transactions in this selection for the selected month.",
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.textMuted,
                    textAlign = TextAlign.Center,
                )
            }
            return@SectionCard
        }

        // Dynamic 80/20 insight pill
        Surface(
            shape = RoundedCornerShape(10.dp),
            color = semantic.cautionContainer.copy(alpha = 0.7f),
            border = BorderStroke(0.6.dp, semantic.caution.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "$vitalCount of ${filteredSource.size} ${if (filteredSource.size == 1) "category drives" else "categories drive"} ${Formatters.formatPercent(vitalSharePct, 0)} of this total (${Formatters.formatMoney(totalCents, currencySymbol, showDecimals = false)}).",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LegendDot("Amount", MaterialTheme.colorScheme.primary)
            LegendDot("Cumulative %", MaterialTheme.colorScheme.onSurface)
            LegendDot("80% line", semantic.caution)
        }

        Spacer(modifier = Modifier.height(10.dp))

        val maxBarCents = bars.maxOf { it.item.valueCents }.coerceAtLeast(1L).toFloat()
        val gridColor = semantic.border
        val lineColor = MaterialTheme.colorScheme.onSurface
        val thresholdColor = semantic.caution
        val nodeFillColor = MaterialTheme.colorScheme.surface
        val progress = growProgress.value

        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            // Main chart canvas
            Canvas(
                modifier = Modifier
                    .weight(1f)
                    .height(190.dp)
                    .pointerInput(Unit) {
                        detectTapGestures { offset ->
                            val count = currentBars.size
                            if (count == 0) return@detectTapGestures
                            val slotW = size.width.toFloat() / count
                            val idx = (offset.x / slotW).toInt().coerceIn(0, count - 1)
                            toggleBar(currentBars[idx].item.id)
                        }
                    }
                    .testTag("pareto_chart_canvas"),
            ) {
                val topPad = 10.dp.toPx()
                val usableH = size.height - topPad
                val slotW = size.width / bars.size
                val barW = (slotW * 0.56f).coerceIn(14.dp.toPx(), 42.dp.toPx())

                // Subtle horizontal percentage grid
                listOf(0f, 0.2f, 0.5f, 1f).forEach { frac ->
                    val y = topPad + usableH * frac
                    drawLine(
                        color = gridColor,
                        start = Offset(0f, y),
                        end = Offset(size.width, y),
                        strokeWidth = 0.8.dp.toPx(),
                    )
                }

                // Descending bars
                val linePoints = ArrayList<Offset>(bars.size)
                bars.forEachIndexed { idx, bar ->
                    val centerX = slotW * idx + slotW / 2f
                    val isSelected = bar.item.id == selectedId
                    val dimmed = selectedId != null && !isSelected
                    val rawH = (bar.item.valueCents.toFloat() / maxBarCents) * usableH
                    val animatedH = max(3f, rawH * progress)
                    val barAlpha = if (dimmed) 0.28f else 1f
                    drawRoundRect(
                        color = bar.item.color.copy(alpha = barAlpha),
                        topLeft = Offset(centerX - barW / 2f, size.height - animatedH),
                        size = Size(barW, animatedH),
                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                    )
                    if (isSelected) {
                        drawRoundRect(
                            color = bar.item.color,
                            topLeft = Offset(centerX - barW / 2f - 1.dp.toPx(), size.height - animatedH - 1.dp.toPx()),
                            size = Size(barW + 2.dp.toPx(), animatedH + 1.dp.toPx()),
                            cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                            style = Stroke(width = 1.6.dp.toPx()),
                        )
                    }

                    val cumFrac = ((bar.cumulativePct / 100.0).toFloat() * progress).coerceIn(0f, 1f)
                    val ptY = topPad + usableH * (1f - cumFrac)
                    linePoints.add(Offset(centerX, ptY))
                }

                // Dashed 80% Pareto threshold line
                val thresholdY = topPad + usableH * 0.20f
                drawLine(
                    color = thresholdColor,
                    start = Offset(0f, thresholdY),
                    end = Offset(size.width, thresholdY),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f), 0f),
                )

                // Cumulative percentage curve
                if (linePoints.size >= 2) {
                    val path = Path().apply {
                        moveTo(linePoints.first().x, linePoints.first().y)
                        for (i in 1 until linePoints.size) {
                            lineTo(linePoints[i].x, linePoints[i].y)
                        }
                    }
                    drawPath(
                        path = path,
                        color = lineColor.copy(alpha = 0.88f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                // Nodes along cumulative curve
                linePoints.forEachIndexed { idx, pt ->
                    val isSelected = bars[idx].item.id == selectedId
                    val nodeR = if (isSelected) 5.5.dp.toPx() else 3.8.dp.toPx()
                    drawCircle(color = lineColor, radius = nodeR, center = pt)
                    drawCircle(color = if (isSelected) bars[idx].item.color else nodeFillColor, radius = nodeR - 1.6.dp.toPx(), center = pt)
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Right cumulative % Y-axis labels
            Column(
                modifier = Modifier
                    .width(34.dp)
                    .height(190.dp)
                    .padding(top = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween,
                horizontalAlignment = Alignment.Start,
            ) {
                Text("100%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = semantic.textMuted)
                Text("80%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontWeight = FontWeight.Bold), color = thresholdColor)
                Text("50%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = semantic.textMuted)
                Text("0%", style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp), color = semantic.textMuted)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Tappable X-axis category labels aligned with chart slots
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(end = 40.dp),
        ) {
            bars.forEach { bar ->
                val isSelected = bar.item.id == selectedId
                val shortLabel = bar.item.label.split(" ").first().take(7)
                Text(
                    text = shortLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 9.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                    ),
                    color = if (isSelected) bar.item.color else semantic.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable { toggleBar(bar.item.id) }
                        .padding(vertical = 4.dp),
                )
            }
        }

        AnimatedVisibility(visible = selectedBar != null) {
            selectedBar?.let { active ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = active.item.color.copy(alpha = 0.09f),
                    border = BorderStroke(0.9.dp, active.item.color.copy(alpha = 0.35f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                        .testTag("pareto_detail_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(active.item.color),
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = active.item.label,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                StatusBadge(
                                    text = if (active.isCore80) "Core 80%" else active.item.bucketLabel,
                                    color = if (active.isCore80) semantic.caution else active.item.color,
                                    containerColor = if (active.isCore80) semantic.cautionContainer else active.item.color.copy(alpha = 0.14f),
                                )
                            }
                            Text(
                                text = "${Formatters.formatMoney(active.item.valueCents, currencySymbol)} (${Formatters.formatPercent(active.sharePct, 1)}) • Cum. ${Formatters.formatPercent(active.cumulativePct, 1)} • ${active.item.count} ${if (active.item.count == 1) "item" else "items"}",
                                style = MoneySmallStyle.copy(fontSize = 11.sp),
                                color = semantic.textMuted,
                            )
                        }
                        IconButton(
                            onClick = { toggleBar(null) },
                            modifier = Modifier.testTag("pareto_clear_selection"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Clear selection",
                                tint = semantic.textMuted,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }

        if (selectedBar == null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tap any bar to see its share and cumulative impact",
                style = MaterialTheme.typography.labelSmall,
                color = semantic.textMuted.copy(alpha = 0.78f),
            )
        }
    }
}
