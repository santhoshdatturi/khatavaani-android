package khatavaani.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface TransactionDao {

  @Query(
    """
    SELECT * FROM transactions
    WHERE partyId = :partyId
    ORDER BY createdAtMillis DESC
    """,
  )
  fun observePartyTransactions(partyId: String): Flow<List<TransactionEntity>>

  @Transaction
  @Query(
    """
    SELECT * FROM transactions
    WHERE (:partyType IS NULL OR partyType = :partyType)
    ORDER BY createdAtMillis DESC
    LIMIT :limit
    """,
  )
  fun observeHistory(partyType: String?, limit: Int = 100): Flow<List<TransactionWithParty>>

  @Query("SELECT * FROM transactions WHERE idempotencyKey = :idempotencyKey LIMIT 1")
  suspend fun findByIdempotencyKey(idempotencyKey: String): TransactionEntity?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insert(entity: TransactionEntity)

  @Transaction
  suspend fun recordTransaction(
    partyDao: PartyDao,
    entityBuilder: (currentBalancePaise: Long) -> TransactionEntity,
  ): TransactionEntity? {
    val probe = entityBuilder(0L)
    findByIdempotencyKey(probe.idempotencyKey)?.let { return it }

    val party = partyDao.getPartyWithAliases(probe.partyId)?.party ?: return null
    val finalEntity = entityBuilder(party.outstandingBalancePaise)
    insert(finalEntity)
    partyDao.updateBalance(
      partyId = party.id,
      balancePaise = finalEntity.balanceAfterPaise,
      lastTxnAtMillis = finalEntity.createdAtMillis,
    )
    return finalEntity
  }
}
