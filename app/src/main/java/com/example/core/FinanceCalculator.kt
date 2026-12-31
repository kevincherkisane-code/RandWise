package com.example.core

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min

/**
 * Pure Kotlin calculation engine for every money rule in RandWise.
 * Easy to verify thoroughly in JVM unit tests without Android dependencies.
 */
object FinanceCalculator {

    data class TxInput(
        val id: Long,
        val accountId: Long,
        val dateIso: String,
        val description: String,
        val amountCents: Long,
        val isDebit: Boolean,
        val categoryId: Long?,
        val categoryName: String,
        val bucket: String, // NEED, WANT, INVEST, INCOME, TRANSFER, SAVINGS
        val isTransfer: Boolean,
    )

    data class AccountInput(
        val id: Long,
        val isLiability: Boolean,
        val balanceCents: Long,
    )

    data class MonthSummary(
        val monthIso: String,
        val incomeCents: Long,
        val spendingCents: Long,
        val savingsAndInvestCents: Long,
        val netCashFlowCents: Long,
        val trueSavingsRatePct: Double,
        val netCashFlowRatePct: Double,
        val needCents: Long,
        val wantCents: Long,
        val investCents: Long,
        val isComplete: Boolean,
    )

    enum class PaceStatus { GREEN, AMBER, RED }

    data class BudgetPaceResult(
        val categoryId: Long,
        val categoryName: String,
        val limitCents: Long,
        val spentCents: Long,
        val projectedMonthEndCents: Long,
        val expectedTodayCents: Long,
        val utilizationPct: Double,
        val projectedPct: Double,
        val status: PaceStatus,
    )

    data class GoalProjection(
        val monthsRemaining: Int?,
        val finishDateIso: String?,
        val interestEarnedCents: Long,
        val maturityAmountCents: Long,
        val progressPct: Double,
    )

    data class RecurringPaymentItem(
        val description: String,
        val normalizedKey: String,
        val amountCents: Long,
        val averageDayOfMonth: Int,
        val occurrences: Int,
        val monthsSeen: List<String>,
        val lastDateIso: String,
        val categoryName: String,
        val isDebit: Boolean,
    )

    data class ForecastMonth(
        val monthIso: String,
        val projectedIncomeCents: Long,
        val projectedExpenseCents: Long,
        val onceOffCents: Long,
        val projectedNetCents: Long,
        val cumulativeBalanceCents: Long,
    )

    data class AuditMetric(
        val title: String,
        val grade: String, // A, B, C, D, F
        val actualPct: Double,
        val targetLabel: String,
        val summary: String,
        val actionText: String,
        val targetRoute: String,
        val status: PaceStatus,
        val priority: Int,
    )

    data class WeeklyBucket(
        val label: String,
        val startIso: String,
        val endIso: String,
        val incomeCents: Long,
        val spendingCents: Long,
        val netCents: Long,
    )

    private val TRANSFER_KEYWORDS = listOf(
        "transfer", "trf", "tfr", "internal", "inter account", "inter-account",
        "own account", "from savings", "to savings", "payment to card", "credit card payment",
        "eft to own", "move to", "immediate payment own", "account transfer", "live better",
    )

    fun hasTransferWording(description: String): Boolean {
        val norm = Formatters.normalizeText(description)
        return TRANSFER_KEYWORDS.any { norm.contains(it) }
    }

    /**
     * Detect internal transfers as matching debit & credit, same exact amount,
     * at most 1 day apart, across two DIFFERENT accounts, with transfer wording
     * on at least one side.
     * Returns pairs of (debitTxId, creditTxId).
     */
    fun detectInternalTransfers(transactions: List<TxInput>): List<Pair<Long, Long>> {
        val debits = transactions.filter { it.isDebit }.sortedBy { it.dateIso }
        val credits = transactions.filter { !it.isDebit }.sortedBy { it.dateIso }
        val usedCredits = mutableSetOf<Long>()
        val pairs = mutableListOf<Pair<Long, Long>>()

        for (d in debits) {
            val match = credits.firstOrNull { c ->
                c.id !in usedCredits &&
                    c.accountId != d.accountId &&
                    c.amountCents == d.amountCents &&
                    abs(dayEpoch(d.dateIso) - dayEpoch(c.dateIso)) <= 1L &&
                    (hasTransferWording(d.description) || hasTransferWording(c.description) ||
                        d.bucket == "TRANSFER" || c.bucket == "TRANSFER")
            }
            if (match != null) {
                usedCredits.add(match.id)
                pairs.add(d.id to match.id)
            }
        }
        return pairs
    }

