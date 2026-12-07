package khatavaani.data

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.LocalData
import khatavaani.core.domain.MediaRepository
import khatavaani.core.model.AppMode
import khatavaani.core.model.AppResult
import khatavaani.core.model.SavedPhoto
import kotlinx.coroutines.flow.first

@Singleton
class RuntimeMediaRepository @Inject constructor(
  private val appModeRepository: AppModeRepository,
  @param:CloudData private val cloudMediaRepository: MediaRepository,
  @param:LocalData private val localMediaRepository: MediaRepository,
) : MediaRepository {

  private fun delegateFor(mode: AppMode): MediaRepository = when (mode) {
    AppMode.CLOUD -> cloudMediaRepository
    AppMode.LOCAL -> localMediaRepository
  }

  override suspend fun savePartyPhoto(
    bytes: ByteArray,
    filename: String,
    mimeType: String,
  ): AppResult<SavedPhoto> =
    delegateFor(appModeRepository.activeMode.first()).savePartyPhoto(bytes, filename, mimeType)

  override suspend fun resolvePhotoUrl(fileId: String): AppResult<String> =
    delegateFor(appModeRepository.activeMode.first()).resolvePhotoUrl(fileId)

  override suspend fun saveAudioNote(
    bytes: ByteArray,
    filename: String,
    mimeType: String,
  ): AppResult<SavedPhoto> =
    delegateFor(appModeRepository.activeMode.first()).saveAudioNote(bytes, filename, mimeType)

  override suspend fun resolveAudioUrl(fileId: String): AppResult<String> =
    delegateFor(appModeRepository.activeMode.first()).resolveAudioUrl(fileId)
}
