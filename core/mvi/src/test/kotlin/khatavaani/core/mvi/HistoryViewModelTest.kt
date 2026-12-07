package khatavaani.core.mvi

import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.model.SavedPhoto
import khatavaani.core.model.TransactionDirection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HistoryViewModelTest {

  private val dispatcher = StandardTestDispatcher()

  @Before
  fun setup() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  private class FakeTransactionRepo : TransactionRepository {
    private val items = MutableStateFlow(
      listOf(
        LedgerTransaction(
          id = "1",
          partyId = "c-1",
          partyType = PartyType.CUSTOMER,
          partyName = "Ramesh",
          direction = TransactionDirection.CREDIT_GIVEN,
          amountPaise = 10000L,
          createdAtMillis = 2000L,
        ),
        LedgerTransaction(
          id = "2",
          partyId = "s-1",
          partyType = PartyType.SUPPLIER,
          partyName = "Metro Wholesale",
          direction = TransactionDirection.PAYMENT_MADE,
          amountPaise = 25000L,
          createdAtMillis = 1000L,
        ),
      ),
    )

    override fun observeParty(partyId: String, partyType: PartyType): Flow<Party?> = MutableStateFlow(null)
    override fun observePartyTransactions(partyId: String, partyType: PartyType): Flow<List<LedgerTransaction>> =
      MutableStateFlow(emptyList())
    override fun observeHistory(partyType: PartyType?): Flow<List<LedgerTransaction>> =
      items.map { list -> if (partyType == null) list else list.filter { it.partyType == partyType } }
    override suspend fun refreshPartyTransactions(partyId: String, partyType: PartyType): AppResult<Unit> =
      AppResult.Success(Unit)
    override suspend fun refreshHistory(partyType: PartyType?): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun addTransaction(input: NewTransactionInput): AppResult<LedgerTransaction> = error("unused")
  }

  private class FakeMediaRepo : MediaRepository {
    override suspend fun savePartyPhoto(bytes: ByteArray, filename: String, mimeType: String): AppResult<SavedPhoto> =
      error("unused")
    override suspend fun resolvePhotoUrl(fileId: String): AppResult<String> = error("unused")
    override suspend fun saveAudioNote(bytes: ByteArray, filename: String, mimeType: String): AppResult<SavedPhoto> =
      error("unused")
    override suspend fun resolveAudioUrl(fileId: String): AppResult<String> =
      AppResult.Success("https://example.com/$fileId.m4a")
  }

  @Test
  fun `filters history between all, customers, and suppliers`() = runTest(dispatcher) {
    val vm = HistoryViewModel(FakeTransactionRepo(), FakeMediaRepo())
    advanceUntilIdle()
    assertEquals(2, vm.state.value.transactions.size)

    vm.onIntent(HistoryIntent.SelectFilter(PartyType.SUPPLIER))
    advanceUntilIdle()
    assertEquals(1, vm.state.value.transactions.size)
    assertEquals("Metro Wholesale", vm.state.value.transactions.first().partyName)

    vm.onIntent(HistoryIntent.SelectFilter(PartyType.CUSTOMER))
    advanceUntilIdle()
    assertEquals(1, vm.state.value.transactions.size)
    assertEquals("Ramesh", vm.state.value.transactions.first().partyName)
  }
}