    /**
     * Single canonical definition of a "complete month" used across EVERY screen:
     * A month YYYY-MM is complete if it is strictly BEFORE the current reference month
     * (todayIso.take(7)), OR if it contains transactions spanning both day <= 5 and day >= 25.
     */
    fun isCompleteMonth(monthIso: String, transactions: List<TxInput>, todayIso: String): Boolean {
        val currentMonth = todayIso.take(7)
        if (monthIso < currentMonth) return true
        val monthDays = transactions
            .filter { it.dateIso.startsWith(monthIso) }
            .mapNotNull { it.dateIso.substringAfterLast("-").toIntOrNull() }
        if (monthDays.isEmpty()) return false
        return monthDays.min() <= 5 && monthDays.max() >= 25
    }

    fun computeMonthSummaries(
        transactions: List<TxInput>,
        todayIso: String,
    ): List<MonthSummary> {
        val nonTransfer = transactions.filter { !it.isTransfer }
        val byMonth = nonTransfer.groupBy { it.dateIso.take(7) }.toSortedMap()
        return byMonth.map { (monthIso, txs) ->
            val income = txs.filter { !it.isDebit }.sumOf { it.amountCents }
            val spending = txs.filter { it.isDebit }.sumOf { it.amountCents }
            val savingsAndInvest = txs.filter {
                it.isDebit && (it.bucket == "SAVINGS" || it.bucket == "INVEST")
            }.sumOf { it.amountCents }
            val need = txs.filter { it.isDebit && it.bucket == "NEED" }.sumOf { it.amountCents }
            val want = txs.filter { it.isDebit && it.bucket == "WANT" }.sumOf { it.amountCents }
            val invest = txs.filter {
                it.isDebit && (it.bucket == "INVEST" || it.bucket == "SAVINGS")
            }.sumOf { it.amountCents }
            val net = income - spending
            val trueSavingsRate = if (income > 0) (savingsAndInvest.toDouble() / income) * 100.0 else 0.0
            val netCashFlowRate = if (income > 0) (net.toDouble() / income) * 100.0 else 0.0
            MonthSummary(
                monthIso = monthIso,
                incomeCents = income,
                spendingCents = spending,
                savingsAndInvestCents = savingsAndInvest,
                netCashFlowCents = net,
                trueSavingsRatePct = trueSavingsRate,
                netCashFlowRatePct = netCashFlowRate,
                needCents = need,
                wantCents = want,
                investCents = invest,
                isComplete = isCompleteMonth(monthIso, transactions, todayIso),
            )
        }
    }

    /**
     * Averages ALWAYS use complete months only.
     */
    fun averageCompleteMonthStats(summaries: List<MonthSummary>): Pair<Long, Long> {
        val complete = summaries.filter { it.isComplete }
        if (complete.isEmpty()) return 0L to 0L
        val avgIncome = complete.sumOf { it.incomeCents } / complete.size
        val avgSpending = complete.sumOf { it.spendingCents } / complete.size
        return avgIncome to avgSpending
    }

    /**
     * Net worth combines the latest balance of every account, keeping user-entered liabilities.
     */
    fun computeNetWorth(accounts: List<AccountInput>): Triple<Long, Long, Long> {
        var assets = 0L
        var liabilities = 0L
        for (a in accounts) {
            if (a.isLiability) {
                liabilities += abs(a.balanceCents)
            } else {
                assets += a.balanceCents
            }
        }
        return Triple(assets, liabilities, assets - liabilities)
    }

