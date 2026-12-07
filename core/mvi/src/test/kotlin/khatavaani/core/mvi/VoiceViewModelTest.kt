package khatavaani.core.mvi

import khatavaani.core.domain.CustomerRepository
import khatavaani.core.domain.MediaRepository
import khatavaani.core.domain.SettingsRepository
import khatavaani.core.domain.SupplierRepository
import khatavaani.core.domain.TransactionRepository
import khatavaani.core.domain.VoiceRepository
import khatavaani.core.model.AppResult
import khatavaani.core.model.LedgerTransaction
import khatavaani.core.model.NewPartyInput
import khatavaani.core.model.NewTransactionInput
import khatavaani.core.model.Party
import khatavaani.core.model.PartyResolution
import khatavaani.core.model.PartyType
import khatavaani.core.model.ResolutionStatus
import khatavaani.core.model.SavedPhoto
import khatavaani.core.model.ShopPreferences
import khatavaani.core.model.ShopPreferencesUpdate
import khatavaani.core.model.TransactionDirection
import khatavaani.core.model.VoiceAction
import khatavaani.core.model.VoiceParseResult
import khatavaani.core.model.VoicePartyDetailsDraft
import khatavaani.core.model.VoiceTransactionDraft
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class VoiceViewModelTest {

  private val dispatcher = StandardTestDispatcher()

  @Before
  fun setup() {
    Dispatchers.setMain(dispatcher)
  }

  @After
  fun tearDown() {
    Dispatchers.resetMain()
  }

  private class FakeVoiceRepo : VoiceRepository {
    override suspend fun parseGlobalVoice(
      audioBytes: ByteArray,
      mimeType: String,
      languageCode: String,
    ): AppResult<VoiceParseResult> = AppResult.Success(
      VoiceParseResult(
        action = VoiceAction.CUSTOMER_TRANSACTION,
        partyQuery = "Ramesh",
        partyType = PartyType.CUSTOMER,
        transaction = VoiceTransactionDraft(TransactionDirection.CREDIT_GIVEN, 35000L),
        partyResolution = PartyResolution(
          status = ResolutionStatus.MATCHED,
          party = Party(id = "c-1", type = PartyType.CUSTOMER, name = "Ramesh"),
        ),
      ),
    )

    override suspend fun parsePartyVoice(
      audioBytes: ByteArray,
      mimeType: String,
      partyId: String,
      partyType: PartyType,
      languageCode: String,
    ): AppResult<VoiceParseResult> = error("unused")

    override suspend fun parsePartyFormVoice(
      audioBytes: ByteArray,
      mimeType: String,
      partyType: PartyType,
      currentName: String?,
      currentPhone: String?,
      currentAliases: String?,
      languageCode: String,
    ): AppResult<VoicePartyDetailsDraft> = error("unused")
  }

  private class FakeMediaRepo : MediaRepository {
    override suspend fun savePartyPhoto(bytes: ByteArray, filename: String, mimeType: String): AppResult<SavedPhoto> =
      error("unused")
    override suspend fun resolvePhotoUrl(fileId: String): AppResult<String> = error("unused")
    override suspend fun saveAudioNote(bytes: ByteArray, filename: String, mimeType: String): AppResult<SavedPhoto> =
      AppResult.Success(SavedPhoto("audio-file-99", "file:///audio-file-99.m4a"))
    override suspend fun resolveAudioUrl(fileId: String): AppResult<String> =
      AppResult.Success("file:///$fileId.m4a")
  }

  private class FakeTransactionRepo : TransactionRepository {
    var lastSavedInput: NewTransactionInput? = null

    override fun observeParty(partyId: String, partyType: PartyType): Flow<Party?> = MutableStateFlow(null)
    override fun observePartyTransactions(partyId: String, partyType: PartyType): Flow<List<LedgerTransaction>> =
      MutableStateFlow(emptyList())
    override fun observeHistory(partyType: PartyType?): Flow<List<LedgerTransaction>> = MutableStateFlow(emptyList())
    override suspend fun refreshPartyTransactions(partyId: String, partyType: PartyType): AppResult<Unit> =
      AppResult.Success(Unit)
    override suspend fun refreshHistory(partyType: PartyType?): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun addTransaction(input: NewTransactionInput): AppResult<LedgerTransaction> {
      lastSavedInput = input
      return AppResult.Success(
        LedgerTransaction(
          id = "tx-1",
          partyId = input.partyId,
          partyType = input.partyType,
          direction = input.direction,
          amountPaise = input.amountPaise,
          audioFileId = input.audioFileId,
          createdAtMillis = 1000L,
        ),
      )
    }
  }

  private class FakeCustomerRepo : CustomerRepository {
    override fun observeCustomers(query: String): Flow<List<Party>> = MutableStateFlow(emptyList())
    override suspend fun refreshCustomers(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun createCustomer(input: NewPartyInput): AppResult<Party> = error("unused")
    override suspend fun updateCustomer(customerId: String, input: NewPartyInput): AppResult<Party> = error("unused")
    override suspend fun addAlias(customerId: String, alias: String): AppResult<Party> = error("unused")
  }

  private class FakeSupplierRepo : SupplierRepository {
    override fun observeSuppliers(query: String): Flow<List<Party>> = MutableStateFlow(emptyList())
    override suspend fun refreshSuppliers(): AppResult<Unit> = AppResult.Success(Unit)
    override suspend fun createSupplier(input: NewPartyInput): AppResult<Party> = error("unused")
    override suspend fun updateSupplier(supplierId: String, input: NewPartyInput): AppResult<Party> = error("unused")
    override suspend fun addAlias(supplierId: String, alias: String): AppResult<Party> = error("unused")
  }

  private class FakeSettingsRepo : SettingsRepository {
    override fun observePreferences(): Flow<ShopPreferences> = MutableStateFlow(ShopPreferences())
    override suspend fun updatePreferences(update: ShopPreferencesUpdate): AppResult<ShopPreferences> =
      AppResult.Success(ShopPreferences())
    override suspend fun refreshPreferences(): AppResult<ShopPreferences> = AppResult.Success(ShopPreferences())
    override suspend fun clearAll(): AppResult<Unit> = AppResult.Success(Unit)
  }

  @Test
  fun `submitting audio populates review and confirming saves audioFileId with transaction`() = runTest(dispatcher) {
    val txRepo = FakeTransactionRepo()
    val vm = VoiceViewModel(
      FakeVoiceRepo(),
      FakeMediaRepo(),
      txRepo,
      FakeCustomerRepo(),
      FakeSupplierRepo(),
      FakeSettingsRepo(),
    )

    vm.onIntent(VoiceIntent.SubmitAudio(byteArrayOf(10, 20, 30), "audio/mp4", 3))
    advanceUntilIdle()
    assertNotNull(vm.state.value.parseResult)

    vm.onIntent(
      VoiceIntent.ConfirmSingleTransaction(
        partyId = "c-1",
        partyType = PartyType.CUSTOMER,
        direction = TransactionDirection.CREDIT_GIVEN,
        rawAmount = "350",
        note = "Rice",
      ),
    )
    advanceUntilIdle()

    assertNull(vm.state.value.parseResult)
    assertEquals("audio-file-99", txRepo.lastSavedInput?.audioFileId)
    assertEquals(35000L, txRepo.lastSavedInput?.amountPaise)
    assertEquals("Credit recorded", vm.state.value.toastMessage)
  }
}
