package com.example.core

import java.security.MessageDigest
import kotlin.math.abs

/**
 * Pure formatting, normalization, sanitization, and hashing utilities.
 * Money is ALWAYS stored as integer cents (Long). Dates are ALWAYS ISO YYYY-MM-DD.
 */
object Formatters {

    /**
     * Format integer cents into South African Rand style: "R 1 234.56" or "-R 1 234.56".
     */
    fun formatMoney(
        cents: Long,
        currencySymbol: String = "R",
        showPlus: Boolean = false,
        showDecimals: Boolean = true,
    ): String {
        val negative = cents < 0
        val absCents = abs(cents)
        val rands = absCents / 100
        val rem = absCents % 100
        val randsStr = rands.toString()
        val grouped = buildString {
            for (i in randsStr.indices) {
                if (i > 0 && (randsStr.length - i) % 3 == 0) append(' ')
                append(randsStr[i])
            }
        }
        val sign = when {
            negative -> "-"
            showPlus && cents > 0 -> "+"
            else -> ""
        }
        val dec = if (showDecimals) ".${rem.toString().padStart(2, '0')}" else ""
        return "$sign$currencySymbol $grouped$dec"
    }

    fun formatPercent(value: Double, decimals: Int = 1): String {
        val formatStr = "%.${decimals}f%%"
        return String.format(java.util.Locale.US, formatStr, value)
    }

    /**
     * Convert ISO YYYY-MM-DD to display format (default DD/MM/YYYY).
     */
    fun formatDate(isoDate: String, pattern: String = "DD/MM/YYYY"): String {
        val parts = isoDate.split("-")
        if (parts.size != 3) return isoDate
        val (y, m, d) = parts
        return when (pattern) {
            "YYYY-MM-DD" -> "$y-$m-$d"
            "MM/DD/YYYY" -> "$m/$d/$y"
            else -> "$d/$m/$y"
        }
    }

    fun formatMonthLabel(monthIso: String): String {
        val parts = monthIso.split("-")
        if (parts.size != 2) return monthIso
        val months = listOf(
            "Jan", "Feb", "Mar", "Apr", "May", "Jun",
            "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
        )
        val idx = (parts[1].toIntOrNull() ?: 1).coerceIn(1, 12) - 1
        return "${months[idx]} ${parts[0]}"
    }

