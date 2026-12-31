package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.AppScaffoldShell
import com.example.ui.navigation.AppRoute
import com.example.ui.screens.*
import com.example.ui.state.MainViewModel
import com.example.ui.theme.RandWiseTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as RandWiseApp
        setContent {
            val viewModel: MainViewModel = viewModel(factory = MainViewModel.Factory(app.container.repository))
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val snackbarHostState = remember { SnackbarHostState() }

            LaunchedEffect(state.toastMessage) {
                state.toastMessage?.let { msg ->
                    snackbarHostState.showSnackbar(msg)
                    viewModel.clearToast()
                }
            }

            RandWiseTheme(
                darkTheme = state.settings.darkMode,
                accentKey = state.settings.accentColor,
            ) {
                val view = LocalView.current
                if (!view.isInEditMode) {
                    SideEffect {
                        val window = (view.context as? Activity)?.window ?: return@SideEffect
                        val controller = WindowCompat.getInsetsController(window, view)
                        controller.isAppearanceLightStatusBars = !state.settings.darkMode
                        controller.isAppearanceLightNavigationBars = !state.settings.darkMode
                    }
                }
                when {
                    !state.isReady -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator()
                        }
                    }

                    !state.settings.firstRunComplete -> {
                        FirstRunSetupScreen(
                            onComplete = { loadSamples -> viewModel.completeFirstRun(loadSamples) },
                        )
                    }

                    else -> {
                        // Return to Dashboard when pressing back on secondary screens
                        if (state.currentRoute != AppRoute.DASHBOARD) {
                            BackHandler {
                                viewModel.navigate(AppRoute.DASHBOARD)
                            }
                        }

                        AppScaffoldShell(
                            currentRoute = state.currentRoute,
                            uncategorisedCount = state.uncategorisedCount,
                            isDarkMode = state.settings.darkMode,
                            onToggleDarkMode = {
                                viewModel.updateSetting("dark_mode", (!state.settings.darkMode).toString())
                            },
                            onNavigate = viewModel::navigate,
                            snackbarHostState = snackbarHostState,
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding),
                            ) {
                                when (state.currentRoute) {
                                    AppRoute.UPLOAD -> UploadStatementScreen(
                                        state = state,
                                        onImportPdf = viewModel::importStatementPdf,
                                        onLoadSample = viewModel::loadSampleData,
                                        onNavigateCalendar = { viewModel.navigate(AppRoute.CALENDAR) },
                                    )
                                    AppRoute.CALENDAR -> StatementCalendarScreen(
                                        state = state,
                                        onDeleteStatement = viewModel::deleteStatement,
                                        onClearAll = viewModel::clearAllData,
                                        onNavigateUpload = { viewModel.navigate(AppRoute.UPLOAD) },
                                    )
                                    AppRoute.DASHBOARD -> DashboardScreen(
                                        state = state,
                                        onSelectMonth = viewModel::selectMonth,
                                        onNavigate = viewModel::navigate,
                                        onLoadSample = viewModel::loadSampleData,
                                    )
                                    AppRoute.SPLIT_503020 -> NeedWantInvestScreen(
                                        state = state,
                                        onSelectMonth = viewModel::selectMonth,
                                        onUpdateTargets = { n, w, i ->
                                            viewModel.updateSetting("target_need_pct", n.toString())
                                            viewModel.updateSetting("target_want_pct", w.toString())
                                            viewModel.updateSetting("target_invest_pct", i.toString())
                                            viewModel.toast("Saved 50/30/20 split targets ($n/$w/$i).")
                                        },
                                    )
                                    AppRoute.NET_WORTH -> NetWorthScreen(
                                        state = state,
                                        onNavigateAccounts = { viewModel.navigate(AppRoute.ACCOUNTS) },
                                    )
                                    AppRoute.FORECAST -> ForecastScreen(
                                        state = state,
                                        onSetOnceOff = viewModel::setOnceOffForecastItem,
                                    )
                                    AppRoute.CREDIT_SCORE -> CreditScoreScreen(
                                        state = state,
                                        onAddScore = viewModel::addCreditScore,
                                        onDeleteScore = viewModel::deleteCreditScore,
                                    )
                                    AppRoute.BUDGETS -> BudgetsAndPaceScreen(
                                        state = state,
                                        onSelectMonth = viewModel::selectMonth,
                                        onUpsertBudget = viewModel::upsertBudget,
                                        onDeleteBudget = viewModel::deleteBudget,
                                    )
                                    AppRoute.GOALS -> GoalsScreen(
                                        state = state,
                                        onUpsertGoal = viewModel::upsertGoal,
                                        onDeleteGoal = viewModel::deleteGoal,
                                    )
                                    AppRoute.ACCOUNTS -> AccountsScreen(
                                        state = state,
                                        onUpsertAccount = viewModel::upsertAccount,
                                        onDeleteAccount = viewModel::deleteAccount,
                                    )
                                    AppRoute.INVESTMENTS -> InvestmentsScreen(
                                        state = state,
                                        onUpsertInvestment = viewModel::upsertInvestment,
                                        onDeleteInvestment = viewModel::deleteInvestment,
                                    )
                                    AppRoute.HOUSEHOLD -> HouseholdScreen(
                                        state = state,
                                        onUpsertMember = viewModel::upsertMember,
                                        onDeleteMember = viewModel::deleteMember,
                                    )
                                    AppRoute.TRANSACTIONS -> TransactionsScreen(
                                        state = state,
                                        onRecategorise = viewModel::recategorise,
                                        onBulkRecategorise = viewModel::bulkRecategorise,
                                        onFlipDirection = viewModel::flipDebitCredit,
                                        onUndo = viewModel::undoLastChange,
                                        onRerunAuto = viewModel::rerunAutoCategorise,
                                    )
                                    AppRoute.CATEGORIES -> CategoryManagerScreen(
                                        state = state,
                                        onAddKeyword = viewModel::addKeyword,
                                        onDeleteKeyword = viewModel::deleteKeyword,
                                        onAddCategory = viewModel::addCategory,
                                        onTestRule = viewModel::testRuleMatch,
                                        onDetectConflicts = viewModel::detectRuleConflicts,
                                    )
                                    AppRoute.RECURRING -> RecurringPaymentsScreen(state = state)
                                    AppRoute.REPORTS -> ReportsScreen(
                                        state = state,
                                        onSelectMonth = viewModel::selectMonth,
                                    )
                                    AppRoute.SMART_TIPS -> SmartTipsScreen(state = state)
                                    AppRoute.AUDIT -> FinancialAuditScreen(
                                        state = state,
                                        onSelectMonth = viewModel::selectMonth,
                                        onNavigateKey = viewModel::navigateByKey,
                                    )
                                    AppRoute.AI_ASSISTANT -> AiAssistantScreen(
                                        state = state,
                                        onSaveAiConfig = viewModel::saveAiConfig,
                                        onSendMessage = viewModel::sendAiMessage,
                                        onClearHistory = viewModel::clearAiHistory,
                                    )
                                    AppRoute.SETTINGS -> SettingsAndExportScreen(
                                        state = state,
                                        onUpdateSetting = viewModel::updateSetting,
                                        onExportCsv = viewModel::exportCsv,
                                        onExportXlsx = viewModel::exportXlsx,
                                        onExportPdf = viewModel::exportPdf,
                                        onLoadSample = viewModel::loadSampleData,
                                        onClearAll = viewModel::clearAllData,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
