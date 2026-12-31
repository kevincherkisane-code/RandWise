package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.Formatters
import com.example.data.repository.StatementSaveResult
import com.example.ui.components.*
import com.example.ui.state.MainUiState
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.MoneyMediumStyle

@Composable
fun FirstRunSetupScreen(
    onComplete: (loadSample: Boolean) -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_randwise_hero_1798391831333)
    } else null

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.background,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
            Spacer(modifier = Modifier.height(16.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(20.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
            ) {
                AsyncImage(
                    model = R.drawable.img_randwise_hero_1798391831333,
                    contentDescription = stringResource(R.string.cd_hero_illustration),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            Spacer(modifier = Modifier.height(24.dp))
            PrivacyPill()
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Welcome to RandWise",
                style = MaterialTheme.typography.displaySmall,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Private, local-first South African budgeting. Import text-based PDF bank statements from Capitec, FNB, ABSA, Standard Bank, Nedbank, Investec, TymeBank, or Discovery Bank. Everything stays on this device.",
                style = MaterialTheme.typography.bodyLarge,
                color = semantic.textMuted,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(22.dp))

            SectionCard(title = "What stays private") {
                FeatureCheckRow("All bank PDFs parsed locally & deleted immediately after")
                FeatureCheckRow("SQLite database stored strictly on your device")
                FeatureCheckRow("Optional AI assistant stays OFF until you add your own key")
                FeatureCheckRow("Amounts stored as exact integer cents (R 1 234.56)")
            }

            Spacer(modifier = Modifier.height(24.dp))
            Button(
                onClick = { onComplete(true) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("setup_load_sample_button"),
            ) {
                Icon(Icons.Filled.AutoGraph, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Explore with Sample Data (SA)")
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { onComplete(false) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("setup_start_fresh_button"),
            ) {
                Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Start Fresh & Upload PDF")
            }
            Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun FeatureCheckRow(text: String) {
    val semantic = LocalSemanticColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.CheckCircle,
            contentDescription = null,
            tint = semantic.good,
            modifier = Modifier.size(18.dp),
        )
        Text(text = text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
fun UploadStatementScreen(
    state: MainUiState,
    onImportPdf: (android.net.Uri, String?) -> Unit,
    onLoadSample: () -> Unit,
    onNavigateCalendar: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val banks = listOf("Auto", "Capitec", "FNB", "ABSA", "Standard Bank", "Nedbank", "Investec", "TymeBank", "Discovery Bank")
    var selectedBank by remember { mutableStateOf("Auto") }

    val pdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            onImportPdf(uri, selectedBank)
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionCard(
                title = "Import Bank Statement PDF",
                subtitle = "Text-based PDFs up to 50 MB. Files are parsed on-device and immediately deleted from cache.",
            ) {
                Text("Bank format detection", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    banks.forEach { bank ->
                        FilterChip(
                            selected = selectedBank == bank,
                            onClick = { selectedBank = bank },
                            label = { Text(bank) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("bank_chip_$bank"),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(enabled = !state.importStatus.isImporting) {
                            pdfLauncher.launch(arrayOf("application/pdf"))
                        }
                        .testTag("pick_pdf_area"),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 28.dp, horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CloudUpload,
                            contentDescription = stringResource(R.string.cd_upload_pdf),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(40.dp),
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = if (state.importStatus.isImporting) state.importStatus.progressLabel else "Tap to choose a bank statement PDF",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Deduplicates overlapping statements & detects internal transfers automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.textMuted,
                            textAlign = TextAlign.Center,
                        )
                        if (state.importStatus.isImporting) {
                            Spacer(modifier = Modifier.height(14.dp))
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = { pdfLauncher.launch(arrayOf("application/pdf")) },
                        enabled = !state.importStatus.isImporting,
                        modifier = Modifier.weight(1f).testTag("upload_pdf_button"),
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Select PDF")
                    }
                    OutlinedButton(
                        onClick = onLoadSample,
                        modifier = Modifier.weight(1f).testTag("load_sample_data_button"),
                    ) {
                        Text("Load Sample")
                    }
                }
            }
        }

        state.importStatus.lastResult?.let { result ->
            item {
                when (result) {
                    is StatementSaveResult.Success -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = semantic.goodContainer,
                            border = BorderStroke(1.dp, semantic.good.copy(alpha = 0.35f)),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("Statement Imported (${result.bankName})", style = MaterialTheme.typography.titleSmall, color = semantic.good)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    "${result.importedCount} new transactions added • ${result.skippedDuplicates} overlapping duplicates skipped • ${result.transfersDetected} internal transfer pair(s) matched.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                result.warning?.let { w ->
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(w, style = MaterialTheme.typography.bodySmall, color = semantic.caution, fontWeight = FontWeight.Medium)
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                TextButton(onClick = onNavigateCalendar) {
                                    Text("View Statement Calendar")
                                }
                            }
                        }
                    }
                    is StatementSaveResult.Error -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = semantic.overContainer,
                            border = BorderStroke(1.dp, semantic.over.copy(alpha = 0.35f)),
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = semantic.over)
                                Text(result.message, style = MaterialTheme.typography.bodyMedium, color = semantic.over)
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionCard(title = "Supported South African Banks", subtitle = "Dedicated parsers behind a shared balance-reconciliation interface") {
                val desc = listOf(
                    "Capitec" to "Handles tables & plain text lines + maps Capitec's built-in category labels",
                    "FNB" to "Header column detection & debit/credit balance inference",
                    "ABSA" to "Supports SA comma/space numeric formats and DR/CR markers",
                    "Standard Bank" to "Detects MyMo and cheque layouts with balance verification",
                    "Nedbank" to "Handles multi-line descriptions & Greenbacks accounts",
                    "Investec, TymeBank, Discovery Bank" to "Full support for digital-first SA statement exports",
                )
                desc.forEach { (bank, note) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 5.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(Icons.Filled.CheckCircleOutline, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Column {
                            Text(bank, style = MaterialTheme.typography.labelLarge)
                            Text(note, style = MaterialTheme.typography.bodySmall, color = semantic.textMuted)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatementCalendarScreen(
    state: MainUiState,
    onDeleteStatement: (Long) -> Unit,
    onClearAll: () -> Unit,
    onNavigateUpload: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    var showClearConfirm by remember { mutableStateOf(false) }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Clear all local data?") },
            text = { Text("This deletes every uploaded statement, transaction, account, budget, goal, and snapshot stored on this device.") },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearAll()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = semantic.over),
                ) { Text("Clear All") }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") }
            },
        )
    }

    val statementToAccountKey = remember(state.statements, state.accounts, state.transactions) {
        val accountsByBank = state.accounts.groupBy { it.bankName.trim().lowercase() }
        val nonTransferTxAccByStmt = state.transactions
            .filter { !it.isTransfer && it.statementId != null }
            .groupBy { it.statementId }
            .mapValues { (_, txs) -> txs.groupBy { it.accountId }.maxByOrNull { it.value.size }?.key }
        val anyTxAccByStmt = state.transactions
            .filter { it.statementId != null }
            .groupBy { it.statementId }
            .mapValues { (_, txs) -> txs.groupBy { it.accountId }.maxByOrNull { it.value.size }?.key }
        val validAccountIds = state.accounts.map { it.id }.toSet()

        state.statements.associate { s ->
            val bankMatches = accountsByBank[s.bankName.trim().lowercase()].orEmpty()
            val key = when {
                bankMatches.size == 1 -> "ACC:${bankMatches.first().id}"
                bankMatches.size > 1 -> {
                    val txAccId = nonTransferTxAccByStmt[s.id] ?: anyTxAccByStmt[s.id]
                    val matched = bankMatches.firstOrNull { it.id == txAccId }
                        ?: bankMatches.firstOrNull { it.accountType.equals("CHECKING", ignoreCase = true) }
                        ?: bankMatches.minByOrNull { it.id }
                    if (matched != null) "ACC:${matched.id}" else "BANK:${s.bankName}|${s.accountNumberMasked}"
                }
                else -> {
                    val txAccId = nonTransferTxAccByStmt[s.id]
                    if (txAccId != null && txAccId in validAccountIds) "ACC:$txAccId"
                    else "BANK:${s.bankName}|${s.accountNumberMasked}"
                }
            }
            s.id to key
        }
    }

    val accountOptions = remember(state.accounts, state.statements, statementToAccountKey) {
        val fromAccounts = state.accounts
            .sortedBy { it.name.lowercase() }
            .map { acc ->
                val key = "ACC:${acc.id}"
                val count = statementToAccountKey.values.count { it == key }
                Triple(key, acc.name, count)
            }
        val fromUnmatchedStatements = state.statements
            .filter { statementToAccountKey[it.id]?.startsWith("BANK:") == true }
            .groupBy { statementToAccountKey[it.id] ?: "BANK:${it.bankName}|${it.accountNumberMasked}" }
            .map { (key, stmts) ->
                val first = stmts.first()
                Triple(key, "${first.bankName} ${first.accountNumberMasked}".trim(), stmts.size)
            }
            .sortedBy { it.second.lowercase() }
        fromAccounts + fromUnmatchedStatements
    }

    var selectedAccountKey by remember { mutableStateOf("ALL") }
    var accountMenuExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(accountOptions) {
        if (selectedAccountKey != "ALL" && accountOptions.none { it.first == selectedAccountKey }) {
            selectedAccountKey = "ALL"
        }
    }

    val selectedAccountLabel = if (selectedAccountKey == "ALL") {
        "All Accounts"
    } else {
        accountOptions.firstOrNull { it.first == selectedAccountKey }?.second ?: "All Accounts"
    }

    val visibleStatements = remember(state.statements, statementToAccountKey, selectedAccountKey) {
        if (selectedAccountKey == "ALL") state.statements
        else state.statements.filter { statementToAccountKey[it.id] == selectedAccountKey }
    }
    val visibleStatementIds = remember(visibleStatements) {
        visibleStatements.map { it.id }.toSet()
    }
    val selectedAccountId = remember(selectedAccountKey) {
        if (selectedAccountKey.startsWith("ACC:")) selectedAccountKey.removePrefix("ACC:").toLongOrNull()
        else null
    }
    val visibleTransactions = remember(state.transactions, visibleStatementIds, selectedAccountKey, selectedAccountId) {
        when {
            selectedAccountKey == "ALL" -> state.transactions
            selectedAccountId != null -> state.transactions.filter { it.accountId == selectedAccountId }
            else -> state.transactions.filter { it.statementId != null && it.statementId in visibleStatementIds }
        }
    }

    val grouped = remember(visibleStatements) {
        visibleStatements
            .groupBy { maxOf(it.periodStart, it.periodEnd).take(7) }
            .toSortedMap(compareByDescending { it })
    }
    val latestLinkedMonth = grouped.keys.firstOrNull()
    var displayedMonthIso by remember(selectedAccountKey, latestLinkedMonth) {
        mutableStateOf(latestLinkedMonth ?: state.selectedMonth)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Pinned top account switcher bar
        if (state.statements.isNotEmpty() || state.accounts.isNotEmpty()) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ExposedDropdownMenuBox(
                        expanded = accountMenuExpanded,
                        onExpandedChange = { accountMenuExpanded = !accountMenuExpanded },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        OutlinedTextField(
                            value = selectedAccountLabel,
                            onValueChange = {},
                            readOnly = true,
                            singleLine = true,
                            label = { Text("Account") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Filled.AccountBalance,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            trailingIcon = {
                                ExposedDropdownMenuDefaults.TrailingIcon(expanded = accountMenuExpanded)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                                .testTag("calendar_account_dropdown"),
                        )
                        ExposedDropdownMenu(
                            expanded = accountMenuExpanded,
                            onDismissRequest = { accountMenuExpanded = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text("All Accounts (${state.statements.size})") },
                                onClick = {
                                    selectedAccountKey = "ALL"
                                    accountMenuExpanded = false
                                },
                                modifier = Modifier.testTag("calendar_account_ALL"),
                            )
                            accountOptions.forEach { (key, label, count) ->
                                DropdownMenuItem(
                                    text = { Text("$label ($count)") },
                                    onClick = {
                                        selectedAccountKey = key
                                        accountMenuExpanded = false
                                    },
                                    modifier = Modifier.testTag("calendar_account_$key"),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "${visibleStatements.size} statement(s) linked",
                            style = MaterialTheme.typography.bodySmall,
                            color = semantic.textMuted,
                        )
                        if (state.statements.isNotEmpty()) {
                            TextButton(
                                onClick = { showClearConfirm = true },
                                modifier = Modifier.testTag("clear_all_statements_button"),
                            ) {
                                Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = semantic.over, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Clear All", color = semantic.over)
                            }
                        }
                    }
                }
            }
            HorizontalDivider(thickness = 0.7.dp, color = semantic.border)
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.statements.isEmpty() && state.accounts.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "No statements yet",
                        message = "Upload your bank statement PDFs to build your monthly archive.",
                        icon = Icons.Filled.CalendarMonth,
                        actionLabel = "Upload Statement PDF",
                        onAction = onNavigateUpload,
                    )
                }
            } else {
                item {
                    StatementCoverageCalendar(
                        displayedMonthIso = displayedMonthIso,
                        statements = visibleStatements,
                        transactions = visibleTransactions,
                        currencySymbol = state.settings.currencySymbol,
                        dateFormat = state.settings.dateFormat,
                        onChangeMonth = { displayedMonthIso = it },
                        accountKey = selectedAccountKey,
                        accountContextLabel = selectedAccountLabel,
                    )
                }

                if (visibleStatements.isEmpty()) {
                    item {
                        EmptyStateView(
                            title = if (selectedAccountKey == "ALL") "No statements yet" else "No statements for $selectedAccountLabel",
                            message = if (selectedAccountKey == "ALL") {
                                "Upload your bank statement PDFs to mark covered dates in green."
                            } else {
                                "Upload a statement PDF for $selectedAccountLabel to mark covered dates in green."
                            },
                            icon = Icons.Filled.CalendarMonth,
                            actionLabel = "Upload Statement PDF",
                            onAction = onNavigateUpload,
                        )
                    }
                }

                grouped.forEach { (monthIso, stmts) ->
                    item {
                        SectionCard(title = Formatters.formatMonthLabel(monthIso)) {
                            stmts.forEach { s ->
                                val startIso = minOf(s.periodStart, s.periodEnd)
                                val endIso = maxOf(s.periodStart, s.periodEnd)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { displayedMonthIso = endIso.take(7) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text("${s.bankName} ${s.accountNumberMasked}", style = MaterialTheme.typography.titleSmall)
                                            StatusBadge(
                                                text = if (s.reconciled) "Reconciled" else "Check",
                                                color = if (s.reconciled) semantic.good else semantic.caution,
                                                containerColor = if (s.reconciled) semantic.goodContainer else semantic.cautionContainer,
                                            )
                                        }
                                        Text(
                                            "${Formatters.formatDate(startIso, state.settings.dateFormat)} – ${Formatters.formatDate(endIso, state.settings.dateFormat)} • ${s.transactionCount} txs",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = semantic.textMuted,
                                        )
                                        Text(
                                            "Close: ${Formatters.formatMoney(s.closingBalanceCents, state.settings.currencySymbol)}",
                                            style = MoneyMediumStyle,
                                        )
                                        s.warningMessage?.let { w ->
                                            Text(w, style = MaterialTheme.typography.labelSmall, color = semantic.caution)
                                        }
                                    }
                                    IconButton(
                                        onClick = { onDeleteStatement(s.id) },
                                        modifier = Modifier.testTag("delete_statement_${s.id}"),
                                    ) {
                                        Icon(
                                            Icons.Filled.DeleteOutline,
                                            contentDescription = stringResource(R.string.cd_delete),
                                            tint = semantic.over,
                                        )
                                    }
                                }
                                if (s != stmts.last()) HorizontalDivider(color = semantic.border)
                            }
                        }
                    }
                }
            }
        }
    }
}
