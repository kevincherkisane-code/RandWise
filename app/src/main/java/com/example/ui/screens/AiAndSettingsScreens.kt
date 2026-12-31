package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.SectionCard
import com.example.ui.components.StatusBadge
import com.example.ui.state.MainUiState
import com.example.ui.theme.LocalSemanticColors

@Composable
fun AiAssistantScreen(
    state: MainUiState,
    onSaveAiConfig: (enabled: Boolean, model: String, newKey: String?) -> Unit,
    onSendMessage: (String) -> Unit,
    onClearHistory: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    var enabled by remember(state.settings.aiEnabled) { mutableStateOf(state.settings.aiEnabled) }
    var model by remember(state.settings.aiModel) { mutableStateOf(state.settings.aiModel) }
    var keyInput by remember { mutableStateOf("") }
    var showKey by remember { mutableStateOf(false) }
    var prompt by remember { mutableStateOf("") }
    var showConfig by remember { mutableStateOf(!state.settings.hasAiKey) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Explicit Privacy Notice
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = semantic.cautionContainer.copy(alpha = 0.7f),
            border = BorderStroke(1.dp, semantic.caution.copy(alpha = 0.35f)),
        ) {
            Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Icon(Icons.Filled.PrivacyTip, contentDescription = null, tint = semantic.caution, modifier = Modifier.size(20.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(stringResource(R.string.ai_privacy_notice), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                    Spacer(modifier = Modifier.height(4.dp))
                    val backendLabel = if (state.settings.aiKeyStorageBackend == "OS_KEYSTORE") "Key storage: OS Keystore (encrypted)" else "Key storage: SQLite fallback"
                    StatusBadge(backendLabel, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primaryContainer)
                }
            }
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { showConfig = !showConfig }) {
                Icon(Icons.Filled.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (showConfig) "Hide API Settings" else "Configure Anthropic Key")
            }
            if (state.aiMessages.isNotEmpty()) {
                TextButton(onClick = onClearHistory) { Text("Clear Chat", color = semantic.over) }
            }
        }

        if (showConfig) {
            SectionCard(title = "Optional Anthropic Setup") {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Enable AI Assistant", style = MaterialTheme.typography.bodyMedium)
                    Switch(checked = enabled, onCheckedChange = { enabled = it }, modifier = Modifier.testTag("ai_enable_switch"))
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text("Model name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = keyInput,
                    onValueChange = { keyInput = it },
                    label = { Text(if (state.settings.hasAiKey) "Replace API key (stored)" else "Anthropic API key (sk-ant-...)") },
                    visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingIcon = {
                        IconButton(onClick = { showKey = !showKey }) {
                            Icon(if (showKey) Icons.Filled.VisibilityOff else Icons.Filled.Visibility, contentDescription = stringResource(R.string.cd_toggle_visibility))
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        onSaveAiConfig(enabled, model, keyInput.takeIf { it.isNotBlank() })
                        keyInput = ""
                        showConfig = false
                    },
                    modifier = Modifier.fillMaxWidth().testTag("save_ai_config_button"),
                ) {
                    Text("Save AI Settings")
                }
            }
        }

        state.aiError?.let { err ->
            Text(err, style = MaterialTheme.typography.bodySmall, color = semantic.over)
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (state.aiMessages.isEmpty()) {
                item {
                    SectionCard {
                        Text(
                            "Ask a question like: \"How can I cut food spending by R 1 000?\" or \"Am I on track for my emergency fund?\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = semantic.textMuted,
                        )
                    }
                }
            } else {
                items(state.aiMessages, key = { it.id }) { msg ->
                    val isUser = msg.role == "user"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                            border = if (isUser) null else BorderStroke(1.dp, semantic.border),
                            modifier = Modifier.widthIn(max = 310.dp),
                        ) {
                            Text(
                                text = msg.content,
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (isUser) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(12.dp),
                            )
                        }
                    }
                }
            }
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = { Text(if (state.settings.aiEnabled) "Message AI Assistant..." else "Enable AI above to chat") },
                enabled = state.settings.aiEnabled && !state.isAiSending,
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("ai_prompt_input"),
            )
            IconButton(
                onClick = {
                    val text = prompt.trim()
                    if (text.isNotEmpty()) {
                        onSendMessage(text)
                        prompt = ""
                    }
                },
                enabled = state.settings.aiEnabled && !state.isAiSending && prompt.isNotBlank(),
                modifier = Modifier.testTag("ai_send_button"),
            ) {
                if (state.isAiSending) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = stringResource(R.string.cd_send_message), tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

@Composable
fun SettingsAndExportScreen(
    state: MainUiState,
    onUpdateSetting: (String, String) -> Unit,
    onExportCsv: (android.net.Uri) -> Unit,
    onExportXlsx: (android.net.Uri) -> Unit,
    onExportPdf: (android.net.Uri) -> Unit,
    onLoadSample: () -> Unit,
    onClearAll: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    var showClearConfirm by remember { mutableStateOf(false) }

    val csvLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) onExportCsv(uri)
    }
    val xlsxLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) { uri ->
        if (uri != null) onExportXlsx(uri)
    }
    val pdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) onExportPdf(uri)
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("Reset all local data?") },
            text = { Text("Deletes all statements, transactions, accounts, budgets, goals, and credit scores on this device.") },
            confirmButton = {
                Button(onClick = { showClearConfirm = false; onClearAll() }, colors = ButtonDefaults.buttonColors(containerColor = semantic.over)) {
                    Text("Delete Everything")
                }
            },
            dismissButton = { TextButton(onClick = { showClearConfirm = false }) { Text("Cancel") } },
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            SectionCard(title = "Display & Preferences") {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Dark Mode", style = MaterialTheme.typography.bodyLarge)
                    Switch(
                        checked = state.settings.darkMode,
                        onCheckedChange = { onUpdateSetting("dark_mode", it.toString()) },
                        modifier = Modifier.testTag("settings_dark_mode_switch"),
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Accent Colour", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("teal" to "Teal", "ocean" to "Ocean", "slate" to "Slate", "forest" to "Forest", "amber" to "Amber").forEach { (k, lbl) ->
                        FilterChip(selected = state.settings.accentColor == k, onClick = { onUpdateSetting("accent_color", k) }, label = { Text(lbl) })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Currency Symbol", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("R", "ZAR", "$", "£", "€").forEach { sym ->
                        FilterChip(selected = state.settings.currencySymbol == sym, onClick = { onUpdateSetting("currency_symbol", sym) }, label = { Text(sym) })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Date Format", style = MaterialTheme.typography.labelLarge)
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("DD/MM/YYYY", "YYYY-MM-DD", "MM/DD/YYYY").forEach { fmt ->
                        FilterChip(selected = state.settings.dateFormat == fmt, onClick = { onUpdateSetting("date_format", fmt) }, label = { Text(fmt) })
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text("Payday Cycle Start Day: ${state.settings.paydayDay}", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = state.settings.paydayDay.toFloat(),
                    onValueChange = { onUpdateSetting("payday_day", it.toInt().toString()) },
                    valueRange = 1f..28f,
                )
            }
        }

        item {
            SectionCard(title = "Export Your Data", subtitle = "Generated locally via Android Storage Access Framework") {
                Button(onClick = { csvLauncher.launch("randwise_transactions.csv") }, modifier = Modifier.fillMaxWidth().testTag("export_csv_button")) {
                    Icon(Icons.Filled.TableRows, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export CSV (Formula-Safe)")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { xlsxLauncher.launch("randwise_workbook.xlsx") }, modifier = Modifier.fillMaxWidth().testTag("export_xlsx_button")) {
                    Icon(Icons.Filled.GridOn, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export Excel (.xlsx: Summary + Monthly)")
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { pdfLauncher.launch("randwise_report.pdf") }, modifier = Modifier.fillMaxWidth().testTag("export_pdf_button")) {
                    Icon(Icons.Filled.PictureAsPdf, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Export PDF Summary Report")
                }
            }
        }

        item {
            SectionCard(title = "Local Vault Data") {
                OutlinedButton(onClick = onLoadSample, modifier = Modifier.fillMaxWidth()) {
                    Text("Load Made-Up SA Sample Data")
                }
                Spacer(modifier = Modifier.height(8.dp))
                TextButton(onClick = { showClearConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                    Text("Clear All Local Data", color = semantic.over, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
