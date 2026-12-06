package khatavaani.data.local.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface PartyDao {

  @Transaction
  @Query(
    """
    SELECT * FROM parties
    WHERE type = :type AND isArchived = 0
    ORDER BY lastTxnAtMillis DESC, name ASC
    """,
  )
  fun observePartiesWithAliases(type: String): Flow<List<PartyWithAliases>>

  @Transaction
  @Query("SELECT * FROM parties WHERE id = :partyId LIMIT 1")
  suspend fun getPartyWithAliases(partyId: String): PartyWithAliases?

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertParty(party: PartyEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAliases(aliases: List<PartyAliasEntity>)

  @Transaction
  suspend fun createPartyWithAliases(party: PartyEntity, aliases: List<PartyAliasEntity>) {
    insertParty(party)
    if (aliases.isNotEmpty()) {
      insertAliases(aliases)
    }
  }
}
