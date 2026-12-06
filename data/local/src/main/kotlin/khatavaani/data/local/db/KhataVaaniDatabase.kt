package khatavaani.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
  entities = [
    PartyEntity::class,
    PartyAliasEntity::class,
    TransactionEntity::class,
  ],
  version = 3,
  exportSchema = false,
)
abstract class KhataVaaniDatabase : RoomDatabase() {
  abstract fun partyDao(): PartyDao
  abstract fun transactionDao(): TransactionDao
}
