package khatavaani.core.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Pause
import com.composables.icons.lucide.Play
import java.io.File
import khatavaani.core.model.AppResult
import khatavaani.core.ui.theme.FigtreeFontFamily
import khatavaani.core.ui.theme.KhataVaaniTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private val WAVEFORM_BARS = listOf(
  0.35f, 0.65f, 0.50f, 0.85f, 0.60f, 0.95f, 0.45f, 0.75f,
  0.55f, 0.80f, 0.40f, 0.70f, 0.50f, 0.90f, 0.60f, 0.40f,
)

@Composable
fun VoiceNotePlayer(
  fileId: String? = null,
  localBytes: ByteArray? = null,
  initialDurationSeconds: Int = 0,
  resolveAudioUrl: (suspend (String) -> AppResult<String>)? = null,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()

  var resolvedUri by remember(fileId, localBytes) { mutableStateOf<String?>(null) }
  var isLoading by remember { mutableStateOf(false) }
  var isPlaying by remember { mutableStateOf(false) }
  var positionMs by remember { mutableLongStateOf(0L) }
  var durationMs by remember { mutableLongStateOf(initialDurationSeconds * 1000L) }

  val player = remember {
    ExoPlayer.Builder(context).build()
  }

  DisposableEffect(player) {
    val listener = object : Player.Listener {
      override fun onIsPlayingChanged(playing: Boolean) {
        isPlaying = playing
      }

      override fun onPlaybackStateChanged(playbackState: Int) {
        if (playbackState == Player.STATE_READY && player.duration > 0) {
          durationMs = player.duration
        } else if (playbackState == Player.STATE_ENDED) {
          isPlaying = false
          positionMs = 0L
          player.seekTo(0L)
          player.pause()
        }
      }
    }
    player.addListener(listener)
    onDispose {
      player.removeListener(listener)
      player.release()
    }
  }

  LaunchedEffect(isPlaying) {
    while (isActive && isPlaying) {
      positionMs = player.currentPosition.coerceAtLeast(0L)
      if (player.duration > 0) {
        durationMs = player.duration
      }
      delay(100L)
    }
  }

  val progress = if (durationMs > 0L) (positionMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f) else 0f
  val displaySeconds = if (isPlaying || positionMs > 0L) {
    (positionMs / 1000L).toInt()
  } else {
    (durationMs / 1000L).toInt()
  }

  Surface(
    modifier = modifier.fillMaxWidth(0.82f),
    shape = CircleShape,
    color = KhataVaaniTheme.colors.muted.copy(alpha = 0.55f),
    border = BorderStroke(1.dp, KhataVaaniTheme.colors.border),
  ) {
    Row(
      modifier = Modifier.padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        modifier = Modifier.size(34.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
      ) {
        IconButton(
          onClick = {
            if (isPlaying) {
              player.pause()
              return@IconButton
            }
            val currentUri = resolvedUri
            if (currentUri != null) {
              if (player.playbackState == Player.STATE_IDLE) {
                player.setMediaItem(MediaItem.fromUri(currentUri))
                player.prepare()
              }
              player.play()
              return@IconButton
            }
            if (localBytes != null && localBytes.isNotEmpty()) {
              val tempFile = File(context.cacheDir, "kv_preview_${localBytes.size}.m4a")
              tempFile.writeBytes(localBytes)
              val uri = tempFile.toURI().toString()
              resolvedUri = uri
              player.setMediaItem(MediaItem.fromUri(uri))
              player.prepare()
              player.play()
              return@IconButton
            }
            if (fileId != null && resolveAudioUrl != null && !isLoading) {
              scope.launch {
                isLoading = true
                when (val res = resolveAudioUrl(fileId)) {
                  is AppResult.Success -> {
                    resolvedUri = res.data
                    player.setMediaItem(MediaItem.fromUri(res.data))
                    player.prepare()
                    player.play()
                  }
                  is AppResult.Failure -> Unit
                }
                isLoading = false
              }
            }
          },
          enabled = !isLoading,
          modifier = Modifier.size(34.dp),
        ) {
          if (isLoading) {
            CircularProgressIndicator(
              modifier = Modifier.size(16.dp),
              strokeWidth = 2.dp,
              color = MaterialTheme.colorScheme.onPrimary,
            )
          } else {
            Icon(
              imageVector = if (isPlaying) Lucide.Pause else Lucide.Play,
              contentDescription = if (isPlaying) "Pause audio note" else "Play audio note",
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }

      Row(
        modifier = Modifier
          .weight(1f)
          .height(22.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        WAVEFORM_BARS.forEachIndexed { index, heightFraction ->
          val barProgress = index.toFloat() / WAVEFORM_BARS.size.toFloat()
          val isFilled = progress > 0f && barProgress <= progress
          Box(
            modifier = Modifier
              .weight(1f)
              .height((20.dp * heightFraction).coerceAtLeast(4.dp))
              .clip(RoundedCornerShape(2.dp))
              .background(
                if (isFilled) {
                  MaterialTheme.colorScheme.primary
                } else {
                  KhataVaaniTheme.colors.mutedForeground.copy(alpha = 0.35f)
                },
              ),
          )
        }
      }

      Text(
        text = formatAudioDuration(displaySeconds),
        style = MaterialTheme.typography.bodySmall.copy(
          fontFamily = FigtreeFontFamily,
          fontFeatureSettings = "tnum",
          fontSize = 12.sp,
        ),
        color = KhataVaaniTheme.colors.mutedForeground,
        modifier = Modifier.width(34.dp),
      )
    }
  }
}

private fun formatAudioDuration(totalSeconds: Int): String {
  val safe = totalSeconds.coerceAtLeast(0)
  val mins = safe / 60
  val secs = safe % 60
  return "$mins:${secs.toString().padStart(2, '0')}"
}
