package com.example.parser

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.Formatters
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.pdmodel.encryption.InvalidPasswordException
import com.tom_roush.pdfbox.text.PDFTextStripper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Extracts text from a user-selected bank statement PDF strictly on-device.
 * Enforces the 50 MB upload cap, rejects password-protected or scanned/image-only PDFs
 * with clear error messages, and deletes the temporary PDF file immediately after parsing.
 */
object PdfTextExtractor {

    private const val MAX_FILE_BYTES = 50L * 1024L * 1024L // 50 MB

    suspend fun importStatementPdf(
        context: Context,
        uri: Uri,
        preferredBank: String? = null,
    ): PdfImportResult = withContext(Dispatchers.IO) {
        val fileName = resolveFileName(context, uri)
        val tempFile = File.createTempFile("rw_stmt_", ".pdf", context.cacheDir)
        try {
            val inputStream = context.contentResolver.openInputStream(uri)
                ?: return@withContext PdfImportResult.Error("Could not open the selected file.")

            var totalBytes = 0L
            inputStream.use { input ->
                FileOutputStream(tempFile).use { output ->
                    val buffer = ByteArray(8192)
                    while (true) {
                        val read = input.read(buffer)
                        if (read <= 0) break
                        totalBytes += read
                        if (totalBytes > MAX_FILE_BYTES) {
                            return@withContext PdfImportResult.Error("PDF exceeds the 50 MB limit.")
                        }
                        output.write(buffer, 0, read)
                    }
                }
            }

            if (totalBytes == 0L) {
                return@withContext PdfImportResult.Error("The selected PDF file is empty.")
            }

            val fileHash = Formatters.sha256Bytes(tempFile.readBytes())

            val document = try {
                PDDocument.load(tempFile)
            } catch (_: InvalidPasswordException) {
                return@withContext PdfImportResult.Error("This PDF is password-protected. Please unlock it first and upload the unprotected copy.")
            } catch (t: Throwable) {
                return@withContext PdfImportResult.Error("Could not read PDF: ${t.message ?: "invalid or corrupted file"}.")
            }

            document.use { doc ->
                if (doc.isEncrypted) {
                    return@withContext PdfImportResult.Error("This PDF is password-protected. Please remove the password before importing.")
                }
                val stripper = PDFTextStripper().apply {
                    sortByPosition = true
                    startPage = 1
                    endPage = 1
                }
                val firstPageText = stripper.getText(doc) ?: ""
                stripper.endPage = doc.numberOfPages
                val fullText = stripper.getText(doc) ?: ""

                if (fullText.trim().length < 25) {
                    return@withContext PdfImportResult.Error("This PDF appears to be scanned or image-only. Only text-based bank statement PDFs are supported.")
                }

                val parser = BankParserRegistry.detectParser(firstPageText, preferredBank)
                val parsed = parser.parse(fullText)
                PdfImportResult.Success(
                    statement = parsed,
                    fileHash = fileHash,
                    fileName = fileName,
                )
            }
        } catch (t: Throwable) {
            PdfImportResult.Error("Unexpected error reading statement: ${t.message ?: "unknown error"}.")
        } finally {
            // Security requirement: delete the PDF immediately after parsing
            if (tempFile.exists()) {
                tempFile.delete()
            }
        }
    }

    private fun resolveFileName(context: Context, uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            } ?: "statement.pdf"
        } catch (_: Throwable) {
            "statement.pdf"
        }
    }
}
