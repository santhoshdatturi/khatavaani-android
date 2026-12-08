package khatavaani.core.ui.voice

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowLeftRight
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.IndianRupee
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Truck
import com.composables.icons.lucide.Users
import com.composables.icons.lucide.X
import java.math.BigDecimal
import khatavaani.core.model.Party
import khatavaani.core.model.PartyType
import khatavaani.core.model.TransactionDirection
import khatavaani.core.model.VoiceAction
import khatavaani.core.model.VoiceParseResult
import khatavaani.core.mvi.BatchConfirmItem
import khatavaani.core.ui.components.BalanceDisplay
import khatavaani.core.ui.components.PartyAvatar
import khatavaani.core.ui.components.VoiceNotePlayer
import khatavaani.core.ui.theme.KhataVaaniTheme

private data class BatchRowState(
  val partyType: PartyType,
  val partyQuery: String?,
  val selectedParty: Party?,
  val candidates: List<Party>,
  val isPickingCandidate: Boolean,
  val direction: TransactionDirection,
  val rawAmount: String,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BatchVoiceReviewDialog(
  parsed: VoiceParseResult,
  customers: List<Party>,
  suppliers: List<Party>,
  recordedAudioBytes: ByteArray?,
  recordedDurationSeconds: Int,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (List<BatchConfirmItem>) -> Unit,
) {
  val isSupplierBatch = parsed.batchItems.any { it.action == VoiceAction.SUPPLIER_TRANSACTION }
  val rows = remember(parsed) {
    mutableStateListOf<BatchRowState>().apply {
      parsed.batchItems.forEach { item ->
        val pool = if (item.partyType == PartyType.SUPPLIER) suppliers else customers
        val candidates = item.resolution.candidates.ifEmpty { pool }
        add(
          BatchRowState(
            partyType = item.partyType,
            partyQuery = item.partyQuery,
            selectedParty = item.resolution.party,
            candidates = candidates,
            isPickingCandidate = item.resolution.party == null && candidates.isNotEmpty(),
            direction = item.direction,
            rawAmount = formatBatchPaise(item.amountPaise),
          ),
        )
      }
    }
  }

  val textFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = KhataVaaniTheme.colors.border,
  )

  Dialog(
    onDismissRequest = { if (!isSubmitting) onDismiss() },
    properties = DialogProperties(usePlatformDefaultWidth = false),
  ) {
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp),
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.surface,
      border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
    ) {
      Column {
        // Header matching batch-voice-review-dialog.tsx
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Surface(
              modifier = Modifier.size(36.dp),
              shape = CircleShape,
              color = KhataVaaniTheme.colors.muted,
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = if (isSupplierBatch) Lucide.Truck else Lucide.Users,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
            Column {
              Text(
                text = if (isSupplierBatch) "Supplier transactions" else "Customer transactions",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
              )
              Text(
                text = "${rows.size} ${if (rows.size == 1) "entry" else "entries"} detected",
                style = MaterialTheme.typography.bodySmall,
                color = KhataVaaniTheme.colors.mutedForeground,
              )
            }
          }
          IconButton(onClick = { if (!isSubmitting) onDismiss() }, enabled = !isSubmitting) {
            Icon(Lucide.X, contentDescription = "Close review dialog", modifier = Modifier.size(18.dp))
          }
        }

        HorizontalDivider(color = KhataVaaniTheme.colors.border)

        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (recordedAudioBytes != null) {
            VoiceNotePlayer(
              localBytes = recordedAudioBytes,
              initialDurationSeconds = recordedDurationSeconds,
              modifier = Modifier.fillMaxWidth(),
            )
          }

          LazyColumn(
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(max = 320.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            itemsIndexed(rows) { index, row ->
              val isCredit = row.direction.isCreditIncrease
              val amountInvalid = (row.rawAmount.toDoubleOrNull() ?: 0.0) <= 0.0
              val isInvalid = row.selectedParty == null || amountInvalid

              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = if (isInvalid) {
                  KhataVaaniTheme.colors.warning.copy(alpha = 0.06f)
                } else {
                  MaterialTheme.colorScheme.background
                },
                border = BorderStroke(
                  1.dp,
                  if (isInvalid) KhataVaaniTheme.colors.warning.copy(alpha = 0.55f) else KhataVaaniTheme.colors.border,
                ),
              ) {
                Column(
                  modifier = Modifier.padding(12.dp),
                  verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  // Party info row
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    val selected = row.selectedParty
                    if (selected != null && !row.isPickingCandidate) {
                      PartyAvatar(name = selected.name, photoUrl = selected.photoUrl, size = 38.dp)
                      Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                      ) {
                        Row(
                          verticalAlignment = Alignment.CenterVertically,
                          horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                          Text(
                            text = selected.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                          )
                          if (row.candidates.size > 1) {
                            Row(
                              verticalAlignment = Alignment.CenterVertically,
                              horizontalArrangement = Arrangement.spacedBy(3.dp),
                              modifier = Modifier
                                .clickable(enabled = !isSubmitting) {
                                  rows[index] = row.copy(isPickingCandidate = true)
                                }
                                .padding(horizontal = 4.dp, vertical = 2.dp),
                            ) {
                              Icon(
                                imageVector = Lucide.ArrowLeftRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(12.dp),
                              )
                              Text(
                                text = "Switch",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                              )
                            }
                          }
                        }
                        BalanceDisplay(
                          balancePaise = selected.outstandingBalancePaise,
                          partyType = selected.type,
                          fontSize = 12.sp,
                          iconSize = 13.dp,
                        )
                      }
                    } else {
                      Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = KhataVaaniTheme.colors.warning.copy(alpha = 0.16f),
                      ) {
                        Box(contentAlignment = Alignment.Center) {
                          Icon(
                            imageVector = if (isSupplierBatch) Lucide.Truck else Lucide.Users,
                            contentDescription = null,
                            tint = KhataVaaniTheme.colors.warning,
                            modifier = Modifier.size(16.dp),
                          )
                        }
                      }
                      Column(modifier = Modifier.weight(1f)) {
                        Text(
                          text = row.partyQuery ?: "Unknown ${if (isSupplierBatch) "supplier" else "customer"}",
                          style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                          maxLines = 1,
                          overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                          text = if (row.candidates.isNotEmpty()) {
                            "Select ${if (isSupplierBatch) "supplier" else "customer"} below"
                          } else {
                            "No matching ${if (isSupplierBatch) "supplier" else "customer"} found"
                          },
                          style = MaterialTheme.typography.bodySmall,
                          color = KhataVaaniTheme.colors.warning,
                        )
                      }
                    }

                    IconButton(
                      onClick = { rows.removeAt(index) },
                      enabled = !isSubmitting,
                      modifier = Modifier.size(36.dp),
                    ) {
                      Icon(
                        Lucide.X,
                        contentDescription = "Remove entry",
                        tint = KhataVaaniTheme.colors.mutedForeground,
                        modifier = Modifier.size(16.dp),
                      )
                    }
                  }

                  // Direction toggle circle + Amount field
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                  ) {
                    Surface(
                      modifier = Modifier
                        .size(40.dp)
                        .clickable(enabled = !isSubmitting) {
                          val nextDir = if (isCredit) {
                            TransactionDirection.paymentFor(row.partyType)
                          } else {
                            TransactionDirection.creditFor(row.partyType)
                          }
                          rows[index] = row.copy(direction = nextDir)
                        },
                      shape = CircleShape,
                      color = if (isCredit) {
                        MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                      } else {
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                      },
                    ) {
                      Box(contentAlignment = Alignment.Center) {
                        Icon(
                          imageVector = if (isCredit) Lucide.ArrowUpRight else Lucide.ArrowDownLeft,
                          contentDescription = null,
                          tint = if (isCredit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }

                    OutlinedTextField(
                      value = row.rawAmount,
                      onValueChange = { updated -> rows[index] = row.copy(rawAmount = updated) },
                      label = { Text("Amount *") },
                      placeholder = { Text("0") },
                      leadingIcon = {
                        Icon(Lucide.IndianRupee, contentDescription = null, modifier = Modifier.size(16.dp))
                      },
                      singleLine = true,
                      enabled = !isSubmitting,
                      keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                      shape = MaterialTheme.shapes.medium,
                      colors = textFieldColors,
                      modifier = Modifier.weight(1f),
                    )
                  }

                  // Candidate chips when disambiguating
                  if (row.candidates.isNotEmpty() && (row.isPickingCandidate || row.selectedParty == null)) {
                    HorizontalDivider(color = KhataVaaniTheme.colors.border)
                    FlowRow(
                      horizontalArrangement = Arrangement.spacedBy(6.dp),
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      row.candidates.take(6).forEach { candidate ->
                        val isPicked = row.selectedParty?.id == candidate.id
                        Surface(
                          modifier = Modifier.clickable(enabled = !isSubmitting) {
                            rows[index] = row.copy(selectedParty = candidate, isPickingCandidate = false)
                          },
                          shape = CircleShape,
                          color = if (isPicked) {
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                          } else {
                            MaterialTheme.colorScheme.surface
                          },
                          border = BorderStroke(
                            1.dp,
                            if (isPicked) MaterialTheme.colorScheme.primary else KhataVaaniTheme.colors.border,
                          ),
                        ) {
                          Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                          ) {
                            PartyAvatar(name = candidate.name, photoUrl = candidate.photoUrl, size = 20.dp)
                            Text(
                              text = candidate.name,
                              style = MaterialTheme.typography.labelSmall,
                              color = if (isPicked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            )
                          }
                        }
                      }
                    }
                  }
                }
              }
            }
          }

          val validRows = rows.filter { it.selectedParty != null && (it.rawAmount.toDoubleOrNull() ?: 0.0) > 0.0 }

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(top = 4.dp),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = onDismiss,
              enabled = !isSubmitting,
              shape = MaterialTheme.shapes.medium,
              border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
              modifier = Modifier.heightIn(min = 44.dp),
            ) {
              Text("Cancel")
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
              onClick = {
                val payload = validRows.mapNotNull { row ->
                  val party = row.selectedParty ?: return@mapNotNull null
                  BatchConfirmItem(
                    partyId = party.id,
                    partyType = party.type,
                    direction = row.direction,
                    rawAmount = row.rawAmount,
                  )
                }
                onConfirm(payload)
              },
              enabled = validRows.isNotEmpty() && !isSubmitting,
              shape = MaterialTheme.shapes.medium,
              modifier = Modifier.heightIn(min = 44.dp),
            ) {
              if (isSubmitting) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text("Saving")
              } else {
                Icon(Lucide.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.size(6.dp))
                Text("Save ${validRows.size} ${if (validRows.size == 1) "entry" else "entries"}")
              }
            }
          }
        }
      }
    }
  }
}

private fun formatBatchPaise(paise: Long?): String {
  if (paise == null || paise <= 0L) return ""
  return BigDecimal.valueOf(paise, 2).stripTrailingZeros().toPlainString()
}
