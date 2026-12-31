package com.example.ui.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.automirrored.filled.FactCheck
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.ui.graphics.vector.ImageVector

enum class NavSection(val label: String) {
    DATA("DATA"),
    OVERVIEW("OVERVIEW"),
    BUDGET_GOALS("BUDGET & GOALS"),
    MONEY_TX("MONEY & TRANSACTIONS"),
    REPORTS("REPORTS & INSIGHTS"),
    SYSTEM("ASSISTANT & SETTINGS"),
}

enum class AppRoute(
    val route: String,
    val title: String,
    val section: NavSection,
    val icon: ImageVector,
) {
    UPLOAD("upload", "Upload PDF", NavSection.DATA, Icons.Filled.UploadFile),
    CALENDAR("calendar", "Statement Calendar", NavSection.DATA, Icons.Filled.CalendarMonth),

    DASHBOARD("dashboard", "Dashboard", NavSection.OVERVIEW, Icons.Filled.Dashboard),
    SPLIT_503020("split_503020", "Need / Want / Invest", NavSection.OVERVIEW, Icons.Filled.PieChart),
    NET_WORTH("net_worth", "Net Worth", NavSection.OVERVIEW, Icons.Filled.AccountBalance),
    FORECAST("forecast", "Cash Flow Forecast", NavSection.OVERVIEW, Icons.AutoMirrored.Filled.TrendingUp),
    CREDIT_SCORE("credit_score", "Credit Score", NavSection.OVERVIEW, Icons.Filled.Speed),

    BUDGETS("budgets", "Budgets & Pace", NavSection.BUDGET_GOALS, Icons.Filled.AccountBalanceWallet),
    GOALS("goals", "Goals", NavSection.BUDGET_GOALS, Icons.Filled.Flag),

    ACCOUNTS("accounts", "Accounts", NavSection.MONEY_TX, Icons.Filled.CreditCard),
    INVESTMENTS("investments", "Investments", NavSection.MONEY_TX, Icons.AutoMirrored.Filled.ShowChart),
    HOUSEHOLD("household", "Household", NavSection.MONEY_TX, Icons.Filled.Groups),
    TRANSACTIONS("transactions", "Transactions", NavSection.MONEY_TX, Icons.AutoMirrored.Filled.CompareArrows),
    CATEGORIES("categories", "Category Manager", NavSection.MONEY_TX, Icons.Filled.Category),
    RECURRING("recurring", "Recurring Payments", NavSection.MONEY_TX, Icons.Filled.Repeat),

    REPORTS("reports", "Reports & Charts", NavSection.REPORTS, Icons.Filled.BarChart),
    SMART_TIPS("smart_tips", "Smart Tips", NavSection.REPORTS, Icons.Filled.Lightbulb),
    AUDIT("audit", "Financial Audit", NavSection.REPORTS, Icons.AutoMirrored.Filled.FactCheck),

    AI_ASSISTANT("ai_assistant", "AI Assistant", NavSection.SYSTEM, Icons.Filled.AutoAwesome),
    SETTINGS("settings", "Settings & Export", NavSection.SYSTEM, Icons.Filled.Settings),
}
