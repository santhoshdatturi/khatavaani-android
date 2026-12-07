package khatavaani.core.domain

import khatavaani.core.model.AppResult
import khatavaani.core.model.PartyType
import khatavaani.core.model.VoiceParseResult
import khatavaani.core.model.VoicePartyDetailsDraft

/**
 * Extracts structured ledger actions, transactions, and party details from spoken audio.
 */
interface VoiceRepository {
  suspend fun parseGlobalVoice(
    audioBytes: ByteArray,
    mimeType: String,
    languageCode: String,
  ): AppResult<VoiceParseResult>

  suspend fun parsePartyVoice(
    audioBytes: ByteArray,
    mimeType: String,
    partyId: String,
    partyType: PartyType,
    languageCode: String,
  ): AppResult<VoiceParseResult>

  suspend fun parsePartyFormVoice(
    audioBytes: ByteArray,
    mimeType: String,
    partyType: PartyType,
    currentName: String?,
    currentPhone: String?,
    currentAliases: String?,
    languageCode: String,
  ): AppResult<VoicePartyDetailsDraft>
}
