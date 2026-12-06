package khatavaani.data.local

import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.PartyType
import khatavaani.core.model.TransactionDirection
import khatavaani.data.local.db.PartyAliasEntity
import khatavaani.data.local.db.PartyDao
import khatavaani.data.local.db.PartyEntity
import khatavaani.data.local.db.PartyWithAliases
import khatavaani.data.local.db.TransactionDao
import khatavaani.data.local.db.TransactionEntity
import khatavaani.data.local.db.TransactionWithParty
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalTransactionRepositoryTest {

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
          item.copy(
            party = item.party.copy(
              outstandingBalancePaise = balancePaise,
              lastTxnAtMillis = lastTxnAtMillis,
            ),
          )
        } else {
          item
        }
      }
    }

    override suspend fun insertParty(party: PartyEntity) {
      rows.value = rows.value + PartyWithAliases(party, emptyList())
    }

    override suspend fun insertAliases(aliases: List<PartyAliasEntity>) = Unit

    override suspend fun createPartyWithAliases(party: PartyEntity, aliases: List<PartyAliasEntity>) {
      rows.value = rows.value + PartyWithAliases(party, aliases)
    }

    override suspend fun updatePartyDetails(
      partyId: String,
      name: String,
      phone: String?,
      photoFileId: String?,
      photoUrl: String?,
    ) = Unit

    override suspend fun deleteAliasesForParty(partyId: String) = Unit
  }

  private class FakeTransactionDao(
    private val partyDao: FakePartyDao,
  ) : TransactionDao {
    private val rows = MutableStateFlow<List<TransactionEntity>>(emptyList())

    override fun observePartyTransactions(partyId: String): Flow<List<TransactionEntity>> =
      rows.map { list -> list.filter { it.partyId == partyId }.sortedByDescending { it.createdAtMillis } }

    override fun observeHistory(partyType: String?, limit: Int): Flow<List<TransactionWithParty>> =
      rows.map { list ->
        list
          .filter { partyType == null || it.partyType == partyType }
          .sortedByDescending { it.createdAtMillis }
          .take(limit)
          .mapNotNull { entity ->
            val party = partyDao.getPartyWithAliases(entity.partyId)?.party ?: return@mapNotNull null
            TransactionWithParty(transaction = entity, party = party)
          }
      }

    override suspend fun findByIdempotencyKey(idempotencyKey: String): TransactionEntity? =
      rows.value.firstOrNull { it.idempotencyKey == idempotencyKey }

    override suspend fun insert(entity: TransactionEntity) {
      rows.value = listOf(entity) + rows.value
    }
  }

  @Test
  fun `addTransaction updates balance atomically and deduplicates by idempotency key`() = runTest {
    val partyDao = FakePartyDao()
    val txDao = FakeTransactionDao(partyDao)
    partyDao.insertParty(
      PartyEntity(
        id = "c-1",
        type = "CUSTOMER",
        name = "Ramesh Kumar",
        phone = "9876543210",
        photoUrl = null,
        outstandingBalancePaise = 0L,
        isArchived = false,
        createdAtMillis = 1000L,
        lastTxnAtMillis = 0L,
      ),
    )

    val repo = LocalTransactionRepository(partyDao, txDao)

    val invalid = repo.addTransaction(
      NewTransactionInput(
        partyId = "c-1",
        partyType = PartyType.CUSTOMER,
        direction = TransactionDirection.CREDIT_GIVEN,
        amountPaise = 0L,
        idempotencyKey = "k-invalid",
      ),
    )
    assertEquals(AppResult.Failure(AppError.Validation("amount")), invalid)

    val credit = repo.addTransaction(
      NewTransactionInput(
        partyId = "c-1",
        partyType = PartyType.CUSTOMER,
        direction = TransactionDirection.CREDIT_GIVEN,
        amountPaise = 50000L,
        note = "Rice bag",
        idempotencyKey = "k-1",
      ),
    )
    assertTrue(credit is AppResult.Success)
    assertEquals(50000L, (credit as AppResult.Success).data.balanceAfterPaise)

    val duplicate = repo.addTransaction(
      NewTransactionInput(
        partyId = "c-1",
        partyType = PartyType.CUSTOMER,
        direction = TransactionDirection.CREDIT_GIVEN,
        amountPaise = 50000L,
        note = "Rice bag",
        idempotencyKey = "k-1",
      ),
    )
    assertTrue(duplicate is AppResult.Success)
    assertEquals(credit.data.id, (duplicate as AppResult.Success).data.id)

    val payment = repo.addTransaction(
      NewTransactionInput(
        partyId = "c-1",
        partyType = PartyType.CUSTOMER,
        direction = TransactionDirection.PAYMENT_RECEIVED,
        amountPaise = 20000L,
        note = "Cash",
        idempotencyKey = "k-2",
      ),
    )
    assertTrue(payment is AppResult.Success)
    assertEquals(30000L, (payment as AppResult.Success).data.balanceAfterPaise)

    val party = repo.observeParty("c-1", PartyType.CUSTOMER).first()
    assertEquals(30000L, party?.outstandingBalancePaise)

    val txns = repo.observePartyTransactions("c-1", PartyType.CUSTOMER).first()
    assertEquals(2, txns.size)

    val history = repo.observeHistory(null).first()
    assertEquals(2, history.size)
    assertEquals("Ramesh Kumar", history.first().partyName)
  }
}
