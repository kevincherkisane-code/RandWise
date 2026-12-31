package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.toColorInt
import com.example.core.FinanceCalculator
import com.example.core.Formatters
import com.example.ui.theme.*
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Executive private-banking hero card with subtle diagonal obsidian-navy to emerald-teal
 * gradient, soft ambient glow, and crisp translucent hairline border.
 */
@Composable
fun HeroGradientCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = HeroGradientStart,
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f)),
        shadowElevation = 4.dp,
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(HeroGradientStart, HeroGradientMid, HeroGradientEnd),
                    ),
                )
                .drawBehind {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF2DD4BF).copy(alpha = 0.16f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.9f, size.height * 0.08f),
                            radius = size.width * 0.58f,
                        ),
                        center = Offset(size.width * 0.9f, size.height * 0.08f),
                        radius = size.width * 0.58f,
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.05f),
                                Color.Transparent,
                            ),
                            center = Offset(size.width * 0.1f, size.height * 0.95f),
                            radius = size.width * 0.45f,
                        ),
                        center = Offset(size.width * 0.1f, size.height * 0.95f),
                        radius = size.width * 0.45f,
                    )
                },
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                content = content,
            )
        }
    }
}

@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    title: String? = null,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.85.dp, semantic.border),
        shadowElevation = 0.5.dp,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            if (title != null || trailing != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = if (subtitle != null) 2.dp else 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    if (title != null) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    trailing?.invoke()
                }
            }
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = semantic.textMuted,
                    modifier = Modifier.padding(bottom = 12.dp),
                )
            }
            content()
        }
    }
}