    /**
     * Budget Pace:
     * Red when over budget, Amber when projected exceeds budget by > 5%, Green otherwise.
     */
    fun computeBudgetPace(
        categoryId: Long,
        categoryName: String,
        limitCents: Long,
        spentCents: Long,
        dayOfMonth: Int,
        daysInMonth: Int,
    ): BudgetPaceResult {
        val safeDay = dayOfMonth.coerceIn(1, max(1, daysInMonth))
        val safeDays = max(1, daysInMonth)
        val expectedToday = if (limitCents > 0) (limitCents * safeDay) / safeDays else 0L
        val projected = if (safeDay > 0) (spentCents * safeDays) / safeDay else spentCents
        val utilPct = if (limitCents > 0) (spentCents.toDouble() / limitCents) * 100.0 else 0.0
        val projPct = if (limitCents > 0) (projected.toDouble() / limitCents) * 100.0 else 0.0
        val status = when {
            limitCents > 0 && spentCents > limitCents -> PaceStatus.RED
            limitCents > 0 && projPct > 105.0 -> PaceStatus.AMBER
            else -> PaceStatus.GREEN
        }
        return BudgetPaceResult(
            categoryId = categoryId,
            categoryName = categoryName,
            limitCents = limitCents,
            spentCents = spentCents,
            projectedMonthEndCents = projected,
            expectedTodayCents = expectedToday,
            utilizationPct = utilPct,
            projectedPct = projPct,
            status = status,
        )
    }

    /**
     * Interest-adjusted goal finish date calculator.
     * Uses compound monthly rate r = annualRate / 1200.
     */
    fun projectGoal(
        targetCents: Long,
        savedCents: Long,
        monthlyContributionCents: Long,
        annualInterestRatePct: Double,
        todayIso: String,
    ): GoalProjection {
        val progress = if (targetCents > 0) {
            min(100.0, max(0.0, (savedCents.toDouble() / targetCents) * 100.0))
        } else 0.0
        if (savedCents >= targetCents && targetCents > 0) {
            return GoalProjection(0, todayIso, 0L, savedCents, 100.0)
        }
        val remaining = targetCents - savedCents
        if (monthlyContributionCents <= 0 && annualInterestRatePct <= 0.0) {
            return GoalProjection(null, null, 0L, savedCents, progress)
        }
        val r = (annualInterestRatePct / 100.0) / 12.0
        var months = 0
        var balance = savedCents.toDouble()
        var totalInterest = 0.0
        val maxMonths = 600 // 50-year cap
        while (balance < targetCents && months < maxMonths) {
            val interest = balance * r
            totalInterest += interest
            balance += interest + monthlyContributionCents
            months++
        }
        if (balance < targetCents) {
            return GoalProjection(null, null, totalInterest.toLong(), balance.toLong(), progress)
        }
        return GoalProjection(
            monthsRemaining = months,
            finishDateIso = addMonthsIso(todayIso.take(7), months) + "-01",
            interestEarnedCents = totalInterest.toLong(),
            maturityAmountCents = balance.toLong(),
            progressPct = progress,
        )
    }

    /**
     * Recurring payments: same normalized description & amount in >= 2 different months
     * on a similar day of month (±4 days).
     */
    fun detectRecurringPayments(transactions: List<TxInput>): List<RecurringPaymentItem> {
        val eligible = transactions.filter { !it.isTransfer }
        val grouped = eligible.groupBy {
            val norm = Formatters.normalizeText(it.description)
                .replace(Regex("\\b\\d{2,}\\b"), "")
                .trim()
            "${if (it.isDebit) "D" else "C"}|$norm|${it.amountCents}"
        }
        val results = mutableListOf<RecurringPaymentItem>()
        for ((key, txs) in grouped) {
            val distinctMonths = txs.map { it.dateIso.take(7) }.distinct().sorted()
            if (distinctMonths.size < 2) continue
            val days = txs.mapNotNull { it.dateIso.substringAfterLast("-").toIntOrNull() }
            if (days.isEmpty()) continue
            val avgDay = days.sum() / days.size
            val spread = (days.maxOrNull() ?: avgDay) - (days.minOrNull() ?: avgDay)
            if (spread <= 6) {
                val sample = txs.maxByOrNull { it.dateIso } ?: txs.first()
                results.add(
                    RecurringPaymentItem(
                        description = sample.description,
                        normalizedKey = key,
                        amountCents = sample.amountCents,
                        averageDayOfMonth = avgDay,
                        occurrences = txs.size,
                        monthsSeen = distinctMonths,
                        lastDateIso = sample.dateIso,
                        categoryName = sample.categoryName,
                        isDebit = sample.isDebit,
                    ),
                )
            }
        }
        return results.sortedByDescending { it.amountCents }
    }

