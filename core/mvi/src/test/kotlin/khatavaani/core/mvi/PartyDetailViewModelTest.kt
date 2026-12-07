package khatavaani.core.mvi

import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.NewPartyInput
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
class PartyDetailViewModelTest {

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
    val partyFlow = MutableStateFlow<Party?>(
      Party(id = "c-1", type = PartyType.CUSTOMER, name = "Ramesh"),
    )
    val txnsFlow = MutableStateFlow<List<LedgerTransaction>>(emptyList())

    override fun observeParty(partyId: String, partyType: PartyType): Flow<Party?> = partyFlow

    override fun observePartyTransactions(partyId: String, partyType: PartyType): Flow<List<LedgerTransaction>> =
      txnsFlow

    override fun observeHistory(partyType: PartyType?): Flow<List<LedgerTransaction>> = txnsFlow

    override suspend fun refreshPartyTransactions(partyId: String, partyType: PartyType): AppResult<Unit> =
      AppResult.Success(Unit)

    override suspend fun refreshHistory(partyType: PartyType?): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun addTransaction(input: NewTransactionInput): AppResult<LedgerTransaction> {
      val delta = if (input.direction.isCreditIncrease) input.amountPaise else -input.amountPaise
      val current = partyFlow.value?.outstandingBalancePaise ?: 0L
      val nextBalance = current + delta
      partyFlow.value = partyFlow.value?.copy(outstandingBalancePaise = nextBalance)
      val tx = LedgerTransaction(
        id = "tx-${txnsFlow.value.size + 1}",
        partyId = input.partyId,
        partyType = input.partyType,
        direction = input.direction,
        amountPaise = input.amountPaise,
        balanceAfterPaise = nextBalance,
        note = input.note,
        createdAtMillis = 1000L,
      )
      txnsFlow.value = listOf(tx) + txnsFlow.value
      return AppResult.Success(tx)
    }
  }

  private class FakeCustomerRepo(
    private val txRepo: FakeTransactionRepo,
  ) : CustomerRepository {
    override fun observeCustomers(query: String): Flow<List<Party>> = MutableStateFlow(emptyList())
    override suspend fun refreshCustomers(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun createCustomer(input: NewPartyInput): AppResult<Party> = error("unused")
    override suspend fun updateCustomer(customerId: String, input: NewPartyInput): AppResult<Party> {
      val updated = txRepo.partyFlow.value?.copy(
        name = input.name,
        phone = input.phone,
        aliases = input.aliases,
        photoFileId = input.photoFileId,
        photoUrl = input.photoUrl,
      ) ?: return AppResult.Failure(AppError.Unknown)
      txRepo.partyFlow.value = updated
      return AppResult.Success(updated)
    }
    override suspend fun addAlias(customerId: String, alias: String): AppResult<Party> =
      AppResult.Success(Party(id = customerId, type = PartyType.CUSTOMER, name = "Ramesh", aliases = listOf(alias)))
  }

  private class FakeSupplierRepo : SupplierRepository {
    override fun observeSuppliers(query: String): Flow<List<Party>> = MutableStateFlow(emptyList())
    override suspend fun refreshSuppliers(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun createSupplier(input: NewPartyInput): AppResult<Party> = error("unused")
    override suspend fun updateSupplier(supplierId: String, input: NewPartyInput): AppResult<Party> = error("unused")
    override suspend fun addAlias(supplierId: String, alias: String): AppResult<Party> = error("unused")
  }

  private class FakeMediaRepo : MediaRepository {
    override suspend fun savePartyPhoto(bytes: ByteArray, filename: String, mimeType: String): AppResult<SavedPhoto> =
      AppResult.Success(SavedPhoto(fileId = "file-1", previewUrl = "https://example.com/photo.jpg"))
    override suspend fun resolvePhotoUrl(fileId: String): AppResult<String> =
      AppResult.Success("https://example.com/photo.jpg")
    override suspend fun saveAudioNote(bytes: ByteArray, filename: String, mimeType: String): AppResult<SavedPhoto> =
      AppResult.Success(SavedPhoto(fileId = "audio-1", previewUrl = "https://example.com/audio.m4a"))
    override suspend fun resolveAudioUrl(fileId: String): AppResult<String> =
      AppResult.Success("https://example.com/audio.m4a")
  }

  @Test
  fun `validates amount, adds transaction, and updates party details`() = runTest(dispatcher) {
    val txRepo = FakeTransactionRepo()
    val vm = PartyDetailViewModel(txRepo, FakeCustomerRepo(txRepo), FakeSupplierRepo(), FakeMediaRepo())
    vm.onIntent(PartyDetailIntent.Load("c-1", PartyType.CUSTOMER))
    advanceUntilIdle()

    vm.onIntent(PartyDetailIntent.AddTransaction(TransactionDirection.CREDIT_GIVEN, "abc", "note"))
    advanceUntilIdle()
    assertEquals(AppError.Validation("amount"), vm.state.value.error)

    vm.onIntent(PartyDetailIntent.DismissError)
    vm.onIntent(PartyDetailIntent.AddTransaction(TransactionDirection.CREDIT_GIVEN, "150.50", "Oil"))
    advanceUntilIdle()

    assertEquals(15050L, vm.state.value.party?.outstandingBalancePaise)
    assertEquals(1, vm.state.value.transactions.size)
    assertEquals("Credit recorded", vm.state.value.toastMessage)

    vm.onIntent(PartyDetailIntent.UpdateParty("Ramesh Stores", "9998887776", "Temple Ramesh, Anna"))
    advanceUntilIdle()
    assertEquals("Ramesh Stores", vm.state.value.party?.name)
    assertEquals("9998887776", vm.state.value.party?.phone)
    assertEquals(listOf("Temple Ramesh", "Anna"), vm.state.value.party?.aliases)
    assertEquals("Details updated", vm.state.value.toastMessage)
  }
}
