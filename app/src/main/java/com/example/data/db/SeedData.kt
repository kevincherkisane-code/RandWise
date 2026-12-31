package com.example.data.db

import com.example.core.Formatters
import com.example.core.SecureKeyStore

/**
 * Seeds authentic South African categories & merchant keywords on first run,
 * plus optional made-up sample data so users can test every screen before uploading real PDFs.
 */
object SeedData {

    data class CatSeed(
        val name: String,
        val bucket: String,
        val isFixed: Boolean,
        val colorHex: String,
        val parentName: String? = null,
        val keywords: List<Pair<String, Int>> = emptyList(),
    )

    val southAfricanCategories: List<CatSeed> = listOf(
        // Needs
        CatSeed("Housing", "NEED", true, "#0F6E56"),
        CatSeed("Rent", "NEED", true, "#0F6E56", "Housing", listOf("rent" to 20, "rental" to 20, "landlord" to 18, "homeloan" to 20, "bond" to 18, "levy" to 15, "body corp" to 18)),
        CatSeed("Utilities & Electricity", "NEED", false, "#0891B2", "Housing", listOf("eskom" to 25, "prepaid elec" to 25, "electricity" to 20, "city of cape town" to 22, "city of joburg" to 22, "ethekwini" to 22, "municipal" to 16, "water" to 14, "prepaid power" to 22)),
        CatSeed("Wi-Fi", "NEED", true, "#0284C7", "Housing", listOf("vumatel" to 25, "openserve" to 25, "afrihost" to 25, "webafrica" to 25, "rain wifi" to 25, "cool ideas" to 25, "vox telecom" to 25, "fibre" to 20)),
        CatSeed("Cellphone", "NEED", true, "#2563EB", "Housing", listOf("vodacom" to 22, "mtn" to 22, "telkom mobile" to 22, "cell c" to 22, "airtime" to 18, "data bundle" to 20)),

        CatSeed("Food", "NEED", false, "#15803D"),
        CatSeed("Groceries", "NEED", false, "#15803D", "Food", listOf("checkers" to 25, "pick n pay" to 25, "pnp " to 22, "woolworths" to 22, "spar" to 22, "shoprite" to 25, "boxer" to 22, "food lovers" to 24, "makro food" to 22, "usave" to 22, "sixty60" to 25, "pnp asap" to 25)),

        CatSeed("Mobility", "NEED", false, "#475569"),
        CatSeed("Transport", "NEED", false, "#475569", "Mobility", listOf("uber" to 22, "bolt" to 22, "gautrain" to 25, "myciti" to 25, "rea vaya" to 25, "sanral" to 24, "etoll" to 24, "parking" to 16)),
        CatSeed("Fuel", "NEED", false, "#334155", "Mobility", listOf("engen" to 25, "shell" to 22, "bp " to 22, "caltex" to 25, "sasol" to 25, "totalenergies" to 25, "astron" to 24, "fuel" to 16)),
        CatSeed("Vehicle Maintenance", "NEED", false, "#64748B", "Mobility", listOf("tiger wheel" to 25, "supa quick" to 25, "bosch service" to 22, "car wash" to 18, "autozone" to 22, "midas" to 22, "tyre" to 18)),

        CatSeed("Health & Protection", "NEED", false, "#0D9488"),
        CatSeed("Medical", "NEED", false, "#0D9488", "Health & Protection", listOf("dis chem" to 24, "dischem" to 24, "clicks" to 22, "pharmacy" to 20, "doctor" to 18, "netcare" to 25, "mediclinic" to 25, "life healthcare" to 25, "dentist" to 20, "optometrist" to 20)),
        CatSeed("Insurance", "NEED", true, "#1E4E79", "Health & Protection", listOf("discovery" to 22, "santam" to 25, "outsurance" to 25, "king price" to 25, "miway" to 25, "old mutual" to 20, "sanlam" to 20, "momentum" to 20, "hollard" to 25, "naked insurance" to 25, "medical aid" to 24)),
        CatSeed("Banking Fees", "NEED", true, "#64748B", null, listOf("monthly admin fee" to 25, "account fee" to 24, "service fee" to 22, "admin fee" to 20, "debit order fee" to 24, "sms fee" to 22, "cash deposit fee" to 24, "atm fee" to 22, "bank charge" to 22)),

        // Wants
        CatSeed("Takeaways", "WANT", false, "#D97706", "Food", listOf("kfc" to 25, "nandos" to 25, "mcdonalds" to 25, "steers" to 25, "debonairs" to 25, "wimpy" to 24, "roman s pizza" to 25, "romans pizza" to 25, "uber eats" to 26, "mr d food" to 26, "mrd food" to 26, "chicken licken" to 25, "kauai" to 24, "mug bean" to 24)),
        CatSeed("Restaurants", "WANT", false, "#EA580C", "Food", listOf("spur" to 24, "rocomamas" to 25, "vida e" to 24, "seattle coffee" to 24, "starbucks" to 24, "ocean basket" to 25, "col cacchio" to 25, "tashas" to 24, "restaurant" to 16, "bistro" to 16, "cafe" to 15)),
        CatSeed("Clothing & Shoes", "WANT", false, "#BE185D", null, listOf("mr price" to 25, "mrp" to 22, "truworths" to 25, "edgars" to 25, "foschini" to 25, "cotton on" to 25, "zara" to 24, "h m" to 22, "superbalist" to 25, "nike" to 22, "adidas" to 22, "totalsports" to 25, "sportscene" to 25)),
        CatSeed("Personal Care", "WANT", false, "#9333EA", null, listOf("barber" to 20, "salon" to 20, "sorbet" to 25, "virgin active" to 25, "planet fitness" to 25, "gym" to 18, "hair" to 14)),
        CatSeed("Entertainment", "WANT", false, "#7C3AED", null, listOf("ster kinekor" to 25, "nu metro" to 25, "netflix" to 25, "showmax" to 25, "dstv" to 25, "multichoice" to 25, "spotify" to 25, "youtube premium" to 25, "apple music" to 25, "computicket" to 25, "quicket" to 24)),
        CatSeed("Online & Digital", "WANT", false, "#4F46E5", null, listOf("takealot" to 25, "amazon" to 24, "google play" to 24, "apple com bill" to 24, "icloud" to 24, "steam" to 22, "shein" to 25, "temu" to 25, "checkers60" to 22)),
        CatSeed("Donations & Gifts", "WANT", false, "#DB2777", null, listOf("gift" to 15, "charity" to 18, "donation" to 18, "tithe" to 20)),

        // Investing & Savings
        CatSeed("Investments", "INVEST", true, "#065F46", null, listOf("easyequities" to 26, "easy equities" to 26, "allan gray" to 26, "coronation" to 26, "satrix" to 26, "sygnia" to 26, "ninety one" to 25, "10x" to 25, "tfsa" to 26, "retirement annuity" to 26)),
        CatSeed("Savings", "SAVINGS", true, "#16A34A", null, listOf("live better" to 22, "save pocket" to 25, "savings pocket" to 25, "notice deposit" to 25, "fixed deposit" to 25, "emergency fund" to 25, "stash" to 22)),

        // Income & Transfers
        CatSeed("Income", "INCOME", false, "#15803D", null, listOf("salary" to 25, "payroll" to 25, "wages" to 24, "stipend" to 22, "freelance" to 20, "dividend" to 22, "interest received" to 25, "cashback" to 20, "refund" to 18, "sars refund" to 26)),
        CatSeed("Transfer", "TRANSFER", false, "#64748B", null, listOf("transfer" to 20, "internal transfer" to 26, "own account" to 25, "inter account" to 25, "payment to card" to 24, "credit card payment" to 24)),
        CatSeed("Uncategorised", "WANT", false, "#94A3B8", null, emptyList()),
    )

