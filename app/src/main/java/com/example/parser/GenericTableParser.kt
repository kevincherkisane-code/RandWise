package com.example.parser

import com.example.core.Formatters
import kotlin.math.abs

/**
 * Shared header-aware & balance-movement inference engine for South African bank statements.
 * Extracts account holder, period, opening/closing balance, reconciles transactions,
 * and emits a clear warning when balances do not reconcile.
 */
object GenericTableParser {

    private val DATE_START_REGEX = Regex(
        "^\\s*(\\d{4}[-/]\\d{1,2}[-/]\\d{1,2}|\\d{1,2}[/\\-.]\\d{1,2}[/\\-.]\\d{2,4}|\\d{1,2}\\s+[A-Za-z]{3}(?:\\s+\\d{2,4})?)\\s+(.+)$",
    )

    private val MONEY_TOKEN_REGEX = Regex(
        "[-+]?\\(?R?\\s*\\d{1,3}(?:[\\s,]\\d{3})*[.,]\\d{2}\\)?[-+]?(?:\\s*(?:DR|CR|Dt|Kt))?",
        RegexOption.IGNORE_CASE,
    )

    fun extractAccountHolder(text: String): String {
        val patterns = listOf(
            Regex("(?:Account\\s+Holder|Client\\s+Name|Customer\\s+Name|Name)\\s*[:\\-]\\s*([A-Za-z][A-Za-z\\s.'-]{2,45})", RegexOption.IGNORE_CASE),
            Regex("(?:MR|MRS|MS|MISS|DR|PROF)\\.?\\s+([A-Z][A-Z\\s.'-]{2,40})"),
        )
        for (p in patterns) {
            p.find(text)?.groupValues?.getOrNull(1)?.trim()?.takeIf { it.length >= 3 }?.let {
                return Formatters.sanitizeDisplayText(it)
            }
        }
        return "Account Holder"
    }

    fun extractMaskedAccount(text: String): String {
        val patterns = listOf(
            Regex("(?:Account\\s+(?:Number|No\\.?)|Acc\\s+No\\.?)\\s*[:\\-]?\\s*[\\d*\\s-]{4,20}(\\d{4})", RegexOption.IGNORE_CASE),
            Regex("\\*{3,}(\\d{4})"),
        )
        for (p in patterns) {
            p.find(text)?.groupValues?.getOrNull(1)?.let { last4 ->
                return "****$last4"
            }
        }
        return "****0000"
    }

    fun extractOpeningClosing(text: String): Pair<Long, Long> {
        val openingPatterns = listOf(
            Regex("(?:Opening|Open|Brought\\s+Forward|Balance\\s+B/F)\\s+(?:Balance)?\\s*[:\\-]?\\s*(" + MONEY_TOKEN_REGEX.pattern + ")", RegexOption.IGNORE_CASE),
            Regex("Balance\\s+brought\\s+forward\\s*[:\\-]?\\s*(" + MONEY_TOKEN_REGEX.pattern + ")", RegexOption.IGNORE_CASE),
        )
        val closingPatterns = listOf(
            Regex("(?:Closing|Close|Current|Ending|Carried\\s+Forward|Balance\\s+C/F)\\s+(?:Balance)?\\s*[:\\-]?\\s*(" + MONEY_TOKEN_REGEX.pattern + ")", RegexOption.IGNORE_CASE),
            Regex("Available\\s+Balance\\s*[:\\-]?\\s*(" + MONEY_TOKEN_REGEX.pattern + ")", RegexOption.IGNORE_CASE),
        )
        val open = openingPatterns.firstNotNullOfOrNull { p ->
            p.find(text)?.groupValues?.getOrNull(1)?.let { Formatters.parseMoneyToCents(it) }
        } ?: 0L
        val close = closingPatterns.firstNotNullOfOrNull { p ->
            p.find(text)?.groupValues?.getOrNull(1)?.let { Formatters.parseMoneyToCents(it) }
        } ?: open
        return open to close
    }

    fun parseWithBalanceInference(
        bankName: String,
        fullText: String,
        fallbackYear: Int = 2026,
        lineCategoryExtractor: ((String) -> Pair<String, String?>)? = null,
    ): ParsedStatement {
        val lines = fullText.lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }

        val headerText = lines.take(45).joinToString("\n")
        val holder = extractAccountHolder(headerText)
        val maskedAcc = extractMaskedAccount(headerText)
        val (openingHint, closingHint) = extractOpeningClosing(fullText)

        // Detect header columns if present (date, description, debit, credit, amount, balance)
        val hasDebitCreditCols = lines.any { l ->
            val low = l.lowercase(java.util.Locale.ROOT)
            low.contains("debit") && low.contains("credit")
        }

        val rawTxs = mutableListOf<ParsedTransaction>()
        var previousBalance: Long? = if (openingHint != 0L) openingHint else null

