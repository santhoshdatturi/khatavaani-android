package khatavaani.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType

@Entity(
  tableName = "parties",
  indices = [
    Index(value = ["type", "isArchived"]),
    Index(value = ["name"]),
  ],
)
data class PartyEntity(
  @PrimaryKey val id: String,
  val type: String,
  val name: String,
  val phone: String? = null,
  val photoFileId: String? = null,
  val photoUrl: String? = null,
  val outstandingBalancePaise: Long = 0L,
  val isArchived: Boolean = false,
  val lastTxnAtMillis: Long = 0L,
  val createdAtMillis: Long = 0L,
)

@Entity(
  tableName = "party_aliases",
  foreignKeys = [
    ForeignKey(
      entity = PartyEntity::class,
      parentColumns = ["id"],
      childColumns = ["partyId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["partyId"]),
    Index(value = ["partyId", "normalizedAlias"], unique = true),
  ],
)
data class PartyAliasEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0L,
  val partyId: String,
  val alias: String,
  val normalizedAlias: String,
)

data class PartyWithAliases(
  @Embedded val party: PartyEntity,
  @Relation(
    parentColumn = "id",
    entityColumn = "partyId",
  )
  val aliases: List<PartyAliasEntity>,
) {
  fun toDomain(): Party = Party(
    id = party.id,
    type = PartyType.valueOf(party.type),
    name = party.name,
    phone = party.phone,
    aliases = aliases.map { it.alias },
    photoFileId = party.photoFileId,
    photoUrl = party.photoUrl,
    outstandingBalancePaise = party.outstandingBalancePaise,
    isArchived = party.isArchived,
    lastTxnAtMillis = party.lastTxnAtMillis,
  )
}
