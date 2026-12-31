package com.example.parser

class FnbParser : BankParser {
    override val bankName = "FNB"
    override fun canParse(firstPageText: String): Boolean {
        val low = firstPageText.lowercase(java.util.Locale.ROOT)
        return low.contains("first national bank") || Regex("\\bfnb\\b").containsMatchIn(low) || low.contains("firstrand")
    }
    override fun parse(fullText: String) = GenericTableParser.parseWithBalanceInference(bankName, fullText)
}

class AbsaParser : BankParser {
    override val bankName = "ABSA"
    override fun canParse(firstPageText: String): Boolean {
        val low = firstPageText.lowercase(java.util.Locale.ROOT)
        return low.contains("absa bank") || Regex("\\babsa\\b").containsMatchIn(low)
    }
    override fun parse(fullText: String) = GenericTableParser.parseWithBalanceInference(bankName, fullText)
}

class StandardBankParser : BankParser {
    override val bankName = "Standard Bank"
    override fun canParse(firstPageText: String): Boolean {
        val low = firstPageText.lowercase(java.util.Locale.ROOT)
        return low.contains("standard bank") || low.contains("sbsa") || low.contains("mymo")
    }
    override fun parse(fullText: String) = GenericTableParser.parseWithBalanceInference(bankName, fullText)
}

class NedbankParser : BankParser {
    override val bankName = "Nedbank"
    override fun canParse(firstPageText: String): Boolean {
        val low = firstPageText.lowercase(java.util.Locale.ROOT)
        return low.contains("nedbank") || low.contains("greenbacks")
    }
    override fun parse(fullText: String) = GenericTableParser.parseWithBalanceInference(bankName, fullText)
}

class InvestecParser : BankParser {
    override val bankName = "Investec"
    override fun canParse(firstPageText: String): Boolean {
        return firstPageText.lowercase(java.util.Locale.ROOT).contains("investec")
    }
    override fun parse(fullText: String) = GenericTableParser.parseWithBalanceInference(bankName, fullText)
}

class TymeBankParser : BankParser {
    override val bankName = "TymeBank"
    override fun canParse(firstPageText: String): Boolean {
        val low = firstPageText.lowercase(java.util.Locale.ROOT)
        return low.contains("tymebank") || low.contains("tyme bank") || low.contains("goal save")
    }
    override fun parse(fullText: String) = GenericTableParser.parseWithBalanceInference(bankName, fullText)
}

class DiscoveryBankParser : BankParser {
    override val bankName = "Discovery Bank"
    override fun canParse(firstPageText: String): Boolean {
        val low = firstPageText.lowercase(java.util.Locale.ROOT)
        return low.contains("discovery bank") || (low.contains("discovery") && low.contains("vitality money"))
    }
    override fun parse(fullText: String) = GenericTableParser.parseWithBalanceInference(bankName, fullText)
}

object BankParserRegistry {
    val parsers: List<BankParser> = listOf(
        CapitecParser(),
        FnbParser(),
        AbsaParser(),
        StandardBankParser(),
        NedbankParser(),
        InvestecParser(),
        TymeBankParser(),
        DiscoveryBankParser(),
    )

    fun detectParser(firstPageText: String, preferredBank: String? = null): BankParser {
        if (!preferredBank.isNullOrBlank() && preferredBank != "Auto") {
            parsers.firstOrNull { it.bankName.equals(preferredBank, ignoreCase = true) }?.let { return it }
        }
        return parsers.firstOrNull { it.canParse(firstPageText) } ?: CapitecParser()
    }
}
