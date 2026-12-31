package com.example.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "statements",
    indices = [Index(value = ["fileHash"], unique = true)],
)
data class StatementEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val fileHash: String,
    val fileName: String,
    val bankName: String,
    val accountHolder: String,
    val accountNumberMasked: String,
    val periodStart: String,
    val periodEnd: String,
    val openingBalanceCents: Long,
    val closingBalanceCents: Long,
    val importedAt: Long,
    val reconciled: Boolean,
    val warningMessage: String?,
    val transactionCount: Int,
)

@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val bankName: String,
    val accountType: String, // CHECKING, SAVINGS, CREDIT_CARD, INVESTMENT, LOAN, CASH
    val isLiability: Boolean,
    val currentBalanceCents: Long,
    val ownerMemberId: Long? = null,
    val updatedAt: Long = System.currentTimeMillis(),
    val notes: String = "",
)

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["dedupHash"], unique = true),
        Index(value = ["dateIso"]),
        Index(value = ["categoryId"]),
        Index(value = ["accountId"]),
        Index(value = ["statementId"]),
    ],
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val statementId: Long?,
    val accountId: Long,
    val dateIso: String,
    val description: String,
    val normalizedDescription: String,
    val amountCents: Long, // Always positive integer cents
    val isDebit: Boolean,
    val balanceAfterCents: Long? = null,
    val categoryId: Long? = null,
    val sourceCategoryLabel: String? = null,
    val categorisationSource: String = "UNCATEGORISED", // MANUAL, KEYWORD, ML, UNCATEGORISED
    val confidence: Double = 0.0,
    val isManualOverride: Boolean = false,
    val isTransfer: Boolean = false,
    val transferPairId: Long? = null,
    val dedupHash: String,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "categories")
data class CategoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val parentId: Long? = null,
    val bucket: String, // NEED, WANT, INVEST, INCOME, TRANSFER, SAVINGS
    val isFixedBudget: Boolean = false,
    val colorHex: String = "#0F6E56",
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "category_keywords",
    indices = [Index(value = ["categoryId"])],
)
data class CategoryKeywordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val keyword: String,
    val normalizedKeyword: String,
    val priority: Int = 10,
    val matchCount: Int = 0,
)

@Entity(
    tableName = "budgets",
    indices = [Index(value = ["categoryId"], unique = true)],
)
data class BudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val categoryId: Long,
    val monthlyLimitCents: Long,
    val isFixed: Boolean = false,
    val note: String = "",
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetCents: Long,
    val savedCents: Long,
    val monthlyContributionCents: Long,
    val annualInterestRatePct: Double = 6.5,
    val priority: Int = 1, // 1 = High, 2 = Medium, 3 = Low
    val targetDateIso: String? = null,
)

@Entity(tableName = "investments")
data class InvestmentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val symbol: String,
    val accountId: Long? = null,
    val units: Double,
    val avgCostCentsPerUnit: Long,
    val currentPriceCentsPerUnit: Long,
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "net_worth_snapshots",
    indices = [Index(value = ["monthIso"], unique = true)],
)
data class NetWorthSnapshotEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val monthIso: String,
    val assetsCents: Long,
    val liabilitiesCents: Long,
    val netWorthCents: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "credit_scores")
data class CreditScoreEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val bureau: String, // TransUnion, Experian, ClearScore, XDS, DirectAxis
    val score: Int,
    val recordedDate: String,
    val notes: String = "",
)

@Entity(tableName = "household_members")
data class HouseholdMemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val role: String = "Member",
    val monthlyIncomeTargetCents: Long = 0L,
    val colorHex: String = "#0F6E56",
)

@Entity(tableName = "settings")
data class SettingEntity(
    @PrimaryKey val key: String,
    val value: String,
)

@Entity(tableName = "ai_messages")
data class AiMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val role: String, // user or assistant
    val content: String,
    val timestampMs: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "recategorisation_audit",
    indices = [Index(value = ["batchId"])],
)
data class RecategorisationAuditEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val batchId: String,
    val transactionId: Long,
    val oldCategoryId: Long?,
    val newCategoryId: Long?,
    val oldSource: String,
    val oldIsDebit: Boolean,
    val newIsDebit: Boolean,
    val oldIsManual: Boolean,
    val reason: String,
    val timestampMs: Long = System.currentTimeMillis(),
)