    fun defaultSettings(): List<SettingEntity> = listOf(
        SettingEntity("first_run_complete", "false"),
        SettingEntity("vault_token", SecureKeyStore.generateVaultToken()),
        SettingEntity("currency_symbol", "R"),
        SettingEntity("date_format", "DD/MM/YYYY"),
        SettingEntity("dark_mode", "false"),
        SettingEntity("accent_color", "teal"),
        SettingEntity("target_need_pct", "50"),
        SettingEntity("target_want_pct", "30"),
        SettingEntity("target_invest_pct", "20"),
        SettingEntity("payday_day", "25"),
        SettingEntity("ai_enabled", "false"),
        SettingEntity("ai_model", "claude-3-5-sonnet-20241022"),
        SettingEntity("ai_key_encrypted", ""),
        SettingEntity("ai_key_storage_backend", "OS_KEYSTORE"),
    )

    /**
     * Populates a realistic, strictly made-up South African 3-month sample dataset
     * (Oct, Nov, Dec 2026) so users can inspect every dashboard, chart, budget pace,
     * recurring item, net worth curve, and audit score immediately.
     */
    suspend fun loadSampleData(db: RandWiseDatabase) {
        val catMap = db.categoryDao().getAll().associateBy { it.name }
        fun catId(name: String): Long? = catMap[name]?.id

        // Household members
        val member1 = db.householdMemberDao().upsert(
            HouseholdMemberEntity(name = "Thabo M.", role = "Primary", monthlyIncomeTargetCents = 3850000L, colorHex = "#0F6E56"),
        )
        val member2 = db.householdMemberDao().upsert(
            HouseholdMemberEntity(name = "Lindiwe M.", role = "Partner", monthlyIncomeTargetCents = 2200000L, colorHex = "#1E4E79"),
        )

        // Accounts (including savings, investments, and a liability!)
        val capitecAcc = db.accountDao().insert(
            AccountEntity(name = "Capitec Global One", bankName = "Capitec", accountType = "CHECKING", isLiability = false, currentBalanceCents = 2485040L, ownerMemberId = member1, notes = "Primary salary account (sample)"),
        )
        val fnbSavAcc = db.accountDao().insert(
            AccountEntity(name = "FNB Savings Pocket", bankName = "FNB", accountType = "SAVINGS", isLiability = false, currentBalanceCents = 6840000L, ownerMemberId = member1, notes = "Emergency fund (sample)"),
        )
        val easyEqAcc = db.accountDao().insert(
            AccountEntity(name = "EasyEquities TFSA", bankName = "EasyEquities", accountType = "INVESTMENT", isLiability = false, currentBalanceCents = 14250000L, ownerMemberId = member2, notes = "Index ETF portfolio (sample)"),
        )
        db.accountDao().insert(
            AccountEntity(name = "Vehicle Finance", bankName = "WesBank", accountType = "LOAN", isLiability = true, currentBalanceCents = 11200000L, ownerMemberId = member1, notes = "Manual liability balance (sample)"),
        )
        db.accountDao().insert(
            AccountEntity(name = "Discovery Credit Card", bankName = "Discovery Bank", accountType = "CREDIT_CARD", isLiability = true, currentBalanceCents = 845000L, ownerMemberId = member2, notes = "Monthly card balance (sample)"),
        )

        // Sample statements
        val stmtOct = db.statementDao().insert(
            StatementEntity(
                fileHash = Formatters.sha256("SAMPLE_CAPITEC_2026_10"),
                fileName = "capitec_oct_2026_sample.pdf",
                bankName = "Capitec",
                accountHolder = "Thabo M. (Sample)",
                accountNumberMasked = "****4821",
                periodStart = "2026-10-01",
                periodEnd = "2026-10-31",
                openingBalanceCents = 1650000L,
                closingBalanceCents = 2012000L,
                importedAt = System.currentTimeMillis() - 60L * 86400000L,
                reconciled = true,
                warningMessage = null,
                transactionCount = 18,
            ),
        )
        val stmtNov = db.statementDao().insert(
            StatementEntity(
                fileHash = Formatters.sha256("SAMPLE_CAPITEC_2026_11"),
                fileName = "capitec_nov_2026_sample.pdf",
                bankName = "Capitec",
                accountHolder = "Thabo M. (Sample)",
                accountNumberMasked = "****4821",
                periodStart = "2026-11-01",
                periodEnd = "2026-11-30",
                openingBalanceCents = 2012000L,
                closingBalanceCents = 2295000L,
                importedAt = System.currentTimeMillis() - 30L * 86400000L,
                reconciled = true,
                warningMessage = null,
                transactionCount = 18,
            ),
        )
        val stmtDec = db.statementDao().insert(
            StatementEntity(
                fileHash = Formatters.sha256("SAMPLE_CAPITEC_2026_12"),
                fileName = "capitec_dec_2026_sample.pdf",
                bankName = "Capitec",
                accountHolder = "Thabo M. (Sample)",
                accountNumberMasked = "****4821",
                periodStart = "2026-12-01",
                periodEnd = "2026-12-27",
                openingBalanceCents = 2295000L,
                closingBalanceCents = 2485040L,
                importedAt = System.currentTimeMillis(),
                reconciled = true,
                warningMessage = null,
                transactionCount = 16,
            ),
        )

        data class RawTx(val stmt: Long, val acc: Long, val date: String, val desc: String, val cents: Long, val debit: Boolean, val cat: String, val isTrf: Boolean = false, val occ: Int = 0)
        val txs = listOf(
            // October 2026 (Complete)
            RawTx(stmtOct, capitecAcc, "2026-10-01", "JUST PROPERTY RENT", 980000L, true, "Rent"),
            RawTx(stmtOct, capitecAcc, "2026-10-02", "VUMATEL AFRIHOST FIBRE", 79900L, true, "Wi-Fi"),
            RawTx(stmtOct, capitecAcc, "2026-10-03", "VODACOM CONTRACT", 44900L, true, "Cellphone"),
            RawTx(stmtOct, capitecAcc, "2026-10-04", "CHECKERS SIXTY60", 142050L, true, "Groceries"),
            RawTx(stmtOct, capitecAcc, "2026-10-06", "DISCOVERY HEALTH AID", 285000L, true, "Insurance"),
            RawTx(stmtOct, capitecAcc, "2026-10-08", "ENGEN GARAGE SANDTON", 95000L, true, "Fuel"),
            RawTx(stmtOct, capitecAcc, "2026-10-10", "ESKOM PREPAID ELEC", 85000L, true, "Utilities & Electricity"),
            RawTx(stmtOct, capitecAcc, "2026-10-12", "PICK N PAY HYPER", 164000L, true, "Groceries"),
            RawTx(stmtOct, capitecAcc, "2026-10-14", "NANDOS DRIVE THRU", 32500L, true, "Takeaways"),
            RawTx(stmtOct, capitecAcc, "2026-10-15", "NETFLIX.COM", 19900L, true, "Entertainment"),
            RawTx(stmtOct, capitecAcc, "2026-10-18", "WOOLWORTHS FOOD", 92000L, true, "Groceries"),
            RawTx(stmtOct, capitecAcc, "2026-10-19", "VIDA E CAFFE", 9800L, true, "Restaurants"),
            RawTx(stmtOct, capitecAcc, "2026-10-20", "DIS-CHEM PHARMACY", 46000L, true, "Medical"),
            RawTx(stmtOct, capitecAcc, "2026-10-22", "TAKEALOT.COM ORDER", 112000L, true, "Online & Digital"),
            RawTx(stmtOct, capitecAcc, "2026-10-25", "ACME SA PAYROLL SALARY", 3850000L, false, "Income"),
            RawTx(stmtOct, capitecAcc, "2026-10-26", "EASYEQUITIES TFSA DEBIT", 350000L, true, "Investments"),
            RawTx(stmtOct, capitecAcc, "2026-10-26", "TRANSFER TO FNB SAVINGS", 400000L, true, "Transfer", true),
            RawTx(stmtOct, fnbSavAcc, "2026-10-26", "TRANSFER FROM CAPITEC", 400000L, false, "Transfer", true),
            RawTx(stmtOct, capitecAcc, "2026-10-30", "MONTHLY ADMIN FEE", 7500L, true, "Banking Fees"),

            // November 2026 (Complete)
            RawTx(stmtNov, capitecAcc, "2026-11-01", "JUST PROPERTY RENT", 980000L, true, "Rent"),
            RawTx(stmtNov, capitecAcc, "2026-11-02", "VUMATEL AFRIHOST FIBRE", 79900L, true, "Wi-Fi"),
            RawTx(stmtNov, capitecAcc, "2026-11-03", "VODACOM CONTRACT", 44900L, true, "Cellphone"),
            RawTx(stmtNov, capitecAcc, "2026-11-05", "CHECKERS SIXTY60", 168000L, true, "Groceries"),
            RawTx(stmtNov, capitecAcc, "2026-11-06", "DISCOVERY HEALTH AID", 285000L, true, "Insurance"),
            RawTx(stmtNov, capitecAcc, "2026-11-09", "SHELL ULTRA CITY", 102000L, true, "Fuel"),
            RawTx(stmtNov, capitecAcc, "2026-11-11", "ESKOM PREPAID ELEC", 92000L, true, "Utilities & Electricity"),
            RawTx(stmtNov, capitecAcc, "2026-11-13", "MR PRICE CLOTHING", 125000L, true, "Clothing & Shoes"),
            RawTx(stmtNov, capitecAcc, "2026-11-14", "UBER EATS ORDER", 44500L, true, "Takeaways"),
            RawTx(stmtNov, capitecAcc, "2026-11-15", "NETFLIX.COM", 19900L, true, "Entertainment"),
            RawTx(stmtNov, capitecAcc, "2026-11-18", "SPAR SUPERMARKET", 114000L, true, "Groceries"),
            RawTx(stmtNov, capitecAcc, "2026-11-20", "SPUR STEAK RANCH", 68000L, true, "Restaurants"),
            RawTx(stmtNov, capitecAcc, "2026-11-22", "VIRGIN ACTIVE GYM", 64000L, true, "Personal Care"),
            RawTx(stmtNov, capitecAcc, "2026-11-25", "ACME SA PAYROLL SALARY", 3850000L, false, "Income"),
            RawTx(stmtNov, capitecAcc, "2026-11-26", "EASYEQUITIES TFSA DEBIT", 350000L, true, "Investments"),
            RawTx(stmtNov, capitecAcc, "2026-11-26", "SAVE POCKET AUTO", 300000L, true, "Savings"),
            RawTx(stmtNov, capitecAcc, "2026-11-27", "UBER TRIP SANDTON", 18500L, true, "Transport"),
            RawTx(stmtNov, capitecAcc, "2026-11-30", "MONTHLY ADMIN FEE", 7500L, true, "Banking Fees"),

            // December 2026 (Current Month — great for Budget Pace!)
            RawTx(stmtDec, capitecAcc, "2026-12-01", "JUST PROPERTY RENT", 980000L, true, "Rent"),
            RawTx(stmtDec, capitecAcc, "2026-12-02", "VUMATEL AFRIHOST FIBRE", 79900L, true, "Wi-Fi"),
            RawTx(stmtDec, capitecAcc, "2026-12-03", "VODACOM CONTRACT", 44900L, true, "Cellphone"),
            RawTx(stmtDec, capitecAcc, "2026-12-04", "CHECKERS HYPER", 215000L, true, "Groceries"),
            RawTx(stmtDec, capitecAcc, "2026-12-06", "DISCOVERY HEALTH AID", 285000L, true, "Insurance"),
            RawTx(stmtDec, capitecAcc, "2026-12-08", "ENGEN QUICKSHOP", 118000L, true, "Fuel"),
            RawTx(stmtDec, capitecAcc, "2026-12-10", "ESKOM PREPAID ELEC", 96000L, true, "Utilities & Electricity"),
            RawTx(stmtDec, capitecAcc, "2026-12-12", "PICK N PAY LOCAL", 184000L, true, "Groceries"),
            RawTx(stmtDec, capitecAcc, "2026-12-14", "KFC ROSEBANK", 38000L, true, "Takeaways"),
            RawTx(stmtDec, capitecAcc, "2026-12-15", "NETFLIX.COM", 19900L, true, "Entertainment"),
            RawTx(stmtDec, capitecAcc, "2026-12-17", "TAKEALOT HOLIDAY ORDER", 249000L, true, "Online & Digital"),
            RawTx(stmtDec, capitecAcc, "2026-12-18", "MR D FOOD", 52000L, true, "Takeaways"),
            RawTx(stmtDec, capitecAcc, "2026-12-20", "WOOLWORTHS FOOD", 132000L, true, "Groceries"),
            RawTx(stmtDec, capitecAcc, "2026-12-21", "MYSTERY MERCHANT PTY", 41000L, true, "Uncategorised"),
            RawTx(stmtDec, capitecAcc, "2026-12-23", "VIRGIN ACTIVE GYM", 64000L, true, "Personal Care"),
            RawTx(stmtDec, capitecAcc, "2026-12-25", "ACME SA PAYROLL SALARY", 3850000L, false, "Income"),
            RawTx(stmtDec, capitecAcc, "2026-12-26", "EASYEQUITIES TFSA DEBIT", 350000L, true, "Investments"),
            RawTx(stmtDec, capitecAcc, "2026-12-26", "SAVE POCKET AUTO", 300000L, true, "Savings"),
        )

        val entities = txs.map { r ->
            val uncat = r.cat == "Uncategorised"
            TransactionEntity(
                statementId = r.stmt,
                accountId = r.acc,
                dateIso = r.date,
                description = r.desc,
                normalizedDescription = Formatters.normalizeText(r.desc),
                amountCents = r.cents,
                isDebit = r.debit,
                categoryId = if (uncat) catId("Uncategorised") else catId(r.cat),
                sourceCategoryLabel = if (uncat) null else r.cat,
                categorisationSource = if (uncat) "UNCATEGORISED" else "KEYWORD",
                confidence = if (uncat) 0.0 else 0.96,
                isManualOverride = false,
                isTransfer = r.isTrf,
                dedupHash = Formatters.transactionDedupHash(r.date, r.desc, r.cents, r.debit, r.occ),
            )
        }
        db.transactionDao().insertAllIgnore(entities)

        // Budgets
        val budgets = listOf(
            "Rent" to (980000L to true),
            "Groceries" to (500000L to false),
            "Utilities & Electricity" to (120000L to false),
            "Wi-Fi" to (80000L to true),
            "Cellphone" to (45000L to true),
            "Fuel" to (130000L to false),
            "Insurance" to (285000L to true),
            "Takeaways" to (70000L to false),
            "Restaurants" to (80000L to false),
            "Online & Digital" to (150000L to false),
            "Entertainment" to (50000L to false),
            "Personal Care" to (80000L to false),
        )
        budgets.forEach { (name, pair) ->
            catId(name)?.let { id ->
                db.budgetDao().upsert(BudgetEntity(categoryId = id, monthlyLimitCents = pair.first, isFixed = pair.second))
            }
        }

        // Goals
        db.goalDao().upsert(GoalEntity(name = "6-Month Emergency Fund", targetCents = 15000000L, savedCents = 6840000L, monthlyContributionCents = 300000L, annualInterestRatePct = 7.75, priority = 1))
        db.goalDao().upsert(GoalEntity(name = "Cape Town Holiday", targetCents = 3500000L, savedCents = 1450000L, monthlyContributionCents = 200000L, annualInterestRatePct = 6.25, priority = 2))
        db.goalDao().upsert(GoalEntity(name = "Solar Backup System", targetCents = 8500000L, savedCents = 2200000L, monthlyContributionCents = 250000L, annualInterestRatePct = 7.0, priority = 3))

        // Investments
        db.investmentDao().upsert(InvestmentEntity(name = "Satrix 40 ETF", symbol = "STX40", accountId = easyEqAcc, units = 950.0, avgCostCentsPerUnit = 6850L, currentPriceCentsPerUnit = 7890L))
        db.investmentDao().upsert(InvestmentEntity(name = "Sygnia Itrix S&P 500", symbol = "SYG500", accountId = easyEqAcc, units = 520.0, avgCostCentsPerUnit = 8600L, currentPriceCentsPerUnit = 9950L))
        db.investmentDao().upsert(InvestmentEntity(name = "Satrix MSCI World", symbol = "STXWDM", accountId = easyEqAcc, units = 180.0, avgCostCentsPerUnit = 7400L, currentPriceCentsPerUnit = 8780L))

        // Net Worth history snapshots
        db.netWorthSnapshotDao().upsert(NetWorthSnapshotEntity(monthIso = "2026-07", assetsCents = 19800000L, liabilitiesCents = 13200000L, netWorthCents = 6600000L))
        db.netWorthSnapshotDao().upsert(NetWorthSnapshotEntity(monthIso = "2026-08", assetsCents = 20650000L, liabilitiesCents = 12950000L, netWorthCents = 7700000L))
        db.netWorthSnapshotDao().upsert(NetWorthSnapshotEntity(monthIso = "2026-09", assetsCents = 21400000L, liabilitiesCents = 12700000L, netWorthCents = 8700000L))
        db.netWorthSnapshotDao().upsert(NetWorthSnapshotEntity(monthIso = "2026-10", assetsCents = 22120000L, liabilitiesCents = 12450000L, netWorthCents = 9670000L))
        db.netWorthSnapshotDao().upsert(NetWorthSnapshotEntity(monthIso = "2026-11", assetsCents = 22890000L, liabilitiesCents = 12210000L, netWorthCents = 10680000L))
        db.netWorthSnapshotDao().upsert(NetWorthSnapshotEntity(monthIso = "2026-12", assetsCents = 23575040L, liabilitiesCents = 12045000L, netWorthCents = 11530040L))

        // Credit Score history
        db.creditScoreDao().insert(CreditScoreEntity(bureau = "ClearScore", score = 662, recordedDate = "2026-08-15", notes = "Sample snapshot"))
        db.creditScoreDao().insert(CreditScoreEntity(bureau = "ClearScore", score = 678, recordedDate = "2026-10-15", notes = "Lower card utilization"))
        db.creditScoreDao().insert(CreditScoreEntity(bureau = "ClearScore", score = 694, recordedDate = "2026-12-15", notes = "On-time streak"))
        db.creditScoreDao().insert(CreditScoreEntity(bureau = "TransUnion", score = 688, recordedDate = "2026-11-20", notes = "Sample bureau check"))
    }
}