        for (line in lines) {
            val low = line.lowercase(java.util.Locale.ROOT)
            if (low.startsWith("date ") && (low.contains("description") || low.contains("details"))) continue
            if (low.contains("opening balance") || low.contains("closing balance") || low.contains("brought forward")) {
                continue
            }

            val dateMatch = DATE_START_REGEX.find(line) ?: continue
            val isoDate = Formatters.parseDateToIso(dateMatch.groupValues[1], fallbackYear) ?: continue
            val rest = dateMatch.groupValues[2].trim()

            val moneyMatches = MONEY_TOKEN_REGEX.findAll(rest).toList()
            if (moneyMatches.isEmpty()) continue

            val firstMoneyStart = moneyMatches.first().range.first
            var rawDesc = rest.substring(0, firstMoneyStart).trim()
            if (rawDesc.length < 2) {
                rawDesc = rest.replace(MONEY_TOKEN_REGEX, " ").trim()
            }
            val (cleanDesc, sourceLabel) = if (lineCategoryExtractor != null) {
                lineCategoryExtractor(rawDesc)
            } else {
                Formatters.sanitizeDisplayText(rawDesc) to null
            }
            if (cleanDesc.isEmpty()) continue

            val amountRaw = if (moneyMatches.size >= 2) {
                moneyMatches[moneyMatches.size - 2].value
            } else {
                moneyMatches.last().value
            }
            val balanceRaw = if (moneyMatches.size >= 2) moneyMatches.last().value else null

            val parsedAmount = Formatters.parseMoneyToCents(amountRaw) ?: continue
            val parsedBalance = balanceRaw?.let { Formatters.parseMoneyToCents(it) }

            val isDebit = when {
                parsedBalance != null && previousBalance != null && parsedBalance != previousBalance -> {
                    parsedBalance < previousBalance
                }
                amountRaw.contains("CR", ignoreCase = true) || amountRaw.contains("Kt", ignoreCase = true) -> false
                amountRaw.contains("DR", ignoreCase = true) || amountRaw.contains("Dt", ignoreCase = true) -> true
                parsedAmount < 0 -> true
                hasDebitCreditCols && rest.contains("CR", ignoreCase = true) -> false
                else -> inferDirectionFromDescription(cleanDesc)
            }

            if (parsedBalance != null) {
                previousBalance = parsedBalance
            }

            rawTxs.add(
                ParsedTransaction(
                    dateIso = isoDate,
                    description = cleanDesc,
                    amountCents = abs(parsedAmount),
                    isDebit = isDebit,
                    balanceAfterCents = parsedBalance,
                    sourceCategoryLabel = sourceLabel,
                ),
            )
        }

        val opening = if (openingHint != 0L) openingHint else {
            val first = rawTxs.firstOrNull()
            if (first?.balanceAfterCents != null) {
                if (first.isDebit) first.balanceAfterCents + first.amountCents
                else first.balanceAfterCents - first.amountCents
            } else 0L
        }
        val closing = if (closingHint != 0L) closingHint else {
            rawTxs.lastOrNull()?.balanceAfterCents ?: computeRunningClose(opening, rawTxs)
        }

        val computedClose = computeRunningClose(opening, rawTxs)
        val diff = abs(computedClose - closing)
        val reconciled = rawTxs.isNotEmpty() && diff <= 100L // within R 1.00 rounding
        val warning = when {
            rawTxs.isEmpty() -> "No transactions could be extracted. Verify this is a text-based $bankName statement PDF."
            !reconciled -> "Balance reconciliation warning: calculated closing ${Formatters.formatMoney(computedClose)} differs from statement closing ${Formatters.formatMoney(closing)} by ${Formatters.formatMoney(diff)}."
            else -> null
        }

        val sortedDates = rawTxs.map { it.dateIso }.sorted()
        val periodStart = sortedDates.firstOrNull() ?: "${fallbackYear}-01-01"
        val periodEnd = sortedDates.lastOrNull() ?: periodStart

        return ParsedStatement(
            bankName = bankName,
            accountHolder = holder,
            accountNumberMasked = maskedAcc,
            periodStart = periodStart,
            periodEnd = periodEnd,
            openingBalanceCents = opening,
            closingBalanceCents = closing,
            transactions = rawTxs,
            reconciled = reconciled,
            warningMessage = warning,
        )
    }

    private fun computeRunningClose(opening: Long, txs: List<ParsedTransaction>): Long {
        var bal = opening
        for (tx in txs) {
            bal += if (tx.isDebit) -tx.amountCents else tx.amountCents
        }
        return bal
    }

    private fun inferDirectionFromDescription(desc: String): Boolean {
        val low = desc.lowercase(java.util.Locale.ROOT)
        val creditHints = listOf("salary", "payroll", "deposit", "refund", "interest received", "cashback", "payment received", "credit")
        return creditHints.none { low.contains(it) }
    }
}
