package khatavaani.data.local

import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.PartyType
import khatavaani.data.local.db.PartyAliasEntity
import khatavaani.data.local.db.PartyDao
import khatavaani.data.local.db.PartyEntity
import khatavaani.data.local.db.PartyWithAliases
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalLedgerRepositoryTest {

  private class FakePartyDao : PartyDao {
    private val rows = MutableStateFlow<List<PartyWithAliases>>(emptyList())

    override fun observePartiesWithAliases(type: String): Flow<List<PartyWithAliases>> =
      rows.map { list -> list.filter { it.party.type == type && !it.party.isArchived } }

    override suspend fun getPartyWithAliases(partyId: String): PartyWithAliases? =
      rows.value.firstOrNull { it.party.id == partyId }

    override fun observePartyWithAliases(partyId: String): Flow<PartyWithAliases?> =
      rows.map { list -> list.firstOrNull { it.party.id == partyId } }

    override suspend fun updateBalance(partyId: String, balancePaise: Long, lastTxnAtMillis: Long) {
      rows.value = rows.value.map { item ->
        if (item.party.id == partyId) {
          item.copy(party = item.party.copy(outstandingBalancePaise = balancePaise, lastTxnAtMillis = lastTxnAtMillis))
        } else {
          item
        }
      }
    }

    override suspend fun insertParty(party: PartyEntity) {
      rows.value = rows.value + PartyWithAliases(party, emptyList())
    }

    override suspend fun insertAliases(aliases: List<PartyAliasEntity>) {
      val targetId = aliases.firstOrNull()?.partyId ?: return
      rows.value = rows.value.map { item ->
        if (item.party.id == targetId) {
          val existing = item.aliases.map { it.normalizedAlias }.toSet()
          val newOnes = aliases.filter { it.normalizedAlias !in existing }
          item.copy(aliases = item.aliases + newOnes)
        } else {
          item
        }
      }
    }

    override suspend fun createPartyWithAliases(party: PartyEntity, aliases: List<PartyAliasEntity>) {
      rows.value = rows.value + PartyWithAliases(party, aliases)
    }

    override suspend fun updatePartyDetails(
      partyId: String,
      name: String,
      phone: String?,
      photoFileId: String?,
      photoUrl: String?,
    ) {
      rows.value = rows.value.map { item ->
        if (item.party.id == partyId) {
          item.copy(
            party = item.party.copy(
              name = name,
              phone = phone,
              photoFileId = photoFileId,
              photoUrl = photoUrl,
            ),
          )
        } else {
          item
        }
      }
    }

    override suspend fun deleteAliasesForParty(partyId: String) {
      rows.value = rows.value.map { item ->
        if (item.party.id == partyId) item.copy(aliases = emptyList()) else item
      }
    }
  }

  @Test
  fun `createParty, fuzzy search, and addAlias work end to end`() = runTest {
    val store = LocalPartyStore(FakePartyDao())
    val customers = LocalCustomerRepository(store)
    val suppliers = LocalSupplierRepository(store)

    val created = customers.createCustomer(
      NewPartyInput(
        type = PartyType.CUSTOMER,
        name = "  Lakshmi   Stores ",
        phone = "9876543210",
        aliases = listOf("Lakshmi Akka", "lakshmi akka"),
      ),
    )
    assertTrue(created is AppResult.Success)
    val party = (created as AppResult.Success).data
    assertEquals("Lakshmi Stores", party.name)
    assertEquals(listOf("Lakshmi Akka"), party.aliases)

    val byAlias = customers.observeCustomers("Akka").first()
    assertEquals(1, byAlias.size)
    assertEquals(0, suppliers.observeSuppliers("Akka").first().size)

    val added = customers.addAlias(party.id, "Corner Shop")
    assertTrue(added is AppResult.Success)
    assertEquals(listOf("Lakshmi Akka", "Corner Shop"), (added as AppResult.Success).data.aliases)
  }
}
