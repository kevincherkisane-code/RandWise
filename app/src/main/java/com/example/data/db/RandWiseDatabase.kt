package com.example.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StatementEntity::class,
        AccountEntity::class,
        TransactionEntity::class,
        CategoryEntity::class,
        CategoryKeywordEntity::class,
        BudgetEntity::class,
        GoalEntity::class,
        InvestmentEntity::class,
        NetWorthSnapshotEntity::class,
        CreditScoreEntity::class,
        HouseholdMemberEntity::class,
        SettingEntity::class,
        AiMessageEntity::class,
        RecategorisationAuditEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RandWiseDatabase : RoomDatabase() {
    abstract fun statementDao(): StatementDao
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryDao(): CategoryDao
    abstract fun categoryKeywordDao(): CategoryKeywordDao
    abstract fun budgetDao(): BudgetDao
    abstract fun goalDao(): GoalDao
    abstract fun investmentDao(): InvestmentDao
    abstract fun netWorthSnapshotDao(): NetWorthSnapshotDao
    abstract fun creditScoreDao(): CreditScoreDao
    abstract fun householdMemberDao(): HouseholdMemberDao
    abstract fun settingDao(): SettingDao
    abstract fun aiMessageDao(): AiMessageDao
    abstract fun auditDao(): AuditDao

    companion object {
        @Volatile
        private var instance: RandWiseDatabase? = null

        fun getInstance(context: Context): RandWiseDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RandWiseDatabase::class.java,
                    "randwise_local.db",
                ).build().also { instance = it }
            }
        }
    }
}