    /**
     * 6-month cash flow forecast from complete-month averages and known once-off items.
     */
    fun forecastCashFlow(
        startingBalanceCents: Long,
        avgMonthlyIncomeCents: Long,
        avgMonthlyExpenseCents: Long,
        startMonthIso: String,
        onceOffByMonth: Map<String, Long> = emptyMap(),
        months: Int = 6,
    ): List<ForecastMonth> {
        var running = startingBalanceCents
        return (1..months).map { offset ->
            val m = addMonthsIso(startMonthIso, offset)
            val onceOff = onceOffByMonth[m] ?: 0L
            val net = avgMonthlyIncomeCents - avgMonthlyExpenseCents + onceOff
            running += net
            ForecastMonth(
                monthIso = m,
                projectedIncomeCents = avgMonthlyIncomeCents,
                projectedExpenseCents = avgMonthlyExpenseCents,
                onceOffCents = onceOff,
                projectedNetCents = net,
                cumulativeBalanceCents = running,
            )
        }
    }

    /**
     * Weekly breakdown by calendar weeks (1-7, 8-14, 15-21, 22-end) OR payday cycles (default 25th).
     */
    fun computeWeeklyBreakdown(
        transactions: List<TxInput>,
        monthIso: String,
        paydayDay: Int = 25,
        usePaydayCycle: Boolean = false,
    ): List<WeeklyBucket> {
        val eligible = transactions.filter { !it.isTransfer }
        if (!usePaydayCycle) {
            val inMonth = eligible.filter { it.dateIso.startsWith(monthIso) }
            val ranges = listOf(1..7, 8..14, 15..21, 22..31)
            return ranges.mapIndexed { idx, r ->
                val slice = inMonth.filter {
                    val d = it.dateIso.substringAfterLast("-").toIntOrNull() ?: 1
                    d in r
                }
                val inc = slice.filter { !it.isDebit }.sumOf { it.amountCents }
                val exp = slice.filter { it.isDebit }.sumOf { it.amountCents }
                WeeklyBucket(
                    label = "Week ${idx + 1}",
                    startIso = "$monthIso-${r.first.toString().padStart(2, '0')}",
                    endIso = "$monthIso-${min(r.last, daysInMonth(monthIso)).toString().padStart(2, '0')}",
                    incomeCents = inc,
                    spendingCents = exp,
                    netCents = inc - exp,
                )
            }
        } else {
            val prevMonth = addMonthsIso(monthIso, -1)
            val startDay = paydayDay.coerceIn(1, 28)
            val startIso = "$prevMonth-${startDay.toString().padStart(2, '0')}"
            val endIso = "$monthIso-${(startDay - 1).coerceAtLeast(1).toString().padStart(2, '0')}"
            val startEp = dayEpoch(startIso)
            val endEp = dayEpoch(endIso)
            val cycleTxs = eligible.filter {
                val ep = dayEpoch(it.dateIso)
                ep in startEp..endEp
            }
            return (0..3).map { w ->
                val ws = startEp + w * 7L
                val we = if (w == 3) endEp else min(endEp, ws + 6L)
                val slice = cycleTxs.filter {
                    val ep = dayEpoch(it.dateIso)
                    ep in ws..we
                }
                val inc = slice.filter { !it.isDebit }.sumOf { it.amountCents }
                val exp = slice.filter { it.isDebit }.sumOf { it.amountCents }
                WeeklyBucket(
                    label = "Pay Wk ${w + 1}",
                    startIso = epochToIso(ws),
                    endIso = epochToIso(we),
                    incomeCents = inc,
                    spendingCents = exp,
                    netCents = inc - exp,
                )
            }
        }
    }

