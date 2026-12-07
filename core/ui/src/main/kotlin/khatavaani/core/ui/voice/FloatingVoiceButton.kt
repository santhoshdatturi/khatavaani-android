package khatavaani.core.ui.voice

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Mic
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.X
import khatavaani.core.ui.theme.FigtreeFontFamily
import khatavaani.core.ui.theme.KhataVaaniTheme

private val LIVE_BARS = listOf(0.45f, 0.85f, 0.65f, 1.0f, 0.70f)

@Composable
fun FloatingVoiceButton(
  isProcessing: Boolean,
  hasError: Boolean = false,
  onAudioCaptured: (bytes: ByteArray, mimeType: String, durationSeconds: Int) -> Unit,
  onPermissionDenied: () -> Unit,
  onRecorderError: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val recorder = rememberAudioRecorderController()

  LaunchedEffect(recorder.recorderError) {
    val err = recorder.recorderError
    if (err != null) {
      onRecorderError(err)
      recorder.clearError()
    }
  }

  val permissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (granted) {
      recorder.start()
    } else {
      onPermissionDenied()
    }
  }

  when {
    isProcessing -> {
      Surface(
        modifier = modifier.height(56.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
        shadowElevation = 6.dp,
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 20.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(20.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = "Analyzing",
            style = MaterialTheme.typography.labelLarge.copy(
              fontWeight = FontWeight.SemiBold,
              fontSize = 14.sp,
            ),
            color = MaterialTheme.colorScheme.onSurface,
          )
        }
      }
    }

    recorder.isRecording -> {
      Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          modifier = Modifier.size(56.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
          shadowElevation = 6.dp,
        ) {
          IconButton(onClick = { recorder.cancel() }) {
            Icon(
              imageVector = Lucide.X,
              contentDescription = "Cancel recording",
              tint = KhataVaaniTheme.colors.mutedForeground,
              modifier = Modifier.size(20.dp),
            )
          }
        }

        Surface(
          modifier = Modifier.height(56.dp),
          shape = CircleShape,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
          shadowElevation = 6.dp,
        ) {
          Row(
            modifier = Modifier.padding(start = 16.dp, end = 8.dp),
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
              text = formatTimer(recorder.durationSeconds),
              style = MaterialTheme.typography.labelLarge.copy(
                fontFamily = FigtreeFontFamily,
                fontFeatureSettings = "tnum",
                fontWeight = FontWeight.SemiBold,
                fontSize = 14.sp,
              ),
              color = MaterialTheme.colorScheme.error,
            )

            Row(
              modifier = Modifier.height(20.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              LIVE_BARS.forEach { weight ->
                val h = (20.dp * (weight * recorder.audioLevel.coerceAtLeast(0.25f))).coerceAtLeast(4.dp)
                Box(
                  modifier = Modifier
                    .width(3.dp)
                    .height(h)
                    .clip(RoundedCornerShape(2.dp))
                    .background(MaterialTheme.colorScheme.error),
                )
              }
            }

            Button(
              onClick = {
                val captured = recorder.stopAndReadBytes()
                if (captured != null) {
                  onAudioCaptured(captured.first, "audio/mp4", captured.second)
                }
              },
              shape = CircleShape,
              colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
              ),
              contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
              modifier = Modifier.height(40.dp),
            ) {
              Icon(
                imageVector = Lucide.Square,
                contentDescription = null,
                modifier = Modifier.size(14.dp),
              )
              Spacer(modifier = Modifier.size(6.dp))
              Text(
                text = "Stop",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
              )
            }
          }
        }
      }
    }

    else -> {
      FloatingActionButton(
        onClick = {
          val hasPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO,
          ) == PackageManager.PERMISSION_GRANTED
          if (hasPerm) {
            recorder.start()
          } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
          }
        },
        shape = CircleShape,
        containerColor = if (hasError) {
          MaterialTheme.colorScheme.error
        } else {
          MaterialTheme.colorScheme.primary
        },
        contentColor = if (hasError) {
          MaterialTheme.colorScheme.onError
        } else {
          MaterialTheme.colorScheme.onPrimary
        },
        modifier = modifier.size(56.dp),
      ) {
        Icon(
          imageVector = if (hasError) Lucide.CircleAlert else Lucide.Mic,
          contentDescription = "Record voice transaction",
          modifier = Modifier.size(24.dp),
        )
      }
    }
  }
}

private fun formatTimer(seconds: Int): String {
  val mins = seconds.coerceAtLeast(0) / 60
  val secs = seconds.coerceAtLeast(0) % 60
  return "$mins:${secs.toString().padStart(2, '0')}"
}
