package khatavaani.data.local.db

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.PartyType
import khatavaani.core.model.TransactionDirection

@Entity(
  tableName = "transactions",
  foreignKeys = [
    ForeignKey(
      entity = PartyEntity::class,
      parentColumns = ["id"],
      childColumns = ["partyId"],
      onDelete = ForeignKey.CASCADE,
    ),
  ],
  indices = [
    Index(value = ["partyId", "createdAtMillis"]),
    Index(value = ["partyType", "createdAtMillis"]),
    Index(value = ["idempotencyKey"], unique = true),
  ],
)
data class TransactionEntity(
  @PrimaryKey val id: String,
  val partyId: String,
  val partyType: String,
  val direction: String,
  val amountPaise: Long,
  val balanceAfterPaise: Long,
  val note: String? = null,
  val audioFileId: String? = null,
  val idempotencyKey: String,
  val createdAtMillis: Long,
) {
  fun toDomain(partyName: String = "", partyPhotoUrl: String? = null): LedgerTransaction =
    LedgerTransaction(
      id = id,
      partyId = partyId,
      partyType = PartyType.valueOf(partyType),
      partyName = partyName,
      partyPhotoUrl = partyPhotoUrl,
      direction = TransactionDirection.valueOf(direction),
      amountPaise = amountPaise,
      balanceAfterPaise = balanceAfterPaise,
      note = note,
      audioFileId = audioFileId,
      createdAtMillis = createdAtMillis,
    )
}

data class TransactionWithParty(
  @Embedded val transaction: TransactionEntity,
  @Relation(
    parentColumn = "partyId",
    entityColumn = "id",
  )
  val party: PartyEntity?,
) {
  fun toDomain(): LedgerTransaction = transaction.toDomain(
    partyName = party?.name.orEmpty(),
    partyPhotoUrl = party?.photoUrl,
  )
}
