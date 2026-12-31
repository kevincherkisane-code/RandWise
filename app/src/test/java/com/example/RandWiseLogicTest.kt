package com.example

import com.example.core.FinanceCalculator
import com.example.core.Formatters
import com.example.ml.TransactionCategoriser
import com.example.parser.BankParserRegistry
import com.example.parser.CapitecParser
import org.junit.Assert.*
import org.junit.Test

class RandWiseLogicTest {

    @Test
    fun moneyFormattingAndParsing_handlesSouthAfricanStyle() {
        assertEquals("R 1 234.56", Formatters.formatMoney(123456L))
        assertEquals("-R 450.00", Formatters.formatMoney(-45000L))
        assertEquals("+R 25.50", Formatters.formatMoney(2550L, showPlus = true))
        assertEquals(123456L, Formatters.parseMoneyToCents("R 1 234,56"))
        assertEquals(-45025L, Formatters.parseMoneyToCents("(450.25)"))
        assertEquals(-980000L, Formatters.parseMoneyToCents("9 800.00 DR"))
        assertEquals(3850000L, Formatters.parseMoneyToCents("38,500.00 CR"))
    }

    @Test
    fun dateParsingAndFormatting_convertsIsoAndSaDates() {
        assertEquals("2026-12-27", Formatters.parseDateToIso("27/12/2026"))
        assertEquals("2026-02-03", Formatters.parseDateToIso("03 Feb 2026"))
        assertEquals("27/12/2026", Formatters.formatDate("2026-12-27", "DD/MM/YYYY"))
    }

    @Test
    fun dedupHash_preservesGenuineRepeatsWithinStatement() {
        val h1 = Formatters.transactionDedupHash("2026-12-10", "VIDA E CAFFE", 4500L, true, 0)
        val h2 = Formatters.transactionDedupHash("2026-12-10", "VIDA E CAFFE", 4500L, true, 1)
        val h1Overlap = Formatters.transactionDedupHash("2026-12-10", "VIDA E CAFFE", 4500L, true, 0)
        assertNotEquals(h1, h2)
        assertEquals(h1, h1Overlap)
    }

    @Test
    fun capitecParser_extractsTransactionsAndReconcilesBalances() {
        val sampleText = """
            CAPITEC BANK
            Global One Account Statement
            Account Holder: Thabo Mokoena
            Account Number: 1234564821
            Opening Balance: R 10 000.00
            Date Description Amount Balance
            01/12/2026 CHECKERS SIXTY60   Groceries -1 200.00 8 800.00
            02/12/2026 ENGEN GARAGE       Fuel      -800.00   8 000.00
            05/12/2026 ACME SALARY DEPOSIT Income   5 000.00  13 000.00
            Closing Balance: R 13 000.00
        """.trimIndent()

        val parser = CapitecParser()
        assertTrue(parser.canParse(sampleText))
        val parsed = parser.parse(sampleText)
        assertEquals("Capitec", parsed.bankName)
        assertEquals("****4821", parsed.accountNumberMasked)
        assertEquals(3, parsed.transactions.size)
        assertEquals("Groceries", parsed.transactions[0].sourceCategoryLabel)
        assertTrue(parsed.transactions[0].isDebit)
        assertFalse(parsed.transactions[2].isDebit)
        assertTrue(parsed.reconciled)
        assertNull(parsed.warningMessage)
    }

    @Test
    fun bankParserRegistry_detectsAllEightSouthAfricanBanks() {
        assertEquals("Capitec", BankParserRegistry.detectParser("Capitec Bank Global One").bankName)
        assertEquals("FNB", BankParserRegistry.detectParser("First National Bank Cheque Account").bankName)
        assertEquals("ABSA", BankParserRegistry.detectParser("ABSA Bank Limited Statement").bankName)
        assertEquals("Standard Bank", BankParserRegistry.detectParser("The Standard Bank of South Africa").bankName)
        assertEquals("Nedbank", BankParserRegistry.detectParser("Nedbank Greenbacks Account").bankName)
        assertEquals("Investec", BankParserRegistry.detectParser("Investec Private Bank Account").bankName)
        assertEquals("TymeBank", BankParserRegistry.detectParser("TymeBank EveryDay Account GoalSave").bankName)
        assertEquals("Discovery Bank", BankParserRegistry.detectParser("Discovery Bank Vitality Money").bankName)
    }

