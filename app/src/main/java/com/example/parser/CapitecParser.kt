package com.example.parser

import com.example.core.Formatters

/**
 * Capitec Bank parser handling BOTH tabular layouts and plain-text lines,
 * and mapping Capitec's built-in category labels to RandWise categories.
 */
class CapitecParser : BankParser {
    override val bankName: String = "Capitec"

    private val capitecCategoryMap = mapOf(
        "groceries" to "Groceries",
        "food" to "Groceries",
        "takeaways" to "Takeaways",
        "restaurants" to "Restaurants",
        "fuel" to "Fuel",
        "transport" to "Transport",
        "electricity" to "Utilities & Electricity",
        "utilities" to "Utilities & Electricity",
        "cellphone" to "Cellphone",
        "airtime" to "Cellphone",
        "internet" to "Wi-Fi",
        "wifi" to "Wi-Fi",
        "rent" to "Rent",
        "housing" to "Rent",
        "insurance" to "Insurance",
        "medical" to "Medical",
        "pharmacy" to "Medical",
        "clothing" to "Clothing & Shoes",
        "fees" to "Banking Fees",
        "bank fees" to "Banking Fees",
        "salary" to "Income",
        "income" to "Income",
        "transfer" to "Transfer",
        "savings" to "Savings",
        "investment" to "Investments",
        "investments" to "Investments",
        "entertainment" to "Entertainment",
        "personal care" to "Personal Care",
        "online shopping" to "Online & Digital",
        "digital" to "Online & Digital",
        "vehicle" to "Vehicle Maintenance",
    )

    override fun canParse(firstPageText: String): Boolean {
        val low = firstPageText.lowercase(java.util.Locale.ROOT)
        return low.contains("capitec") || low.contains("global one") || low.contains("live better")
    }

    override fun parse(fullText: String): ParsedStatement {
        return GenericTableParser.parseWithBalanceInference(
            bankName = bankName,
            fullText = fullText,
            lineCategoryExtractor = ::extractCapitecLabel,
        )
    }

    private fun extractCapitecLabel(rawDesc: String): Pair<String, String?> {
        val sanitized = Formatters.sanitizeDisplayText(rawDesc)
        val low = sanitized.lowercase(java.util.Locale.ROOT)
        for ((capLabel, appCategory) in capitecCategoryMap) {
            // Check trailing label or bracketed/pipe-separated Capitec category token
            val suffixRegex = Regex("(?:\\s{2,}|\\||\\-|\\s+\\[?)${Regex.escape(capLabel)}\\]?$", RegexOption.IGNORE_CASE)
            val match = suffixRegex.find(low)
            if (match != null && match.range.first > 3) {
                val cleaned = sanitized.substring(0, match.range.first).trim(' ', '-', '|', ',')
                return cleaned to appCategory
            }
        }
        return sanitized to null
    }
}