@Composable
fun MetricCard(
    label: String,
    value: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    accentColor: Color = MaterialTheme.colorScheme.primary,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    footnote: String? = null,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.85.dp, semantic.border),
        shadowElevation = 0.5.dp,
    ) {
        Column(modifier = Modifier.padding(15.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = label.uppercase(java.util.Locale.ROOT),
                    style = MaterialTheme.typography.labelSmall.copy(
                        letterSpacing = 0.6.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = semantic.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(accentColor.copy(alpha = 0.11f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MoneyLargeStyle.copy(fontSize = 19.sp, lineHeight = 24.sp),
                color = valueColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (footnote != null) {
                Spacer(modifier = Modifier.height(5.dp))
                Text(
                    text = footnote,
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun StatusBadge(
    text: String,
    color: Color,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = color,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            maxLines = 1,
        )
    }
}

@Composable
fun PaceStatusBadge(status: FinanceCalculator.PaceStatus) {
    val semantic = LocalSemanticColors.current
    when (status) {
        FinanceCalculator.PaceStatus.GREEN -> StatusBadge("On track", semantic.good, semantic.goodContainer)
        FinanceCalculator.PaceStatus.AMBER -> StatusBadge("Caution >5%", semantic.caution, semantic.cautionContainer)
        FinanceCalculator.PaceStatus.RED -> StatusBadge("Over budget", semantic.over, semantic.overContainer)
    }
}

@Composable
fun PrivacyPill(modifier: Modifier = Modifier) {
    val semantic = LocalSemanticColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(999.dp),
        color = semantic.goodContainer.copy(alpha = 0.78f),
        border = BorderStroke(0.5.dp, semantic.good.copy(alpha = 0.22f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.Lock,
                contentDescription = null,
                tint = semantic.good,
                modifier = Modifier.size(12.dp),
            )
            Text(
                text = "Local-only",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = semantic.good,
            )
        }
    }
}

@Composable
fun PeriodSelectorRow(
    months: List<String>,
    selectedMonth: String,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = Icons.Filled.CalendarToday,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(15.dp),
        )
        months.forEach { month ->
            val active = month == selectedMonth
            FilterChip(
                selected = active,
                onClick = { onSelect(month) },
                label = {
                    Text(
                        Formatters.formatMonthLabel(month),
                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                    )
                },
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("period_chip_$month"),
            )
        }
    }
}

@Composable
fun EmptyStateView(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Filled.Inbox,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(0.85.dp, semantic.border),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = semantic.textMuted,
                textAlign = TextAlign.Center,
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("empty_state_action"),
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}

/**
 * Dual-layer progress bar fusing Budget vs Actual with Budget Pace:
 * - Track background
 * - Faint translucent projected month-end ghost extension
 * - Solid actual spend fill (green / amber / red)
 * - Sharp vertical Today benchmark marker with circular cap
 */
@Composable
fun EnhancedPaceProgressBar(
    spentFraction: Float,
    projectedFraction: Float,
    expectedTodayFraction: Float,
    status: FinanceCalculator.PaceStatus,
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = false,
) {
    val semantic = LocalSemanticColors.current
    val fillColor = when (status) {
        FinanceCalculator.PaceStatus.GREEN -> if (onDarkSurface) Color(0xFF34D399) else semantic.good
        FinanceCalculator.PaceStatus.AMBER -> if (onDarkSurface) Color(0xFFFBBF24) else semantic.caution
        FinanceCalculator.PaceStatus.RED -> if (onDarkSurface) Color(0xFFF87171) else semantic.over
    }
    val trackColor = if (onDarkSurface) Color.White.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surfaceVariant
    val markerColor = if (onDarkSurface) Color.White else MaterialTheme.colorScheme.onSurface

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(18.dp),
    ) {
        val barHeight = 9.dp.toPx()
        val topY = (size.height - barHeight) / 2f
        val radius = CornerRadius(barHeight / 2f, barHeight / 2f)

        // Track
        drawRoundRect(
            color = trackColor,
            topLeft = Offset(0f, topY),
            size = Size(size.width, barHeight),
            cornerRadius = radius,
        )

        // Projected month-end ghost bar
        val clampedProj = projectedFraction.coerceIn(0f, 1f)
        if (clampedProj > spentFraction.coerceIn(0f, 1f)) {
            drawRoundRect(
                color = fillColor.copy(alpha = if (onDarkSurface) 0.34f else 0.24f),
                topLeft = Offset(0f, topY),
                size = Size(size.width * clampedProj, barHeight),
                cornerRadius = radius,
            )
        }

        // Actual spend fill
        val clampedSpent = spentFraction.coerceIn(0f, 1f)
        if (clampedSpent > 0f) {
            drawRoundRect(
                color = fillColor,
                topLeft = Offset(0f, topY),
                size = Size(size.width * clampedSpent, barHeight),
                cornerRadius = radius,
            )
        }

        // Sharp vertical "Today" benchmark tick + cap dot
        val markerX = size.width * expectedTodayFraction.coerceIn(0.02f, 0.98f)
        drawLine(
            color = markerColor,
            start = Offset(markerX, 2.dp.toPx()),
            end = Offset(markerX, size.height - 2.dp.toPx()),
            strokeWidth = 2.4.dp.toPx(),
            cap = StrokeCap.Round,
        )
        drawCircle(
            color = markerColor,
            radius = 2.6.dp.toPx(),
            center = Offset(markerX, 2.2.dp.toPx()),
        )
    }
}

@Composable
fun PaceProgressBar(
    spentFraction: Float,
    expectedTodayFraction: Float,
    status: FinanceCalculator.PaceStatus,
    modifier: Modifier = Modifier,
) = EnhancedPaceProgressBar(
    spentFraction = spentFraction,
    projectedFraction = spentFraction,
    expectedTodayFraction = expectedTodayFraction,
    status = status,
    modifier = modifier,
)

data class DonutSlice(
    val label: String,
    val valueCents: Long,
    val color: Color,
    val id: String = label,
    val count: Int? = null,
)

@Composable
fun ChartViewToggle(
    isBarMode: Boolean,
    onToggle: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    testTagPrefix: String = "chart_toggle",
) {
    val semantic = LocalSemanticColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(0.6.dp, semantic.border),
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            listOf(false to Icons.Filled.PieChart, true to Icons.Filled.BarChart).forEach { (bar, icon) ->
                val active = isBarMode == bar
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(width = 36.dp, height = 30.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (active) MaterialTheme.colorScheme.surface else Color.Transparent)
                        .clickable { onToggle(bar) }
                        .testTag("${testTagPrefix}_${if (bar) "bars" else "donut"}"),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = if (bar) "Bar view" else "Donut view",
                        tint = if (active) MaterialTheme.colorScheme.primary else semantic.textMuted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun DonutChartWithLegend(
    slices: List<DonutSlice>,
    currencySymbol: String,
    centerLabel: String,
    centerValue: String,
    modifier: Modifier = Modifier,
    chartSize: Dp = 158.dp,
    isBarMode: Boolean = false,
    onSliceAction: ((DonutSlice) -> Unit)? = null,
    actionLabel: String = "View Items",
    emptyMessage: String = "No data for this period yet.",
) {
    val semantic = LocalSemanticColors.current
    val haptic = LocalHapticFeedback.current
    val positiveSlices = remember(slices) {
        slices.filter { it.valueCents > 0 }.sortedByDescending { it.valueCents }
    }
    val total = remember(positiveSlices) {
        positiveSlices.sumOf { it.valueCents }.coerceAtLeast(1L)
    }

    var selectedId by remember { mutableStateOf<String?>(null) }
    var expandAllLegend by remember { mutableStateOf(false) }

    LaunchedEffect(positiveSlices) {
        if (selectedId != null && positiveSlices.none { it.id == selectedId }) {
            selectedId = null
        }
    }

    val sweepProgress = remember { Animatable(0f) }
    LaunchedEffect(positiveSlices.map { it.id to it.valueCents }) {
        sweepProgress.snapTo(0f)
        sweepProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
        )
    }

    if (positiveSlices.isEmpty()) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .padding(vertical = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = emptyMessage,
                style = MaterialTheme.typography.bodySmall,
                color = semantic.textMuted,
            )
        }
        return
    }

    val selectedSlice = positiveSlices.firstOrNull { it.id == selectedId }
    val currentSelection by rememberUpdatedState(selectedId)
    val currentSlices by rememberUpdatedState(positiveSlices)
    val currentTotal by rememberUpdatedState(total)

    fun toggleSlice(sliceId: String?) {
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        selectedId = if (sliceId == null || currentSelection == sliceId) null else sliceId
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        AnimatedContent(
            targetState = isBarMode,
            transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(150)) },
            label = "chart_mode_switch",
        ) { showBars ->
            if (showBars) {
                InteractiveRankingBars(
                    slices = positiveSlices,
                    total = total,
                    selectedId = selectedId,
                    expandAll = expandAllLegend,
                    currencySymbol = currencySymbol,
                    progress = sweepProgress.value,
                    onToggleSlice = { toggleSlice(it.id) },
                    onToggleExpand = { expandAllLegend = !expandAllLegend },
                )
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(chartSize)
                            .pointerInput(Unit) {
                                detectTapGestures { offset ->
                                    val cx = size.width / 2f
                                    val cy = size.height / 2f
                                    val dx = offset.x - cx
                                    val dy = offset.y - cy
                                    val dist = hypot(dx, dy)
                                    val strokePx = 20.dp.toPx()
                                    val padPx = strokePx / 2f + 10.dp.toPx()
                                    val radius = (min(size.width, size.height) / 2f) - padPx
                                    val innerR = (radius - strokePx / 2f - 8.dp.toPx()).coerceAtLeast(16f)
                                    val outerR = radius + strokePx / 2f + 14.dp.toPx()

                                    if (dist < innerR) {
                                        if (currentSelection != null) toggleSlice(null)
                                    } else if (dist <= outerR) {
                                        var deg = Math.toDegrees(atan2(dy.toDouble(), dx.toDouble())).toFloat() + 90f
                                        if (deg < 0f) deg += 360f
                                        var acc = 0f
                                        for (slice in currentSlices) {
                                            val sweep = (slice.valueCents.toFloat() / currentTotal.toFloat()) * 360f
                                            if (deg in acc..(acc + sweep)) {
                                                toggleSlice(slice.id)
                                                break
                                            }
                                            acc += sweep
                                        }
                                    }
                                }
                            }
                            .testTag("interactive_donut_canvas"),
                        contentAlignment = Alignment.Center,
                    ) {
                        val sliceScales = positiveSlices.map { slice ->
                            key(slice.id) {
                                animateFloatAsState(
                                    targetValue = if (slice.id == selectedId) 1f else 0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = Spring.DampingRatioNoBouncy),
                                    label = "slice_focus_${slice.id}",
                                ).value
                            }
                        }
                        val sliceAlphas = positiveSlices.map { slice ->
                            key(slice.id) {
                                val targetAlpha = when {
                                    selectedId == null -> 1f
                                    slice.id == selectedId -> 1f
                                    else -> 0.28f
                                }
                                animateFloatAsState(
                                    targetValue = targetAlpha,
                                    animationSpec = tween(180),
                                    label = "slice_alpha_${slice.id}",
                                ).value
                            }
                        }
                        val trackColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val baseStroke = 19.dp.toPx()
                            val pad = baseStroke / 2f + 10.dp.toPx()
                            val baseArcSize = Size(size.width - pad * 2, size.height - pad * 2)
                            drawArc(
                                color = trackColor,
                                startAngle = 0f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = baseArcSize,
                                style = Stroke(width = baseStroke, cap = StrokeCap.Butt),
                            )

                            val progress = sweepProgress.value
                            var startAngle = -90f
                            positiveSlices.forEachIndexed { idx, slice ->
                                val focus = sliceScales[idx]
                                val alpha = sliceAlphas[idx]
                                val fullSweep = (slice.valueCents.toFloat() / total.toFloat()) * 360f
                                val drawnSweep = (fullSweep * progress)
                                if (drawnSweep > 0.3f) {
                                    val expandedStroke = baseStroke + (focus * 6.5.dp.toPx())
                                    val expandOffset = focus * 2.5.dp.toPx()
                                    val arcTopLeft = Offset(pad - expandOffset, pad - expandOffset)
                                    val arcSize = Size(baseArcSize.width + expandOffset * 2, baseArcSize.height + expandOffset * 2)
                                    drawArc(
                                        color = slice.color.copy(alpha = alpha),
                                        startAngle = startAngle,
                                        sweepAngle = max(1.4f, drawnSweep - 1.6f),
                                        useCenter = false,
                                        topLeft = arcTopLeft,
                                        size = arcSize,
                                        style = Stroke(width = expandedStroke, cap = StrokeCap.Butt),
                                    )
                                }
                                startAngle += fullSweep
                            }
                        }
                        AnimatedContent(
                            targetState = selectedSlice,
                            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(120)) },
                            label = "donut_center_readout",
                        ) { active ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(horizontal = 24.dp),
                            ) {
                                if (active != null) {
                                    val pct = (active.valueCents.toDouble() / total.toDouble()) * 100.0
                                    Text(
                                        text = active.label,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.SemiBold),
                                        color = semantic.textMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = Formatters.formatMoney(active.valueCents, currencySymbol, showDecimals = false),
                                        style = MoneySmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                        color = active.color,
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = Formatters.formatPercent(pct, 1),
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                        color = semantic.textMuted,
                                    )
                                } else {
                                    Text(
                                        text = centerLabel.uppercase(java.util.Locale.ROOT),
                                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.6.sp),
                                        color = semantic.textMuted,
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = centerValue,
                                        style = MoneySmallStyle.copy(fontWeight = FontWeight.Bold, fontSize = 13.sp),
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }

                    val displayed = if (expandAllLegend) positiveSlices else positiveSlices.take(6)
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        displayed.forEach { s ->
                            val isSelected = s.id == selectedId
                            val pct = (s.valueCents.toDouble() / total.toDouble()) * 100.0
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isSelected) s.color.copy(alpha = 0.12f) else Color.Transparent)
                                    .clickable { toggleSlice(s.id) }
                                    .padding(horizontal = 6.dp, vertical = 5.dp)
                                    .testTag("donut_legend_${s.id}"),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(if (isSelected) 11.dp else 9.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (selectedId == null || isSelected) s.color else s.color.copy(alpha = 0.35f),
                                        ),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = s.label,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (selectedId == null || isSelected) MaterialTheme.colorScheme.onSurface else semantic.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = Formatters.formatPercent(pct, 0),
                                    style = MoneySmallStyle.copy(
                                        fontSize = 11.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    ),
                                    color = if (isSelected) s.color else semantic.textMuted,
                                )
                            }
                        }
                        if (positiveSlices.size > 6) {
                            Text(
                                text = if (expandAllLegend) "Show top 6" else "+${positiveSlices.size - 6} more",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .clickable { expandAllLegend = !expandAllLegend }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                                    .testTag("donut_legend_expand"),
                            )
                        }
                    }
                }
            }
        }

        // Interactive detail bar shown when a slice is tapped, or subtle hint when idle
        AnimatedVisibility(visible = selectedSlice != null) {
            selectedSlice?.let { active ->
                val pct = (active.valueCents.toDouble() / total.toDouble()) * 100.0
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = active.color.copy(alpha = 0.09f),
                    border = BorderStroke(0.9.dp, active.color.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth().testTag("donut_detail_banner"),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(active.color),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = active.label,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            val countPart = active.count?.let { " • $it ${if (it == 1) "item" else "items"}" } ?: ""
                            Text(
                                text = "${Formatters.formatMoney(active.valueCents, currencySymbol)} (${Formatters.formatPercent(pct, 1)})$countPart",
                                style = MoneySmallStyle.copy(fontSize = 11.5.sp),
                                color = semantic.textMuted,
                            )
                        }
                        if (onSliceAction != null) {
                            FilledTonalButton(
                                onClick = { onSliceAction(active) },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                shape = RoundedCornerShape(9.dp),
                                modifier = Modifier.testTag("donut_view_items_button"),
                            ) {
                                Text(actionLabel, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                                Spacer(modifier = Modifier.width(3.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(14.dp))
                            }
                        }
                        IconButton(
                            onClick = { toggleSlice(null) },
                            modifier = Modifier.testTag("donut_clear_selection"),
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
        if (selectedSlice == null) {
            Text(
                text = if (isBarMode) "Tap any bar to inspect details" else "Tap a slice or category to inspect details",
                style = MaterialTheme.typography.labelSmall,
                color = semantic.textMuted.copy(alpha = 0.78f),
            )
        }
    }
}

@Composable
private fun InteractiveRankingBars(
    slices: List<DonutSlice>,
    total: Long,
    selectedId: String?,
    expandAll: Boolean,
    currencySymbol: String,
    progress: Float,
    onToggleSlice: (DonutSlice) -> Unit,
    onToggleExpand: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val maxVal = slices.maxOf { it.valueCents }.coerceAtLeast(1L).toFloat()
    val shown = if (expandAll) slices else slices.take(6)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        shown.forEach { s ->
            val isSelected = s.id == selectedId
            val pct = (s.valueCents.toDouble() / total.toDouble()) * 100.0
            val barFraction = ((s.valueCents.toFloat() / maxVal) * progress).coerceIn(0.02f, 1f)
            val dimmed = selectedId != null && !isSelected

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (isSelected) s.color.copy(alpha = 0.11f) else Color.Transparent,
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onToggleSlice(s) }
                    .padding(horizontal = 6.dp, vertical = 4.dp)
                    .testTag("ranking_bar_${s.id}"),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(if (dimmed) s.color.copy(alpha = 0.35f) else s.color),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = s.label,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            ),
                            color = if (dimmed) semantic.textMuted else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            text = "${Formatters.formatMoney(s.valueCents, currencySymbol, showDecimals = false)} • ${Formatters.formatPercent(pct, 0)}",
                            style = MoneySmallStyle.copy(
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            ),
                            color = if (isSelected) s.color else semantic.textMuted,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isSelected) 11.dp else 8.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(barFraction)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(999.dp))
                                .background(if (dimmed) s.color.copy(alpha = 0.28f) else s.color),
                        )
                    }
                }
            }
        }
        if (slices.size > 6) {
            Text(
                text = if (expandAll) "Show top 6" else "+${slices.size - 6} more",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable(onClick = onToggleExpand)
                    .padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
    }
}

