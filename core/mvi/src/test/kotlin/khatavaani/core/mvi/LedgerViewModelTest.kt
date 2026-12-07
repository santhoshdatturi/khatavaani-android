package khatavaani.core.mvi

import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.PartyFuzzyMatcher
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.model.SavedPhoto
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
class LedgerViewModelTest {

  private val dispatcher = StandardTestDispatcher()

  @Before
  fun setup() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  private class FakeCustomerRepo : CustomerRepository {
    private val parties = MutableStateFlow<List<Party>>(emptyList())

    override fun observeCustomers(query: String): Flow<List<Party>> =
      parties.map { list -> list.filter { PartyFuzzyMatcher.matchesQuery(it, query) } }

    override suspend fun refreshCustomers(): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun createCustomer(input: NewPartyInput): AppResult<Party> {
      val created = Party(
        id = "c-${parties.value.size + 1}",
        type = PartyType.CUSTOMER,
        name = input.name,
        phone = input.phone,
        aliases = input.aliases,
      )
      parties.value = parties.value + created
      return AppResult.Success(created)
    }

    override suspend fun updateCustomer(customerId: String, input: NewPartyInput): AppResult<Party> =
      AppResult.Failure(AppError.Unknown)

    override suspend fun addAlias(customerId: String, alias: String): AppResult<Party> {
      var updated: Party? = null
      parties.value = parties.value.map { party ->
        if (party.id == customerId) {
          party.copy(aliases = (party.aliases + alias).distinct()).also { updated = it }
        } else {
          party
        }
      }
      return updated?.let { AppResult.Success(it) } ?: AppResult.Failure(AppError.Unknown)
    }
  }

  private class FakeSupplierRepo : SupplierRepository {
    private val parties = MutableStateFlow<List<Party>>(emptyList())

    override fun observeSuppliers(query: String): Flow<List<Party>> =
      parties.map { list -> list.filter { PartyFuzzyMatcher.matchesQuery(it, query) } }

    override suspend fun refreshSuppliers(): AppResult<Unit> = AppResult.Success(Unit)

    override suspend fun createSupplier(input: NewPartyInput): AppResult<Party> =
      AppResult.Failure(AppError.Unknown)

    override suspend fun updateSupplier(supplierId: String, input: NewPartyInput): AppResult<Party> =
      AppResult.Failure(AppError.Unknown)

    override suspend fun addAlias(supplierId: String, alias: String): AppResult<Party> =
      AppResult.Failure(AppError.Unknown)
  }

  private class FakeMediaRepo : MediaRepository {
    override suspend fun savePartyPhoto(
      bytes: ByteArray,
      filename: String,
      mimeType: String,
    ): AppResult<SavedPhoto> = AppResult.Success(SavedPhoto("file-1", "file:///tmp/photo.jpg"))

    override suspend fun resolvePhotoUrl(fileId: String): AppResult<String> =
      AppResult.Success("file:///tmp/photo.jpg")

    override suspend fun saveAudioNote(
      bytes: ByteArray,
      filename: String,
      mimeType: String,
    ): AppResult<SavedPhoto> = AppResult.Success(SavedPhoto("audio-1", "file:///tmp/audio.m4a"))

    override suspend fun resolveAudioUrl(fileId: String): AppResult<String> =
      AppResult.Success("file:///tmp/audio.m4a")
  }

  @Test
  fun `creating party, searching, and adding alias updates state`() = runTest {
    val vm = LedgerViewModel(FakeCustomerRepo(), FakeSupplierRepo(), FakeMediaRepo())
    advanceUntilIdle()

    vm.onIntent(LedgerIntent.CreateParty("Ramesh Kirana", "9876543210", "Ramu, Anna"))
    advanceUntilIdle()

    assertEquals(1, vm.state.value.parties.size)
    assertEquals("Customer added", vm.state.value.toastMessage)

    vm.onIntent(LedgerIntent.UpdateSearchQuery("Ramu"))
    advanceUntilIdle()
    assertEquals(1, vm.state.value.parties.size)

    vm.onIntent(LedgerIntent.AddAlias(vm.state.value.parties.first().id, "Kirana Bhai"))
    advanceUntilIdle()
    assertEquals(3, vm.state.value.parties.first().aliases.size)
    assertEquals("Alias added", vm.state.value.toastMessage)

    vm.onIntent(LedgerIntent.SelectPartyType(PartyType.SUPPLIER))
    advanceUntilIdle()
    assertEquals(0, vm.state.value.parties.size)
  }
}