    /**
     * Financial Audit: graded scores for savings rate, cash flow, housing (<=30%),
     * food (<=15%), transport (<=10%), and investing, plus ranked actions.
     */
    fun computeFinancialAudit(
        transactions: List<TxInput>,
        summary: MonthSummary,
    ): List<AuditMetric> {
        val inc = max(1L, summary.incomeCents).toDouble()
        val hasIncome = summary.incomeCents > 0
        val nonTransferDebits = transactions.filter {
            !it.isTransfer && it.isDebit && it.dateIso.startsWith(summary.monthIso)
        }

        fun spendForKeywords(names: List<String>): Long {
            return nonTransferDebits.filter { tx ->
                val n = Formatters.normalizeText(tx.categoryName)
                names.any { n.contains(it) }
            }.sumOf { it.amountCents }
        }

        val housingPct = if (hasIncome) (spendForKeywords(listOf("rent", "bond", "housing", "mortgage")) / inc) * 100 else 0.0
        val foodPct = if (hasIncome) (spendForKeywords(listOf("grocer", "takeaway", "restaurant", "food")) / inc) * 100 else 0.0
        val transportPct = if (hasIncome) (spendForKeywords(listOf("transport", "fuel", "vehicle", "uber")) / inc) * 100 else 0.0
        val investPct = if (hasIncome) (summary.savingsAndInvestCents / inc) * 100 else 0.0
        val savRate = summary.trueSavingsRatePct
        val cfRate = summary.netCashFlowRatePct

        fun gradeHigherBetter(pct: Double, a: Double, b: Double, c: Double, d: Double): Pair<String, PaceStatus> = when {
            pct >= a -> "A" to PaceStatus.GREEN
            pct >= b -> "B" to PaceStatus.GREEN
            pct >= c -> "C" to PaceStatus.AMBER
            pct >= d -> "D" to PaceStatus.AMBER
            else -> "F" to PaceStatus.RED
        }

        fun gradeLowerBetter(pct: Double, a: Double, b: Double, c: Double, d: Double): Pair<String, PaceStatus> = when {
            pct <= a -> "A" to PaceStatus.GREEN
            pct <= b -> "B" to PaceStatus.GREEN
            pct <= c -> "C" to PaceStatus.AMBER
            pct <= d -> "D" to PaceStatus.AMBER
            else -> "F" to PaceStatus.RED
        }

        val (sg, ss) = gradeHigherBetter(savRate, 20.0, 15.0, 10.0, 5.0)
        val (cg, cs) = gradeHigherBetter(cfRate, 15.0, 8.0, 0.0, -5.0)
        val (hg, hs) = gradeLowerBetter(housingPct, 25.0, 30.0, 35.0, 42.0)
        val (fg, fs) = gradeLowerBetter(foodPct, 12.0, 15.0, 20.0, 25.0)
        val (tg, ts) = gradeLowerBetter(transportPct, 8.0, 10.0, 15.0, 20.0)
        val (ig, iStat) = gradeHigherBetter(investPct, 15.0, 10.0, 5.0, 1.0)

        fun prio(s: PaceStatus) = when (s) {
            PaceStatus.RED -> 1
            PaceStatus.AMBER -> 2
            PaceStatus.GREEN -> 3
        }

        return listOf(
            AuditMetric("Savings Rate", sg, savRate, "Target: ≥ 20%", "Savings + investing as % of income", "Review Goals & Savings", "goals", ss, prio(ss)),
            AuditMetric("Cash Flow", cg, cfRate, "Target: > 8% surplus", "Net surplus remaining after expenses", "Check Budgets & Pace", "budgets", cs, prio(cs)),
            AuditMetric("Housing Cost", hg, housingPct, "Target: ≤ 30%", "Rent, bond & housing share of income", "Inspect Housing Transactions", "transactions", hs, prio(hs)),
            AuditMetric("Food & Dining", fg, foodPct, "Target: ≤ 15%", "Groceries, takeaways & restaurants", "Tune Food Budgets", "budgets", fs, prio(fs)),
            AuditMetric("Transport", tg, transportPct, "Target: ≤ 10%", "Fuel, commuting & vehicle costs", "Review Transport Spend", "reports", ts, prio(ts)),
            AuditMetric("Investing", ig, investPct, "Target: ≥ 10%", "Long-term wealth building transfers", "Open Investments", "investments", iStat, prio(iStat)),
        ).sortedBy { it.priority }
    }