data class GroupedBarPoint(val label: String, val seriesA: Long, val seriesB: Long)

@Composable
fun GroupedBarChart(
    points: List<GroupedBarPoint>,
    seriesAColor: Color,
    seriesBColor: Color,
    seriesALabel: String,
    seriesBLabel: String,
    modifier: Modifier = Modifier,
) {
    val semantic = LocalSemanticColors.current
    if (points.isEmpty()) return
    val maxVal = points.maxOf { max(it.seriesA, it.seriesB) }.coerceAtLeast(1L).toFloat()

    Column(modifier = modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.padding(bottom = 12.dp)) {
            LegendDot(seriesALabel, seriesAColor)
            LegendDot(seriesBLabel, seriesBColor)
        }
        val gridColor = semantic.border
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            val slotW = size.width / points.size
            val barW = (slotW * 0.28f).coerceAtMost(28.dp.toPx())
            val gap = 4.dp.toPx()

            for (i in 0..3) {
                val y = size.height * (i / 3f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
            }

            points.forEachIndexed { idx, p ->
                val centerX = slotW * idx + slotW / 2f
                val hA = (p.seriesA.toFloat() / maxVal) * (size.height - 8.dp.toPx())
                val hB = (p.seriesB.toFloat() / maxVal) * (size.height - 8.dp.toPx())

                drawRoundRect(
                    color = seriesAColor,
                    topLeft = Offset(centerX - barW - gap / 2f, size.height - hA),
                    size = Size(barW, max(2f, hA)),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )
                drawRoundRect(
                    color = seriesBColor,
                    topLeft = Offset(centerX + gap / 2f, size.height - hB),
                    size = Size(barW, max(2f, hB)),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            points.forEach { p ->
                Text(
                    text = p.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

@Composable
fun LineTrendChart(
    labels: List<String>,
    values: List<Long>,
    modifier: Modifier = Modifier,
    lineColor: Color = MaterialTheme.colorScheme.primary,
) {
    val semantic = LocalSemanticColors.current
    if (values.isEmpty()) return
    val minV = values.minOrNull()?.toFloat() ?: 0f
    val maxV = values.maxOrNull()?.toFloat() ?: 1f
    val span = (maxV - minV).coerceAtLeast(1f)
    val gridColor = semantic.border

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(160.dp),
        ) {
            for (i in 0..3) {
                val y = size.height * (i / 3f)
                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 0.8.dp.toPx())
            }
            val padY = 12.dp.toPx()
            val usableH = size.height - padY * 2
            val stepX = if (values.size > 1) size.width / (values.size - 1) else size.width

            val pts = values.mapIndexed { i, v ->
                val x = if (values.size > 1) i * stepX else size.width / 2f
                val y = padY + usableH * (1f - (v.toFloat() - minV) / span)
                Offset(x, y)
            }

            if (pts.size >= 2) {
                val fillPath = Path().apply {
                    moveTo(pts.first().x, size.height)
                    pts.forEach { lineTo(it.x, it.y) }
                    lineTo(pts.last().x, size.height)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        listOf(lineColor.copy(alpha = 0.24f), lineColor.copy(alpha = 0.01f)),
                    ),
                )
                val linePath = Path().apply {
                    moveTo(pts.first().x, pts.first().y)
                    for (i in 1 until pts.size) {
                        lineTo(pts[i].x, pts[i].y)
                    }
                }
                drawPath(
                    path = linePath,
                    color = lineColor,
                    style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round),
                )
            }
            pts.forEach { pt ->
                drawCircle(color = lineColor, radius = 4.2.dp.toPx(), center = pt)
                drawCircle(color = Color.White, radius = 2.dp.toPx(), center = pt)
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            labels.forEach { l ->
                Text(
                    text = l,
                    style = MaterialTheme.typography.labelSmall,
                    color = semantic.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

data class TreemapCell(val label: String, val valueCents: Long, val color: Color, val subtitle: String)

@Composable
fun SpendingTreemap(
    cells: List<TreemapCell>,
    modifier: Modifier = Modifier,
) {
    val active = cells.filter { it.valueCents > 0 }.sortedByDescending { it.valueCents }.take(8)
    if (active.isEmpty()) return
    val total = active.sumOf { it.valueCents }.coerceAtLeast(1L).toFloat()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        val top = active.take(3)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            top.forEach { c ->
                val weight = (c.valueCents.toFloat() / total).coerceAtLeast(0.16f)
                TreemapTile(c, Modifier.weight(weight).fillMaxHeight())
            }
        }
        val rest = active.drop(3)
        if (rest.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(70.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rest.forEach { c ->
                    val weight = (c.valueCents.toFloat() / total).coerceAtLeast(0.12f)
                    TreemapTile(c, Modifier.weight(weight).fillMaxHeight())
                }
            }
        }
    }
}

@Composable
private fun TreemapTile(cell: TreemapCell, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = cell.color,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = cell.label,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = cell.subtitle,
                style = MoneySmallStyle.copy(fontSize = 10.5.sp),
                color = Color.White.copy(alpha = 0.92f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = LocalSemanticColors.current.textMuted,
        )
    }
}

fun parseHexColor(hex: String, fallback: Color = ChartPalette[0]): Color {
    return try {
        Color(hex.toColorInt())
    } catch (_: Throwable) {
        fallback
    }
}

@Composable
fun KeyValueRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: (() -> Unit)? = null,
) {
    val mod = if (onClick != null) {
        Modifier
            .fillMaxWidth()
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp)
    } else {
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
    }
    Row(
        modifier = mod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalSemanticColors.current.textMuted,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = value,
            style = MoneyMediumStyle,
            color = valueColor,
        )
    }
}
