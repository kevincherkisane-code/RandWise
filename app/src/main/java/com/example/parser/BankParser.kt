package com.example.parser

data class ParsedTransaction(
    val dateIso: String,
    val description: String,
    val amountCents: Long, // Always positive
    val isDebit: Boolean,
    val balanceAfterCents: Long? = null,
    val sourceCategoryLabel: String? = null,
)

data class ParsedStatement(
    val bankName: String,
    val accountHolder: String,
    val accountNumberMasked: String,
    val periodStart: String,
    val periodEnd: String,
    val openingBalanceCents: Long,
    val closingBalanceCents: Long,
    val transactions: List<ParsedTransaction>,
    val reconciled: Boolean,
    val warningMessage: String?,
)

sealed class PdfImportResult {
    data class Success(val statement: ParsedStatement, val fileHash: String, val fileName: String) : PdfImportResult()
    data class Error(val message: String) : PdfImportResult()
}

interface BankParser {
    val bankName: String
    fun canParse(firstPageText: String): Boolean
    fun parse(fullText: String): ParsedStatement
}
