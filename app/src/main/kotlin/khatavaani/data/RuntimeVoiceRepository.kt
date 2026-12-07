package khatavaani.data

import javax.inject.Inject
import javax.inject.Singleton
import khatavaani.core.domain.AppModeRepository
import khatavaani.core.domain.CloudData
import khatavaani.core.domain.LocalData
import khatavaani.core.domain.VoiceRepository
import khatavaani.core.model.AppMode
import khatavaani.core.model.AppResult
import khatavaani.core.model.PartyType
import khatavaani.core.model.VoiceParseResult
import khatavaani.core.model.VoicePartyDetailsDraft
import kotlinx.coroutines.flow.first

@Singleton
class RuntimeVoiceRepository @Inject constructor(
  private val appModeRepository: AppModeRepository,
  @param:CloudData private val cloudVoiceRepository: VoiceRepository,
  @param:LocalData private val localVoiceRepository: VoiceRepository,
) : VoiceRepository {

  private fun delegateFor(mode: AppMode): VoiceRepository = when (mode) {
    AppMode.CLOUD -> cloudVoiceRepository
    AppMode.LOCAL -> localVoiceRepository
  }

  override suspend fun parseGlobalVoice(
    audioBytes: ByteArray,
    mimeType: String,
    languageCode: String,
  ): AppResult<VoiceParseResult> =
    delegateFor(appModeRepository.activeMode.first()).parseGlobalVoice(audioBytes, mimeType, languageCode)

  override suspend fun parsePartyVoice(
    audioBytes: ByteArray,
    mimeType: String,
    partyId: String,
    partyType: PartyType,
    languageCode: String,
  ): AppResult<VoiceParseResult> =
    delegateFor(appModeRepository.activeMode.first())
      .parsePartyVoice(audioBytes, mimeType, partyId, partyType, languageCode)

  override suspend fun parsePartyFormVoice(
    audioBytes: ByteArray,
    mimeType: String,
    partyType: PartyType,
    currentName: String?,
    currentPhone: String?,
    currentAliases: String?,
    languageCode: String,
  ): AppResult<VoicePartyDetailsDraft> =
    delegateFor(appModeRepository.activeMode.first())
      .parsePartyFormVoice(audioBytes, mimeType, partyType, currentName, currentPhone, currentAliases, languageCode)
}
