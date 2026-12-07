package khatavaani.core.domain

import khatavaani.core.model.AppResult
import khatavaani.core.model.SavedPhoto

/**
 * Handles saving/uploading party photos and resolving playable/displayable media URIs.
 */
interface MediaRepository {
  suspend fun savePartyPhoto(
    bytes: ByteArray,
    filename: String,
    mimeType: String,
  ): AppResult<SavedPhoto>

  suspend fun resolvePhotoUrl(fileId: String): AppResult<String>

  suspend fun saveAudioNote(
    bytes: ByteArray,
    filename: String,
    mimeType: String,
  ): AppResult<SavedPhoto>

  suspend fun resolveAudioUrl(fileId: String): AppResult<String>
}
