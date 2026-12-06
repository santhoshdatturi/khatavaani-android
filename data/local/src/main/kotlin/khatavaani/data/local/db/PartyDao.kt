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
  fun observePartyWithAliases(partyId: String): Flow<PartyWithAliases?>

  @Transaction
  @Query("SELECT * FROM parties WHERE id = :partyId LIMIT 1")
  suspend fun getPartyWithAliases(partyId: String): PartyWithAliases?

  @Query("UPDATE parties SET outstandingBalancePaise = :balancePaise, lastTxnAtMillis = :lastTxnAtMillis WHERE id = :partyId")
  suspend fun updateBalance(partyId: String, balancePaise: Long, lastTxnAtMillis: Long)

  @Insert(onConflict = OnConflictStrategy.ABORT)
  suspend fun insertParty(party: PartyEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertAliases(aliases: List<PartyAliasEntity>)

  @Query("UPDATE parties SET name = :name, phone = :phone, photoFileId = :photoFileId, photoUrl = :photoUrl WHERE id = :partyId")
  suspend fun updatePartyDetails(
    partyId: String,
    name: String,
    phone: String?,
    photoFileId: String?,
    photoUrl: String?,
  )

  @Query("DELETE FROM party_aliases WHERE partyId = :partyId")
  suspend fun deleteAliasesForParty(partyId: String)

  @Transaction
  suspend fun createPartyWithAliases(party: PartyEntity, aliases: List<PartyAliasEntity>) {
    insertParty(party)
    if (aliases.isNotEmpty()) {
      insertAliases(aliases)
    }
  }

  @Transaction
  suspend fun updatePartyWithAliases(
    partyId: String,
    name: String,
    phone: String?,
    photoFileId: String?,
    photoUrl: String?,
    aliases: List<PartyAliasEntity>,
  ) {
    updatePartyDetails(partyId, name, phone, photoFileId, photoUrl)
    deleteAliasesForParty(partyId)
    if (aliases.isNotEmpty()) {
      insertAliases(aliases)
    }
  }
}
