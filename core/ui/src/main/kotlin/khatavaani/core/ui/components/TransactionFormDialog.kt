package khatavaani.core.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.composables.icons.lucide.ArrowDownLeft
import com.composables.icons.lucide.ArrowUpRight
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.FileText
import com.composables.icons.lucide.IndianRupee
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mic
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import khatavaani.core.model.Party
import khatavaani.core.model.TransactionDirection
import khatavaani.core.ui.theme.FigtreeFontFamily
import khatavaani.core.ui.theme.KhataVaaniTheme
import khatavaani.core.ui.voice.rememberAudioRecorderController

@Composable
fun TransactionFormDialog(
  party: Party?,
  direction: TransactionDirection,
  initialAmount: String = "",
  initialAudioBytes: ByteArray? = null,
  initialAudioDurationSeconds: Int = 0,
  allowDirectionToggle: Boolean = false,
  isSubmitting: Boolean,
  onDismiss: () -> Unit,
  onConfirm: (direction: TransactionDirection, amount: String, note: String, audioBytes: ByteArray?) -> Unit,
) {
  var selectedDirection by remember(direction) { mutableStateOf(direction) }
  var amount by remember(initialAmount) { mutableStateOf(initialAmount) }
  var note by remember { mutableStateOf("") }
  var recordedAudioBytes by remember(initialAudioBytes) { mutableStateOf(initialAudioBytes) }
  var recordedDurationSeconds by remember(initialAudioDurationSeconds) {
    mutableIntStateOf(initialAudioDurationSeconds)
  }
  var micError by remember { mutableStateOf<String?>(null) }

  val context = LocalContext.current
  val recorder = rememberAudioRecorderController()

  LaunchedEffect(recorder.recorderError) {
    val err = recorder.recorderError
    if (err != null) {
      micError = err
      recorder.clearError()
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      note = ""
      micError = null
      recorder.start()
    } else {
      micError = "Microphone permission is required to record an audio note."
    }
  }

  val isCredit = selectedDirection.isCreditIncrease
  val title = when (selectedDirection) {
    TransactionDirection.CREDIT_GIVEN -> "Add credit"
    TransactionDirection.CREDIT_RECEIVED -> "Add credit owed"
    TransactionDirection.PAYMENT_RECEIVED, TransactionDirection.PAYMENT_MADE -> "Record payment"
  }
  val accentColor = if (isCredit) {
    MaterialTheme.colorScheme.error
  } else {
    MaterialTheme.colorScheme.primary
  }
  val textFieldColors = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = KhataVaaniTheme.colors.border,
  )

  Dialog(
    onDismissRequest = {
      recorder.cancel()
      onDismiss()
    },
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
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            if (party != null) {
              PartyAvatar(name = party.name, photoUrl = party.photoUrl, size = 40.dp)
            } else {
              Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = accentColor.copy(alpha = 0.12f),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = if (isCredit) Lucide.ArrowUpRight else Lucide.ArrowDownLeft,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp),
                  )
                }
              }
            }
            Column {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Text(
                  text = title,
                  style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                )
                Icon(
                  imageVector = if (isCredit) Lucide.ArrowUpRight else Lucide.ArrowDownLeft,
                  contentDescription = null,
                  tint = accentColor,
                  modifier = Modifier.size(16.dp),
                )
              }
              party?.name?.let { partyName ->
                Text(
                  text = partyName,
                  style = MaterialTheme.typography.bodySmall,
                  color = KhataVaaniTheme.colors.mutedForeground,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }

          IconButton(
            onClick = {
              recorder.cancel()
              onDismiss()
            },
          ) {
            Icon(Lucide.X, contentDescription = "Close dialog", modifier = Modifier.size(18.dp))
          }
        }

        HorizontalDivider(color = KhataVaaniTheme.colors.border)

        Column(
          modifier = Modifier.padding(18.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          if (initialAudioBytes != null && initialAmount.isBlank()) {
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = MaterialTheme.shapes.medium,
              color = KhataVaaniTheme.colors.muted,
            ) {
              Text(
                text = "Check transaction type and enter the amount before saving.",
                style = MaterialTheme.typography.bodySmall,
                color = KhataVaaniTheme.colors.mutedForeground,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              )
            }
          }

          if (allowDirectionToggle && party != null) {
            val creditDir = TransactionDirection.creditFor(party.type)
            val paymentDir = TransactionDirection.paymentFor(party.type)
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { selectedDirection = creditDir },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                  1.dp,
                  if (selectedDirection == creditDir) MaterialTheme.colorScheme.error else KhataVaaniTheme.colors.border,
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 44.dp),
              ) {
                Icon(
                  Lucide.ArrowUpRight,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.error,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (party.type.name == "SUPPLIER") "Credit owed" else "Credit given", maxLines = 1)
              }
              OutlinedButton(
                onClick = { selectedDirection = paymentDir },
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(
                  1.dp,
                  if (selectedDirection == paymentDir) MaterialTheme.colorScheme.primary else KhataVaaniTheme.colors.border,
                ),
                modifier = Modifier
                  .weight(1f)
                  .heightIn(min = 44.dp),
              ) {
                Icon(
                  Lucide.ArrowDownLeft,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (party.type.name == "SUPPLIER") "Payment made" else "Payment received", maxLines = 1)
              }
            }
          }

          OutlinedTextField(
            value = amount,
            onValueChange = { amount = it },
            label = { Text("Amount *") },
            placeholder = { Text("200") },
            leadingIcon = {
              Icon(
                imageVector = Lucide.IndianRupee,
                contentDescription = null,
                tint = KhataVaaniTheme.colors.mutedForeground,
                modifier = Modifier.size(18.dp),
              )
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(
              keyboardType = KeyboardType.Decimal,
              imeAction = ImeAction.Next,
            ),
            shape = MaterialTheme.shapes.medium,
            colors = textFieldColors,
            modifier = Modifier.fillMaxWidth(),
          )

          // Note or audio (strictly text OR voice audio note)
          when {
            recorder.isRecording -> {
              Surface(
                modifier = Modifier
                  .fillMaxWidth()
                  .heightIn(min = 54.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(10.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.error),
                  )
                  Text(
                    text = formatNoteTimer(recorder.durationSeconds),
                    style = MaterialTheme.typography.labelLarge.copy(
                      fontFamily = FigtreeFontFamily,
                      fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.error,
                  )
                  Row(
                    modifier = Modifier
                      .weight(1f)
                      .heightIn(min = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    listOf(0.45f, 0.85f, 0.65f, 1.0f, 0.7f, 0.9f, 0.5f).forEach { weight ->
                      val barH = (20.dp * (weight * recorder.audioLevel.coerceAtLeast(0.25f))).coerceAtLeast(4.dp)
                      Box(
                        modifier = Modifier
                          .padding(horizontal = 2.dp)
                          .width(3.dp)
                          .heightIn(min = barH, max = barH)
                          .clip(RoundedCornerShape(2.dp))
                          .background(MaterialTheme.colorScheme.error),
                      )
                    }
                  }
                  Button(
                    onClick = {
                      val captured = recorder.stopAndReadBytes()
                      if (captured != null) {
                        note = ""
                        recordedAudioBytes = captured.first
                        recordedDurationSeconds = captured.second
                      }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.error,
                      contentColor = MaterialTheme.colorScheme.onError,
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.heightIn(min = 36.dp),
                  ) {
                    Icon(Lucide.Square, contentDescription = null, modifier = Modifier.size(13.dp))
                    Spacer(modifier = Modifier.size(5.dp))
                    Text("Stop")
                  }
                }
              }
            }

            recordedAudioBytes != null -> {
              Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.background,
                border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  VoiceNotePlayer(
                    localBytes = recordedAudioBytes,
                    initialDurationSeconds = recordedDurationSeconds,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(
                    onClick = {
                      recordedAudioBytes = null
                      recordedDurationSeconds = 0
                    },
                  ) {
                    Icon(
                      imageVector = Lucide.Trash2,
                      contentDescription = "Remove audio note",
                      tint = MaterialTheme.colorScheme.error,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }
            }

            else -> {
              OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note or audio") },
                placeholder = { Text("Type note or tap mic") },
                leadingIcon = {
                  Icon(
                    imageVector = Lucide.FileText,
                    contentDescription = null,
                    tint = KhataVaaniTheme.colors.mutedForeground,
                    modifier = Modifier.size(18.dp),
                  )
                },
                trailingIcon = {
                  IconButton(
                    onClick = {
                      val hasPerm = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO,
                      ) == PackageManager.PERMISSION_GRANTED
                      if (hasPerm) {
                        note = ""
                        micError = null
                        recorder.start()
                      } else {
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                      }
                    },
                  ) {
                    Icon(
                      imageVector = Lucide.Mic,
                      contentDescription = "Record audio note",
                      tint = MaterialTheme.colorScheme.primary,
                      modifier = Modifier.size(18.dp),
                    )
                  }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                shape = MaterialTheme.shapes.medium,
                colors = textFieldColors,
                modifier = Modifier.fillMaxWidth(),
              )
            }
          }

          micError?.let { errText ->
            Text(
              text = errText,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = {
                recorder.cancel()
                onDismiss()
              },
              enabled = !isSubmitting,
              shape = MaterialTheme.shapes.medium,
              border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
              modifier = Modifier.heightIn(min = 44.dp),
            ) {
              Text("Cancel")
            }
            Spacer(modifier = Modifier.size(8.dp))
            Button(
              onClick = { onConfirm(selectedDirection, amount, note, recordedAudioBytes) },
              enabled = amount.isNotBlank() && !isSubmitting && !recorder.isRecording,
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
                Text("Save entry")
              }
            }
          }
        }
      }
    }
  }
}

private fun formatNoteTimer(seconds: Int): String {
  val safe = seconds.coerceAtLeast(0)
  return "${safe / 60}:${(safe % 60).toString().padStart(2, '0')}"
}
