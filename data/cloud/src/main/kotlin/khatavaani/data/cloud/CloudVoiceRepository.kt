package khatavaani.data.cloud

import java.io.IOException
import java.net.SocketTimeoutException
import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.VoiceRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.PartyType
import khatavaani.core.model.VoiceParseResult
import khatavaani.core.model.VoicePartyDetailsDraft
import khatavaani.data.cloud.api.VoiceApi
import kotlinx.serialization.SerializationException
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

@Singleton
class CloudVoiceRepository @Inject constructor(
  private val api: VoiceApi,
) : VoiceRepository {

  override suspend fun parseGlobalVoice(
    audioBytes: ByteArray,
    mimeType: String,
    languageCode: String,
  ): AppResult<VoiceParseResult> {
    if (audioBytes.isEmpty()) return AppResult.Failure(AppError.Validation("audio"))
    return try {
      val part = audioPart(audioBytes, mimeType)
      AppResult.Success(api.extractVoice(part).toDomain())
    } catch (e: HttpException) {
      AppResult.Failure(mapVoiceHttpError(e))
    } catch (e: SocketTimeoutException) {
      AppResult.Failure(AppError.RequestTimeout)
    } catch (e: IOException) {
      AppResult.Failure(AppError.NetworkUnavailable)
    } catch (e: SerializationException) {
      AppResult.Failure(AppError.InvalidResponse)
    } catch (e: Exception) {
      AppResult.Failure(AppError.Unknown)
    }
  }

  override suspend fun parsePartyVoice(
    audioBytes: ByteArray,
    mimeType: String,
    partyId: String,
    partyType: PartyType,
    languageCode: String,
  ): AppResult<VoiceParseResult> {
    if (audioBytes.isEmpty()) return AppResult.Failure(AppError.Validation("audio"))
    return try {
      val part = audioPart(audioBytes, mimeType)
      val dto = when (partyType) {
        PartyType.CUSTOMER -> api.extractCustomerVoice(partyId, part)
        PartyType.SUPPLIER -> api.extractSupplierVoice(partyId, part)
      }
      AppResult.Success(dto.toDomain(partyType))
    } catch (e: HttpException) {
      AppResult.Failure(mapVoiceHttpError(e))
    } catch (e: SocketTimeoutException) {
      AppResult.Failure(AppError.RequestTimeout)
    } catch (e: IOException) {
      AppResult.Failure(AppError.NetworkUnavailable)
    } catch (e: SerializationException) {
      AppResult.Failure(AppError.InvalidResponse)
    } catch (e: Exception) {
      AppResult.Failure(AppError.Unknown)
    }
  }

  override suspend fun parsePartyFormVoice(
    audioBytes: ByteArray,
    mimeType: String,
    partyType: PartyType,
    currentName: String?,
    currentPhone: String?,
    currentAliases: String?,
    languageCode: String,
  ): AppResult<VoicePartyDetailsDraft> {
    if (audioBytes.isEmpty()) return AppResult.Failure(AppError.Validation("audio"))
    return try {
      val part = audioPart(audioBytes, mimeType)
      val plain = "text/plain".toMediaType()
      val dto = api.extractPartyVoice(
        partyKind = partyType.name.lowercase(),
        audio = part,
        currentName = currentName?.takeIf { it.isNotBlank() }?.toRequestBody(plain),
        currentPhone = currentPhone?.takeIf { it.isNotBlank() }?.toRequestBody(plain),
        currentAliases = currentAliases?.takeIf { it.isNotBlank() }?.toRequestBody(plain),
      )
      val details = dto.partyDetails?.toDomain() ?: return AppResult.Failure(AppError.InvalidResponse)
      AppResult.Success(details)
    } catch (e: HttpException) {
      AppResult.Failure(mapVoiceHttpError(e))
    } catch (e: SocketTimeoutException) {
      AppResult.Failure(AppError.RequestTimeout)
    } catch (e: IOException) {
      AppResult.Failure(AppError.NetworkUnavailable)
    } catch (e: SerializationException) {
      AppResult.Failure(AppError.InvalidResponse)
    } catch (e: Exception) {
      AppResult.Failure(AppError.Unknown)
    }
  }

  private fun audioPart(bytes: ByteArray, mimeType: String): MultipartBody.Part {
    val safeMime = mimeType.ifBlank { "audio/mp4" }
    val body = bytes.toRequestBody(safeMime.toMediaType())
    return MultipartBody.Part.createFormData("audio", "voice-note.m4a", body)
  }

  private fun mapVoiceHttpError(exception: HttpException): AppError = when (exception.code()) {
    401, 403 -> AppError.Unauthorized
    422 -> AppError.Validation("audio")
    429 -> AppError.RateLimited
    502, 503, 504 -> AppError.ServiceUnavailable
    else -> AppError.Unknown
  }
}
