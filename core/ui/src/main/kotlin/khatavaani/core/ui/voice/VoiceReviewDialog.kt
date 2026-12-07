package khatavaani.core.ui.voice

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.math.BigDecimal
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.model.ResolutionStatus
import khatavaani.core.model.TransactionDirection
import khatavaani.core.model.VoiceAction
import khatavaani.core.mvi.BatchConfirmItem
import khatavaani.core.mvi.VoiceState
import khatavaani.core.ui.components.CreatePartyDialog
import khatavaani.core.ui.components.TransactionFormDialog

@Composable
fun VoiceReviewDialog(
  state: VoiceState,
  customers: List<Party>,
  suppliers: List<Party>,
  scopedParty: Party? = null,
  onConfirmSingle: (partyId: String, partyType: PartyType, direction: TransactionDirection, rawAmount: String, note: String) -> Unit,
  onConfirmBatch: (items: List<BatchConfirmItem>) -> Unit,
  onConfirmCreateParty: (partyType: PartyType, name: String, phone: String, rawAliases: String) -> Unit,
  onUploadPartyPhoto: (bytes: ByteArray, filename: String, mimeType: String) -> Unit = { _, _, _ -> },
  onClearPartyPhoto: () -> Unit = {},
  onOpenParty: (partyId: String, partyType: PartyType) -> Unit,
  onDismiss: () -> Unit,
) {
  val parsed = state.parseResult ?: return

  when (parsed.action) {
    VoiceAction.CUSTOMER_TRANSACTION,
    VoiceAction.SUPPLIER_TRANSACTION, -> {
      val partyType = scopedParty?.type ?: parsed.partyType ?: PartyType.CUSTOMER
      var chosenParty by remember(parsed, scopedParty) {
        mutableStateOf(
          scopedParty ?: if (parsed.partyResolution?.status == ResolutionStatus.MATCHED) {
            parsed.partyResolution?.party
          } else {
            null
          },
        )
      }

      if (chosenParty == null) {
        val candidates = parsed.partyResolution?.candidates.orEmpty()
        if (candidates.isNotEmpty()) {
          PartyDisambiguationDialog(
            candidates = candidates,
            mode = DisambiguationMode.TRANSACTION,
            query = parsed.partyQuery,
            onSelect = { party -> chosenParty = party },
            onDismiss = onDismiss,
          )
        }
      } else {
        val activeParty = chosenParty!!
        val defaultDir = parsed.transaction?.direction ?: TransactionDirection.creditFor(partyType)
        val initialAmount = formatPaiseForInput(parsed.transaction?.amountPaise)
        TransactionFormDialog(
          party = activeParty,
          direction = defaultDir,
          initialAmount = initialAmount,
          initialAudioBytes = state.recordedAudioBytes,
          initialAudioDurationSeconds = state.recordedDurationSeconds,
          allowDirectionToggle = true,
          isSubmitting = state.isSubmitting,
          onDismiss = onDismiss,
          onConfirm = { direction, amount, note, _ ->
            onConfirmSingle(activeParty.id, activeParty.type, direction, amount, note)
          },
        )
      }
    }

    VoiceAction.BATCH -> {
      BatchVoiceReviewDialog(
        parsed = parsed,
        customers = customers,
        suppliers = suppliers,
        recordedAudioBytes = state.recordedAudioBytes,
        recordedDurationSeconds = state.recordedDurationSeconds,
        isSubmitting = state.isSubmitting,
        onDismiss = onDismiss,
        onConfirm = onConfirmBatch,
      )
    }

    VoiceAction.SEARCH_CUSTOMER,
    VoiceAction.SEARCH_SUPPLIER,
    VoiceAction.SEARCH_PARTY, -> {
      val candidates = parsed.partyResolution?.candidates.orEmpty()
      if (candidates.isNotEmpty()) {
        PartyDisambiguationDialog(
          candidates = candidates,
          mode = DisambiguationMode.SEARCH,
          query = parsed.partyQuery,
          onSelect = { party ->
            onDismiss()
            onOpenParty(party.id, party.type)
          },
          onDismiss = onDismiss,
        )
      }
    }

    VoiceAction.CREATE_CUSTOMER,
    VoiceAction.CREATE_SUPPLIER,
    VoiceAction.CREATE_PARTY, -> {
      val initialType = if (parsed.action == VoiceAction.CREATE_SUPPLIER) {
        PartyType.SUPPLIER
      } else {
        PartyType.CUSTOMER
      }
      CreatePartyDialog(
        initialType = initialType,
        allowTypeSwitch = parsed.action == VoiceAction.CREATE_PARTY,
        initialName = parsed.partyDetails?.name.orEmpty(),
        initialPhone = parsed.partyDetails?.phone.orEmpty(),
        initialAliases = parsed.partyDetails?.aliasesText.orEmpty(),
        isSubmitting = state.isSubmitting,
        isUploadingPhoto = state.isUploadingPhoto,
        photoPreviewUrl = state.uploadedPhotoPreviewUrl,
        onUploadPhoto = onUploadPartyPhoto,
        onClearPhoto = onClearPartyPhoto,
        onDismiss = onDismiss,
        onConfirm = { type, name, phone, aliases ->
          onConfirmCreateParty(type, name, phone, aliases)
        },
      )
    }

    else -> Unit
  }
}

private fun formatPaiseForInput(paise: Long?): String {
  if (paise == null || paise <= 0L) return ""
  return BigDecimal.valueOf(paise, 2).stripTrailingZeros().toPlainString()
}
