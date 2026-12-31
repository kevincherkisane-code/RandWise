package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StatementDao {
    @Query("SELECT * FROM statements ORDER BY periodEnd DESC, importedAt DESC")
    fun observeAll(): Flow<List<StatementEntity>>

    @Query("SELECT * FROM statements WHERE fileHash = :hash LIMIT 1")
    suspend fun findByHash(hash: String): StatementEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(statement: StatementEntity): Long

    @Query("DELETE FROM statements WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM statements")
    suspend fun deleteAll()
}

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY isLiability ASC, name ASC")
    fun observeAll(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts")
    suspend fun getAll(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE LOWER(bankName) = LOWER(:bankName) AND isLiability = 0 LIMIT 1")
    suspend fun findByBank(bankName: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(account: AccountEntity): Long

    @Update
    suspend fun update(account: AccountEntity)

    @Query("DELETE FROM accounts WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM accounts")
    suspend fun deleteAll()
}

@Dao
interface TransactionDao {
    @Query("SELECT * FROM transactions ORDER BY dateIso DESC, id DESC")
    fun observeAll(): Flow<List<TransactionEntity>>

    @Query("SELECT * FROM transactions ORDER BY dateIso DESC, id DESC")
    suspend fun getAll(): List<TransactionEntity>

    @Query("SELECT * FROM transactions WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): TransactionEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(tx: TransactionEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(txs: List<TransactionEntity>): List<Long>

    @Update
    suspend fun update(tx: TransactionEntity)

    @Update
    suspend fun updateAll(txs: List<TransactionEntity>)

    @Query("DELETE FROM transactions WHERE statementId = :statementId")
    suspend fun deleteByStatementId(statementId: Long)

    @Query("DELETE FROM transactions WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM transactions")
    suspend fun deleteAll()
}

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAll(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(category: CategoryEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>): List<Long>

    @Update
    suspend fun update(category: CategoryEntity)

    @Query("DELETE FROM categories WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT COUNT(*) FROM categories")
    suspend fun count(): Int
}

@Dao
interface CategoryKeywordDao {
    @Query("SELECT * FROM category_keywords ORDER BY priority DESC, LENGTH(normalizedKeyword) DESC")
    fun observeAll(): Flow<List<CategoryKeywordEntity>>

    @Query("SELECT * FROM category_keywords ORDER BY priority DESC, LENGTH(normalizedKeyword) DESC")
    suspend fun getAll(): List<CategoryKeywordEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(keyword: CategoryKeywordEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(keywords: List<CategoryKeywordEntity>)

    @Query("DELETE FROM category_keywords WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE category_keywords SET matchCount = :count WHERE id = :id")
    suspend fun updateMatchCount(id: Long, count: Int)
}

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budgets")
    fun observeAll(): Flow<List<BudgetEntity>>

    @Query("SELECT * FROM budgets")
    suspend fun getAll(): List<BudgetEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(budget: BudgetEntity): Long

    @Query("DELETE FROM budgets WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM budgets")
    suspend fun deleteAll()
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY priority ASC, name ASC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(goal: GoalEntity): Long

    @Query("DELETE FROM goals WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM goals")
    suspend fun deleteAll()
}

@Dao
interface InvestmentDao {
    @Query("SELECT * FROM investments ORDER BY name ASC")
    fun observeAll(): Flow<List<InvestmentEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(investment: InvestmentEntity): Long

    @Query("DELETE FROM investments WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM investments")
    suspend fun deleteAll()
}

@Dao
interface NetWorthSnapshotDao {
    @Query("SELECT * FROM net_worth_snapshots ORDER BY monthIso ASC")
    fun observeAll(): Flow<List<NetWorthSnapshotEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(snapshot: NetWorthSnapshotEntity): Long

    @Query("DELETE FROM net_worth_snapshots")
    suspend fun deleteAll()
}

@Dao
interface CreditScoreDao {
    @Query("SELECT * FROM credit_scores ORDER BY recordedDate ASC, id ASC")
    fun observeAll(): Flow<List<CreditScoreEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(score: CreditScoreEntity): Long

    @Query("DELETE FROM credit_scores WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM credit_scores")
    suspend fun deleteAll()
}

@Dao
interface HouseholdMemberDao {
    @Query("SELECT * FROM household_members ORDER BY name ASC")
    fun observeAll(): Flow<List<HouseholdMemberEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(member: HouseholdMemberEntity): Long

    @Query("DELETE FROM household_members WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM household_members")
    suspend fun deleteAll()
}

@Dao
interface SettingDao {
    @Query("SELECT * FROM settings")
    fun observeAll(): Flow<List<SettingEntity>>

    @Query("SELECT value FROM settings WHERE `key` = :key LIMIT 1")
    suspend fun getValue(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun set(setting: SettingEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun setAll(settings: List<SettingEntity>)
}

@Dao
interface AiMessageDao {
    @Query("SELECT * FROM ai_messages ORDER BY timestampMs ASC, id ASC")
    fun observeAll(): Flow<List<AiMessageEntity>>

    @Query("SELECT * FROM ai_messages ORDER BY timestampMs DESC, id DESC LIMIT :limit")
    suspend fun getRecent(limit: Int): List<AiMessageEntity>

    @Insert
    suspend fun insert(message: AiMessageEntity): Long

    @Query("DELETE FROM ai_messages")
    suspend fun deleteAll()
}

@Dao
interface AuditDao {
    @Query("SELECT * FROM recategorisation_audit ORDER BY timestampMs DESC LIMIT 200")
    fun observeAll(): Flow<List<RecategorisationAuditEntity>>

    @Query("SELECT batchId FROM recategorisation_audit ORDER BY timestampMs DESC, id DESC LIMIT 1")
    suspend fun getLatestBatchId(): String?

    @Query("SELECT * FROM recategorisation_audit WHERE batchId = :batchId")
    suspend fun getBatch(batchId: String): List<RecategorisationAuditEntity>

    @Insert
    suspend fun insertAll(entries: List<RecategorisationAuditEntity>)

    @Query("DELETE FROM recategorisation_audit WHERE batchId = :batchId")
    suspend fun deleteBatch(batchId: String)

    @Query("DELETE FROM recategorisation_audit")
    suspend fun deleteAll()
}
