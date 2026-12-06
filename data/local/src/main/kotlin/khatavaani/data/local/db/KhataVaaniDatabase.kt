package khatavaani.data.local.db

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
  entities = [
    PartyEntity::class,
    PartyAliasEntity::class,
  ],
  version = 2,
  exportSchema = false,
)
abstract class KhataVaaniDatabase : RoomDatabase() {
  abstract fun partyDao(): PartyDao
}