    /**
     * Rule-based smart tips derived strictly from the user's own numbers.
     */
    fun generateSmartTips(
        summary: MonthSummary,
        paceResults: List<BudgetPaceResult>,
        recurring: List<RecurringPaymentItem>,
        uncategorisedCount: Int,
        currency: String = "R",
    ): List<String> {
        val tips = mutableListOf<String>()
        if (summary.incomeCents == 0L && summary.spendingCents == 0L) {
            return listOf("Import your first South African bank statement PDF to unlock personalised insights.")
        }
        val overBudgets = paceResults.filter { it.status == PaceStatus.RED }
        if (overBudgets.isNotEmpty()) {
            val worst = overBudgets.maxBy { it.spentCents - it.limitCents }
            val diff = Formatters.formatMoney(worst.spentCents - worst.limitCents, currency)
            tips.add("${worst.categoryName} is over budget by $diff this month. Check individual items or adjust its limit.")
        }
        val amber = paceResults.filter { it.status == PaceStatus.AMBER }
        if (amber.isNotEmpty()) {
            val top = amber.first()
            tips.add("At your current pace, ${top.categoryName} is projected to finish at ${Formatters.formatPercent(top.projectedPct, 0)} of its budget.")
        }
        if (summary.incomeCents > 0) {
            if (summary.trueSavingsRatePct >= 20.0) {
                tips.add("Great discipline: your true savings rate is ${Formatters.formatPercent(summary.trueSavingsRatePct)} (meeting the 20% benchmark).")
            } else {
                val gap = ((summary.incomeCents * 0.20) - summary.savingsAndInvestCents).toLong().coerceAtLeast(0L)
                tips.add("Adding ${Formatters.formatMoney(gap, currency)}/month to savings or investments will reach the 20% savings benchmark.")
            }
        }
        if (recurring.isNotEmpty()) {
            val totalRec = recurring.filter { it.isDebit }.sumOf { it.amountCents }
            tips.add("Detected ${recurring.size} recurring items totalling ${Formatters.formatMoney(totalRec, currency)} per cycle.")
        }
        if (uncategorisedCount > 0) {
            tips.add("$uncategorisedCount transaction(s) are uncategorised. Classifying them improves reports and trains your local ML model.")
        }
        if (summary.netCashFlowCents < 0) {
            tips.add("Spending exceeded income by ${Formatters.formatMoney(abs(summary.netCashFlowCents), currency)} this period.")
        }
        return tips.take(5)
    }

    fun daysInMonth(monthIso: String): Int {
        val parts = monthIso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        return when (m) {
            1, 3, 5, 7, 8, 10, 12 -> 31
            4, 6, 9, 11 -> 30
            2 -> if ((y % 4 == 0 && y % 100 != 0) || y % 400 == 0) 29 else 28
            else -> 30
        }
    }

    fun addMonthsIso(monthIso: String, offset: Int): String {
        val parts = monthIso.split("-")
        val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
        val m = parts.getOrNull(1)?.toIntOrNull() ?: 1
        val total = y * 12 + (m - 1) + offset
        val ny = Math.floorDiv(total, 12)
        val nm = Math.floorMod(total, 12) + 1
        return "%04d-%02d".format(ny, nm)
    }

    /**
     * Civil days since Unix epoch (Howard Hinnant algorithm) — pure Kotlin, works API 24+.
     */
    fun dayEpoch(isoDate: String): Long {
        val parts = isoDate.split("-")
        if (parts.size != 3) return 0L
        var y = parts[0].toLongOrNull() ?: return 0L
        val m = parts[1].toLongOrNull() ?: return 0L
        val d = parts[2].toLongOrNull() ?: return 0L
        y -= if (m <= 2) 1 else 0
        val era = (if (y >= 0) y else y - 399) / 400
        val yoe = y - era * 400
        val doy = (153 * (m + if (m > 2) -3 else 9) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    fun epochToIso(zInput: Long): String {
        val z = zInput + 719468
        val era = (if (z >= 0) z else z - 146096) / 146097
        val doe = z - era * 146097
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        var y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153
        val d = doy - (153 * mp + 2) / 5 + 1
        val m = mp + if (mp < 10) 3 else -9
        y += if (m <= 2) 1 else 0
        return "%04d-%02d-%02d".format(y, m, d)
    }

    // Keep unused import warning clean
    @Suppress("unused")
    private fun _unusedMathCheck(x: Double) = ceil(ln(max(1.0, x)))
}