    @Test
    fun internalTransferDetection_matchesAcrossTwoAccountsWithinOneDay() {
        val txs = listOf(
            FinanceCalculator.TxInput(1, 10, "2026-11-26", "TRANSFER TO SAVINGS", 400000L, true, null, "Transfer", "TRANSFER", false),
            FinanceCalculator.TxInput(2, 20, "2026-11-27", "INTERNAL TRANSFER FROM CAPITEC", 400000L, false, null, "Transfer", "TRANSFER", false),
            FinanceCalculator.TxInput(3, 10, "2026-11-12", "CHECKERS HYPER", 400000L, true, null, "Groceries", "NEED", false),
        )
        val pairs = FinanceCalculator.detectInternalTransfers(txs)
        assertEquals(1, pairs.size)
        assertEquals(1L to 2L, pairs.first())
    }

    @Test
    fun savingsRateAndNetWorth_followPromptRules() {
        val txs = listOf(
            FinanceCalculator.TxInput(1, 1, "2026-11-25", "SALARY", 4000000L, false, 1, "Income", "INCOME", false),
            FinanceCalculator.TxInput(2, 1, "2026-11-01", "RENT", 1000000L, true, 2, "Rent", "NEED", false),
            FinanceCalculator.TxInput(3, 1, "2026-11-26", "EASYEQUITIES", 600000L, true, 3, "Investments", "INVEST", false),
            FinanceCalculator.TxInput(4, 1, "2026-11-26", "SAVE POCKET", 200000L, true, 4, "Savings", "SAVINGS", false),
            // Internal transfer must be excluded from both income and spending
            FinanceCalculator.TxInput(5, 1, "2026-11-26", "OWN TRANSFER", 500000L, true, 5, "Transfer", "TRANSFER", true),
        )
        val summary = FinanceCalculator.computeMonthSummaries(txs, "2026-12-27").first()
        assertEquals(4000000L, summary.incomeCents)
        assertEquals(1800000L, summary.spendingCents)
        assertEquals(20.0, summary.trueSavingsRatePct, 0.01) // (6k+2k)/40k = 20%
        assertEquals(55.0, summary.netCashFlowRatePct, 0.01) // (40k-18k)/40k = 55%

        val (assets, liab, nw) = FinanceCalculator.computeNetWorth(
            listOf(
                FinanceCalculator.AccountInput(1, false, 20000000L),
                FinanceCalculator.AccountInput(2, true, 8000000L),
            ),
        )
        assertEquals(20000000L, assets)
        assertEquals(8000000L, liab)
        assertEquals(12000000L, nw)
    }

    @Test
    fun budgetPaceAndGoalProjection_computeAccurateStatuses() {
        val red = FinanceCalculator.computeBudgetPace(1, "Groceries", 500000L, 520000L, 15, 30)
        assertEquals(FinanceCalculator.PaceStatus.RED, red.status)
        val amber = FinanceCalculator.computeBudgetPace(2, "Fuel", 100000L, 60000L, 15, 30)
        assertEquals(FinanceCalculator.PaceStatus.AMBER, amber.status) // proj 120% > 105%
        val green = FinanceCalculator.computeBudgetPace(3, "Wi-Fi", 80000L, 40000L, 15, 30)
        assertEquals(FinanceCalculator.PaceStatus.GREEN, green.status)

        val proj = FinanceCalculator.projectGoal(1000000L, 200000L, 100000L, 7.0, "2026-12-01")
        assertNotNull(proj.monthsRemaining)
        assertTrue(proj.monthsRemaining!! in 7..9)
        assertTrue(proj.interestEarnedCents > 0L)
        assertTrue(proj.maturityAmountCents >= 1000000L)
    }

    @Test
    fun keywordCategoriser_prefersHighestPriorityThenLongestMatch() {
        val cat = TransactionCategoriser()
        val rules = listOf(
            TransactionCategoriser.KeywordRule(1, 10, "uber", 20),
            TransactionCategoriser.KeywordRule(2, 20, "uber eats", 20),
            TransactionCategoriser.KeywordRule(3, 30, "eats", 25),
        )
        // Highest priority wins ('eats' p25 > 'uber eats' p20)
        val res1 = cat.classify("UBER EATS CAPE TOWN", rules)
        assertEquals(30L, res1.categoryId)
        assertEquals("KEYWORD", res1.source)

        // Same priority -> longest keyword wins ('uber eats' > 'uber')
        val samePrio = listOf(
            TransactionCategoriser.KeywordRule(1, 10, "uber", 20),
            TransactionCategoriser.KeywordRule(2, 20, "uber eats", 20),
        )
        assertEquals(20L, cat.classify("UBER EATS SANDTON", samePrio).categoryId)
    }
}