    fun normalizeText(raw: String): String {
        return raw
            .lowercase(java.util.Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    /**
     * Escape untrusted statement text for CSV/HTML/display safety.
     * Strips control characters and neutralizes leading formula chars in CSV.
     */
    fun sanitizeDisplayText(raw: String): String {
        return raw
            .replace(Regex("[\\u0000-\\u001F\\u007F]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun escapeCsvCell(raw: String): String {
        val cleaned = sanitizeDisplayText(raw)
        val formulaSafe = if (cleaned.isNotEmpty() && cleaned[0] in listOf('=', '+', '-', '@', '\t', '\r')) {
            "'$cleaned"
        } else {
            cleaned
        }
        val escaped = formulaSafe.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    fun escapeXml(raw: String): String {
        return raw
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
    }

    fun sha256(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun sha256Bytes(input: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest(input)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    /**
     * Transaction dedup hash:
     * Uses ISO date, normalized description, integer amountCents, isDebit, and occurrenceIndex
     * within the same statement so genuine repeat purchases on the same day are KEPT,
     * while overlapping statements merge cleanly.
     */
    fun transactionDedupHash(
        dateIso: String,
        description: String,
        amountCents: Long,
        isDebit: Boolean,
        occurrenceIndex: Int,
    ): String {
        val norm = normalizeText(description)
        val dir = if (isDebit) "D" else "C"
        return sha256("$dateIso|$norm|$amountCents|$dir|$occurrenceIndex")
    }

    /**
     * Parse South African money string like "1 234,56", "-R 1,234.56", "(450.00)", "1234.56-"
     * into signed integer cents.
     */
    fun parseMoneyToCents(raw: String): Long? {
        var s = raw.trim()
        if (s.isEmpty()) return null
        var negative = false
        if (s.startsWith("(") && s.endsWith(")")) {
            negative = true
            s = s.substring(1, s.length - 1)
        }
        if (s.endsWith("-")) {
            negative = true
            s = s.dropLast(1)
        }
        if (s.endsWith("DR", ignoreCase = true) || s.endsWith("Dt", ignoreCase = true)) {
            negative = true
            s = s.dropLast(2)
        }
        if (s.endsWith("CR", ignoreCase = true) || s.endsWith("Kt", ignoreCase = true)) {
            s = s.dropLast(2)
        }
        s = s.replace("R", "", ignoreCase = true)
            .replace("ZAR", "", ignoreCase = true)
            .replace("\u00A0", "")
            .replace(" ", "")
            .trim()
        if (s.startsWith("-")) {
            negative = true
            s = s.drop(1)
        } else if (s.startsWith("+")) {
            s = s.drop(1)
        }
        if (s.isEmpty()) return null

        // Handle SA comma-decimal vs dot-decimal
        val normalized = when {
            s.contains(',') && s.contains('.') -> {
                if (s.lastIndexOf(',') > s.lastIndexOf('.')) {
                    // 1.234,56 -> 1234.56
                    s.replace(".", "").replace(",", ".")
                } else {
                    // 1,234.56 -> 1234.56
                    s.replace(",", "")
                }
            }
            s.contains(',') -> {
                val afterComma = s.substringAfterLast(',')
                if (afterComma.length == 2 || afterComma.length == 1) {
                    s.replace(",", ".")
                } else {
                    s.replace(",", "")
                }
            }
            else -> s
        }
        val value = normalized.toDoubleOrNull() ?: return null
        val cents = kotlin.math.round(value * 100.0).toLong()
        return if (negative) -abs(cents) else cents
    }

    /**
     * Parse common South African statement date strings to ISO YYYY-MM-DD.
     */
    fun parseDateToIso(raw: String, fallbackYear: Int = 2026): String? {
        val s = raw.trim()
        // YYYY-MM-DD or YYYY/MM/DD
        Regex("^(\\d{4})[-/](\\d{1,2})[-/](\\d{1,2})$").find(s)?.let { m ->
            val y = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            val d = m.groupValues[3].toInt()
            if (mo in 1..12 && d in 1..31) {
                return "%04d-%02d-%02d".format(y, mo, d)
            }
        }
        // DD/MM/YYYY or DD-MM-YYYY or DD/MM/YY
        Regex("^(\\d{1,2})[/\\-.](\\d{1,2})[/\\-.](\\d{2,4})$").find(s)?.let { m ->
            val d = m.groupValues[1].toInt()
            val mo = m.groupValues[2].toInt()
            var y = m.groupValues[3].toInt()
            if (y < 100) y += 2000
            if (mo in 1..12 && d in 1..31) {
                return "%04d-%02d-%02d".format(y, mo, d)
            }
        }
        // DD MMM YYYY or DD MMM (e.g. "03 Feb 2026", "15 Mar")
        val monthMap = mapOf(
            "jan" to 1, "feb" to 2, "mar" to 3, "apr" to 4, "may" to 5, "jun" to 6,
            "jul" to 7, "aug" to 8, "sep" to 9, "oct" to 10, "nov" to 11, "dec" to 12,
        )
        Regex("^(\\d{1,2})\\s+([A-Za-z]{3,9})(?:\\s+(\\d{2,4}))?$").find(s)?.let { m ->
            val d = m.groupValues[1].toInt()
            val mo = monthMap[m.groupValues[2].take(3).lowercase(java.util.Locale.ROOT)] ?: return null
            var y = if (m.groupValues[3].isNotEmpty()) m.groupValues[3].toInt() else fallbackYear
            if (y < 100) y += 2000
            if (d in 1..31) {
                return "%04d-%02d-%02d".format(y, mo, d)
            }
        }
        return null
    }
}
