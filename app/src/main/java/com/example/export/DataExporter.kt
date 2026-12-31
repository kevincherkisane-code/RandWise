package com.example.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.graphics.toColorInt
import com.example.core.FinanceCalculator
import com.example.core.Formatters
import com.example.data.db.CategoryEntity
import com.example.data.db.TransactionEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Local exporters: CSV (escaped against formula injection), multi-sheet OpenXML XLSX
 * (Summary sheet + one sheet per month), and native vector PDF summary report.
 */
object DataExporter {

    suspend fun exportCsv(
        context: Context,
        uri: Uri,
        transactions: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        datePattern: String,
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                val sb = StringBuilder()
                sb.appendLine("Date,Description,Type,AmountCents,AmountFormatted,Category,Source,IsTransfer")
                for (tx in transactions.sortedByDescending { it.dateIso }) {
                    val catName = tx.categoryId?.let { categories[it]?.name } ?: "Uncategorised"
                    val amountSigned = if (tx.isDebit) -tx.amountCents else tx.amountCents
                    sb.append(Formatters.escapeCsvCell(Formatters.formatDate(tx.dateIso, datePattern))).append(',')
                    sb.append(Formatters.escapeCsvCell(tx.description)).append(',')
                    sb.append(Formatters.escapeCsvCell(if (tx.isDebit) "Debit" else "Credit")).append(',')
                    sb.append(amountSigned).append(',')
                    sb.append(Formatters.escapeCsvCell(Formatters.formatMoney(amountSigned))).append(',')
                    sb.append(Formatters.escapeCsvCell(catName)).append(',')
                    sb.append(Formatters.escapeCsvCell(tx.categorisationSource)).append(',')
                    sb.append(tx.isTransfer).appendLine()
                }
                out.write(sb.toString().toByteArray(Charsets.UTF_8))
                out.flush()
                true
            } ?: false
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Generates a valid multi-sheet OpenXML .xlsx workbook with Summary sheet + one sheet per month.
     */
    suspend fun exportXlsx(
        context: Context,
        uri: Uri,
        transactions: List<TransactionEntity>,
        categories: Map<Long, CategoryEntity>,
        currencySymbol: String,
        todayIso: String,
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val txInputs = transactions.map {
                val cat = it.categoryId?.let { id -> categories[id] }
                FinanceCalculator.TxInput(
                    id = it.id,
                    accountId = it.accountId,
                    dateIso = it.dateIso,
                    description = it.description,
                    amountCents = it.amountCents,
                    isDebit = it.isDebit,
                    categoryId = it.categoryId,
                    categoryName = cat?.name ?: "Uncategorised",
                    bucket = cat?.bucket ?: "WANT",
                    isTransfer = it.isTransfer,
                )
            }
            val summaries = FinanceCalculator.computeMonthSummaries(txInputs, todayIso)
            val byMonth = transactions.groupBy { it.dateIso.take(7) }.toSortedMap()

            val sheets = mutableListOf<Pair<String, List<List<String>>>>()
            val summaryRows = mutableListOf(
                listOf("Month", "Complete", "Income ($currencySymbol)", "Spending ($currencySymbol)", "Savings & Invest ($currencySymbol)", "Net Cash Flow ($currencySymbol)", "True Savings Rate %"),
            )
            for (s in summaries) {
                summaryRows.add(
                    listOf(
                        s.monthIso,
                        if (s.isComplete) "Yes" else "Partial",
                        "%.2f".format(java.util.Locale.US, s.incomeCents / 100.0),
                        "%.2f".format(java.util.Locale.US, s.spendingCents / 100.0),
                        "%.2f".format(java.util.Locale.US, s.savingsAndInvestCents / 100.0),
                        "%.2f".format(java.util.Locale.US, s.netCashFlowCents / 100.0),
                        "%.1f".format(java.util.Locale.US, s.trueSavingsRatePct),
                    ),
                )
            }
            sheets.add("Summary" to summaryRows)

            for ((monthIso, txs) in byMonth) {
                val rows = mutableListOf(
                    listOf("Date", "Description", "Type", "Amount ($currencySymbol)", "Category", "Transfer"),
                )
                for (tx in txs.sortedBy { it.dateIso }) {
                    rows.add(
                        listOf(
                            tx.dateIso,
                            Formatters.sanitizeDisplayText(tx.description),
                            if (tx.isDebit) "Debit" else "Credit",
                            "%.2f".format(java.util.Locale.US, (if (tx.isDebit) -tx.amountCents else tx.amountCents) / 100.0),
                            tx.categoryId?.let { categories[it]?.name } ?: "Uncategorised",
                            if (tx.isTransfer) "Yes" else "No",
                        ),
                    )
                }
                sheets.add(monthIso.take(31) to rows)
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                writeOpenXmlWorkbook(out, sheets)
                true
            } ?: false
        } catch (_: Throwable) {
            false
        }
    }

    suspend fun exportPdfReport(
        context: Context,
        uri: Uri,
        title: String,
        summaries: List<FinanceCalculator.MonthSummary>,
        currencySymbol: String,
        netWorthCents: Long,
        assetsCents: Long,
        liabilitiesCents: Long,
    ): Boolean = withContext(Dispatchers.IO) {
        try {
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
            val page = doc.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            val headerPaint = Paint().apply {
                color = "#1B2631".toColorInt()
                style = Paint.Style.FILL
            }
            canvas.drawRect(0f, 0f, 595f, 92f, headerPaint)

            val titlePaint = Paint().apply {
                color = Color.WHITE
                textSize = 22f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val subPaint = Paint().apply {
                color = "#CBD5E1".toColorInt()
                textSize = 11f
                isAntiAlias = true
            }
            canvas.drawText(title, 36f, 44f, titlePaint)
            canvas.drawText("Private local-first South African budget report", 36f, 66f, subPaint)

            val bodyTitle = Paint().apply {
                color = "#0F6E56".toColorInt()
                textSize = 14f
                isFakeBoldText = true
                isAntiAlias = true
            }
            val bodyPaint = Paint().apply {
                color = "#0F172A".toColorInt()
                textSize = 11f
                isAntiAlias = true
            }

            var y = 130f
            canvas.drawText("Net Worth Snapshot", 36f, y, bodyTitle)
            y += 22f
            canvas.drawText("Assets: ${Formatters.formatMoney(assetsCents, currencySymbol)}    Liabilities: ${Formatters.formatMoney(liabilitiesCents, currencySymbol)}    Net Worth: ${Formatters.formatMoney(netWorthCents, currencySymbol)}", 36f, y, bodyPaint)

            y += 38f
            canvas.drawText("Monthly Cash Flow Summary", 36f, y, bodyTitle)
            y += 22f
            bodyPaint.isFakeBoldText = true
            canvas.drawText("Month", 36f, y, bodyPaint)
            canvas.drawText("Income", 130f, y, bodyPaint)
            canvas.drawText("Spending", 240f, y, bodyPaint)
            canvas.drawText("Net", 355f, y, bodyPaint)
            canvas.drawText("Savings %", 465f, y, bodyPaint)
            bodyPaint.isFakeBoldText = false
            y += 10f
            val linePaint = Paint().apply { color = "#E2E8F0".toColorInt(); strokeWidth = 1f }
            canvas.drawLine(36f, y, 559f, y, linePaint)
            y += 18f

            for (s in summaries.takeLast(14)) {
                val label = if (s.isComplete) s.monthIso else "${s.monthIso} *"
                canvas.drawText(label, 36f, y, bodyPaint)
                canvas.drawText(Formatters.formatMoney(s.incomeCents, currencySymbol), 130f, y, bodyPaint)
                canvas.drawText(Formatters.formatMoney(s.spendingCents, currencySymbol), 240f, y, bodyPaint)
                canvas.drawText(Formatters.formatMoney(s.netCashFlowCents, currencySymbol), 355f, y, bodyPaint)
                canvas.drawText(Formatters.formatPercent(s.trueSavingsRatePct), 465f, y, bodyPaint)
                y += 18f
                if (y > 780f) break
            }

            y += 24f
            canvas.drawText("* Partial month excluded from long-term averages. Internal transfers excluded.", 36f, y, subPaint.apply { color = "#64748B".toColorInt() })

            doc.finishPage(page)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                doc.writeTo(out)
                out.flush()
            }
            doc.close()
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun writeOpenXmlWorkbook(out: OutputStream, sheets: List<Pair<String, List<List<String>>>>) {
        ZipOutputStream(out).use { zip ->
            fun add(name: String, content: String) {
                zip.putNextEntry(ZipEntry(name))
                zip.write(content.toByteArray(Charsets.UTF_8))
                zip.closeEntry()
            }

            val sheetOverrides = sheets.indices.joinToString("\n") { i ->
                """  <Override PartName="/xl/worksheets/sheet${i + 1}.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>"""
            }
            add(
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
$sheetOverrides
</Types>""",
            )
            add(
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""",
            )
            val sheetDefs = sheets.mapIndexed { i, (name, _) ->
                """    <sheet name="${Formatters.escapeXml(name)}" sheetId="${i + 1}" r:id="rId${i + 1}"/>"""
            }.joinToString("\n")
            add(
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
$sheetDefs
  </sheets>
</workbook>""",
            )
            val sheetRels = sheets.indices.joinToString("\n") { i ->
                """  <Relationship Id="rId${i + 1}" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet${i + 1}.xml"/>"""
            }
            add(
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
$sheetRels
</Relationships>""",
            )
            sheets.forEachIndexed { idx, (_, rows) ->
                val rowsXml = rows.mapIndexed { rIdx, row ->
                    val cellsXml = row.mapIndexed { cIdx, cell ->
                        val ref = "${colLetter(cIdx)}${rIdx + 1}"
                        """<c r="$ref" t="inlineStr"><is><t>${Formatters.escapeXml(cell)}</t></is></c>"""
                    }.joinToString("")
                    """    <row r="${rIdx + 1}">$cellsXml</row>"""
                }.joinToString("\n")
                add(
                    "xl/worksheets/sheet${idx + 1}.xml",
                    """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
$rowsXml
  </sheetData>
</worksheet>""",
                )
            }
        }
    }

    private fun colLetter(index: Int): String {
        var i = index
        val sb = StringBuilder()
        while (i >= 0) {
            sb.append(('A' + (i % 26)))
            i = (i / 26) - 1
        }
        return sb.reverse().toString()
    }
}
