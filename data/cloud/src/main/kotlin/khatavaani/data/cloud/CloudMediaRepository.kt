package khatavaani.data.cloud

import java.io.IOException
import javax.inject.Inject
import javax.inject.Named
import javax.inject.Singleton
import khatavaani.core.domain.MediaRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.SavedPhoto
import khatavaani.data.cloud.api.FileUploadRequestDto
import khatavaani.data.cloud.api.FilesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import retrofit2.HttpException

@Singleton
class CloudMediaRepository @Inject constructor(
  private val filesApi: FilesApi,
  @param:Named("presigned_upload_client") private val uploadClient: OkHttpClient,
) : MediaRepository {

  override suspend fun savePartyPhoto(
    bytes: ByteArray,
    filename: String,
    mimeType: String,
  ): AppResult<SavedPhoto> = uploadMedia(
    bytes = bytes,
    filename = filename.ifBlank { "party-photo.jpg" },
    mimeType = mimeType.ifBlank { "image/jpeg" },
    scope = "uploads",
  )

  override suspend fun resolvePhotoUrl(fileId: String): AppResult<String> = resolveFileUrl(fileId)

  override suspend fun saveAudioNote(
    bytes: ByteArray,
    filename: String,
    mimeType: String,
  ): AppResult<SavedPhoto> = uploadMedia(
    bytes = bytes,
    filename = filename.ifBlank { "voice-note.m4a" },
    mimeType = mimeType.ifBlank { "audio/mp4" },
    scope = "audio",
  )

  override suspend fun resolveAudioUrl(fileId: String): AppResult<String> = resolveFileUrl(fileId)

  private suspend fun uploadMedia(
    bytes: ByteArray,
    filename: String,
    mimeType: String,
    scope: String,
  ): AppResult<SavedPhoto> = try {
    val upload = filesApi.createUploadUrl(
      FileUploadRequestDto(
        filename = filename,
        mimeType = mimeType,
        scope = scope,
      ),
    )

    val uploaded = withContext(Dispatchers.IO) {
      val body = bytes.toRequestBody(mimeType.toMediaType())
      val request = Request.Builder()
        .url(upload.uploadUrl)
        .put(body)
        .header("Content-Type", mimeType)
        .build()
      uploadClient.newCall(request).execute().use { response ->
        response.isSuccessful
      }
    }

    if (!uploaded) {
      AppResult.Failure(AppError.NetworkUnavailable)
    } else {
      val downloadUrl = runCatching {
        filesApi.getDownloadUrl(upload.fileId).downloadUrl
      }.getOrDefault("")
      AppResult.Success(
        SavedPhoto(
          fileId = upload.fileId,
          previewUrl = downloadUrl,
        ),
      )
    }
  } catch (e: HttpException) {
    val mapped = if (e.code() == 401 || e.code() == 403) AppError.Unauthorized else AppError.Unknown
    AppResult.Failure(mapped)
  } catch (e: IOException) {
    AppResult.Failure(AppError.NetworkUnavailable)
  } catch (e: Exception) {
    AppResult.Failure(AppError.Unknown)
  }

  private suspend fun resolveFileUrl(fileId: String): AppResult<String> = try {
    AppResult.Success(filesApi.getDownloadUrl(fileId).downloadUrl)
  } catch (e: HttpException) {
    val mapped = if (e.code() == 401 || e.code() == 403) AppError.Unauthorized else AppError.Unknown
    AppResult.Failure(mapped)
  } catch (e: IOException) {
    AppResult.Failure(AppError.NetworkUnavailable)
  } catch (e: Exception) {
    AppResult.Failure(AppError.Unknown)
  }
}
