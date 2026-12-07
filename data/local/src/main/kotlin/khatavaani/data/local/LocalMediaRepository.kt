package khatavaani.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.MediaRepository
import khatavaani.core.model.AppError
import khatavaani.core.model.AppResult
import khatavaani.core.model.SavedPhoto
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Singleton
class LocalMediaRepository @Inject constructor(
  @param:ApplicationContext private val context: Context,
) : MediaRepository {

  private fun photosDir(): File = File(context.filesDir, "photos").apply {
    if (!exists()) mkdirs()
  }

  private fun audioDir(): File = File(context.filesDir, "audio").apply {
    if (!exists()) mkdirs()
  }

  override suspend fun savePartyPhoto(
    bytes: ByteArray,
    filename: String,
    mimeType: String,
  ): AppResult<SavedPhoto> = withContext(Dispatchers.IO) {
    try {
      val ext = filename.substringAfterLast('.', "").takeIf { it.isNotBlank() } ?: "jpg"
      val fileId = "${UUID.randomUUID()}.$ext"
      val target = File(photosDir(), fileId)
      target.writeBytes(bytes)
      AppResult.Success(
        SavedPhoto(
          fileId = fileId,
          previewUrl = target.toURI().toString(),
        ),
      )
    } catch (e: Exception) {
      AppResult.Failure(AppError.StorageFailure)
    }
  }

  override suspend fun resolvePhotoUrl(fileId: String): AppResult<String> = withContext(Dispatchers.IO) {
    val file = File(photosDir(), fileId)
    if (file.exists()) {
      AppResult.Success(file.toURI().toString())
    } else {
      AppResult.Failure(AppError.StorageFailure)
    }
  }

  override suspend fun saveAudioNote(
    bytes: ByteArray,
    filename: String,
    mimeType: String,
  ): AppResult<SavedPhoto> = withContext(Dispatchers.IO) {
    try {
      val ext = filename.substringAfterLast('.', "").takeIf { it.isNotBlank() } ?: "m4a"
      val fileId = "${UUID.randomUUID()}.$ext"
      val target = File(audioDir(), fileId)
      target.writeBytes(bytes)
      AppResult.Success(
        SavedPhoto(
          fileId = fileId,
          previewUrl = target.toURI().toString(),
        ),
      )
    } catch (e: Exception) {
      AppResult.Failure(AppError.StorageFailure)
    }
  }

  override suspend fun resolveAudioUrl(fileId: String): AppResult<String> = withContext(Dispatchers.IO) {
    val file = File(audioDir(), fileId)
    if (file.exists()) {
      AppResult.Success(file.toURI().toString())
    } else {
      AppResult.Failure(AppError.StorageFailure)
    }
  }
}
