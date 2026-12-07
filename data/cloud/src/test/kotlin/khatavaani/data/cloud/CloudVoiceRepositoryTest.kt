package khatavaani.data.cloud

import java.io.IOException
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.PartyType
import khatavaani.core.model.ResolutionStatus
import khatavaani.core.model.TransactionDirection
import khatavaani.core.model.VoiceAction
import khatavaani.data.cloud.api.CustomerResolutionDto
import khatavaani.data.cloud.api.PartyDto
import khatavaani.data.cloud.api.VoiceApi
import khatavaani.data.cloud.api.VoicePartyDetailsDto
import khatavaani.data.cloud.api.VoicePartyExtractionDto
import khatavaani.data.cloud.api.VoiceResponseDto
import khatavaani.data.cloud.api.VoiceSingleExtractionDto
import khatavaani.data.cloud.api.VoiceTransactionDto
import kotlinx.coroutines.test.runTest
import okhttp3.MultipartBody
import okhttp3.RequestBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CloudVoiceRepositoryTest {

  private class FakeVoiceApi : VoiceApi {
    var failure: Throwable? = null

    override suspend fun extractVoice(audio: MultipartBody.Part): VoiceResponseDto {
      failure?.let { throw it }
      return VoiceResponseDto(
        action = "customer_transaction",
        partyQuery = "Ramesh",
        customerTransaction = VoiceTransactionDto(type = "credit_given", amount = "250.50"),
        customerResolution = CustomerResolutionDto(
          status = "matched",
          customer = PartyDto(id = "c-1", name = "Ramesh Kumar"),
        ),
      )
    }

    override suspend fun extractCustomerVoice(customerId: String, audio: MultipartBody.Part): VoiceSingleExtractionDto {
      failure?.let { throw it }
      return VoiceSingleExtractionDto(
        action = "customer_transaction",
        transaction = VoiceTransactionDto(type = "payment_received", amount = "100.00"),
      )
    }

    override suspend fun extractSupplierVoice(supplierId: String, audio: MultipartBody.Part): VoiceSingleExtractionDto =
      error("unused")

    override suspend fun extractPartyVoice(
      partyKind: String,
      audio: MultipartBody.Part,
      currentName: RequestBody?,
      currentPhone: RequestBody?,
      currentAliases: RequestBody?,
    ): VoicePartyExtractionDto = VoicePartyExtractionDto(
      action = "create_party",
      partyDetails = VoicePartyDetailsDto(name = "Ramesh", phone = "9876543210"),
    )
  }

  @Test
  fun `parses global and customer voice responses and maps network errors`() = runTest {
    val api = FakeVoiceApi()
    val repo = CloudVoiceRepository(api)

    assertEquals(
      AppResult.Failure(AppError.Validation("audio")),
      repo.parseGlobalVoice(ByteArray(0), "audio/mp4", "en"),
    )

    val global = repo.parseGlobalVoice(byteArrayOf(1, 2, 3), "audio/mp4", "en")
    assertTrue(global is AppResult.Success)
    val parsed = (global as AppResult.Success).data
    assertEquals(VoiceAction.CUSTOMER_TRANSACTION, parsed.action)
    assertEquals(ResolutionStatus.MATCHED, parsed.partyResolution?.status)
    assertEquals(25050L, parsed.transaction?.amountPaise)
    assertEquals(TransactionDirection.CREDIT_GIVEN, parsed.transaction?.direction)

    val single = repo.parsePartyVoice(byteArrayOf(1, 2, 3), "audio/mp4", "c-1", PartyType.CUSTOMER, "en")
    assertTrue(single is AppResult.Success)
    assertEquals(TransactionDirection.PAYMENT_RECEIVED, (single as AppResult.Success).data.transaction?.direction)

    api.failure = IOException("offline")
    assertEquals(
      AppResult.Failure(AppError.NetworkUnavailable),
      repo.parseGlobalVoice(byteArrayOf(1, 2, 3), "audio/mp4", "en"),
    )
  }
}
