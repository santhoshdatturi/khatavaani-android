package khatavaani.core.ui.voice

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class AudioRecorderController(
  private val context: Context,
  private val scope: CoroutineScope,
) {
  var isRecording by mutableStateOf(false)
    private set
  var durationSeconds by mutableIntStateOf(0)
    private set
  var audioLevel by mutableFloatStateOf(0f)
    private set
  var recorderError by mutableStateOf<String?>(null)
    private set

  private var recorder: MediaRecorder? = null
  private var outputFile: File? = null
  private var meterJob: Job? = null

  fun start() {
    if (isRecording) return
    recorderError = null
    val file = File(context.cacheDir, "kv_voice_${System.currentTimeMillis()}.m4a")
    val instance = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      MediaRecorder(context)
    } else {
      @Suppress("DEPRECATION")
      MediaRecorder()
    }
    try {
      instance.apply {
        setAudioSource(MediaRecorder.AudioSource.MIC)
        setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        setAudioEncodingBitRate(64_000)
        setAudioSamplingRate(16_000)
        setOutputFile(file.absolutePath)
        prepare()
        start()
      }
      recorder = instance
      outputFile = file
      isRecording = true
      durationSeconds = 0
      audioLevel = 0f

      meterJob?.cancel()
      meterJob = scope.launch {
        val startedAt = System.currentTimeMillis()
        while (isActive && isRecording) {
          durationSeconds = ((System.currentTimeMillis() - startedAt) / 1000L).toInt()
          val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
          audioLevel = (amp / 18_000f).coerceIn(0.1f, 1f)
          delay(120L)
        }
      }
    } catch (e: Exception) {
      runCatching { instance.release() }
      runCatching { file.delete() }
      recorder = null
      outputFile = null
      isRecording = false
      recorderError = "Could not start microphone recording."
    }
  }

  fun stopAndReadBytes(): Pair<ByteArray, Int>? {
    if (!isRecording) return null
    val capturedDuration = durationSeconds
    meterJob?.cancel()
    meterJob = null
    isRecording = false
    audioLevel = 0f

    val file = outputFile
    outputFile = null
    val instance = recorder
    recorder = null

    return try {
      instance?.stop()
      instance?.release()
      val bytes = file?.takeIf { it.exists() }?.readBytes()
      file?.delete()
      if (bytes != null && bytes.isNotEmpty()) {
        bytes to capturedDuration
      } else {
        recorderError = "Audio recording was empty."
        null
      }
    } catch (e: Exception) {
      runCatching { instance?.release() }
      runCatching { file?.delete() }
      recorderError = "Recording stopped too quickly. Please speak clearly."
      null
    }
  }

  fun cancel() {
    meterJob?.cancel()
    meterJob = null
    isRecording = false
    durationSeconds = 0
    audioLevel = 0f
    runCatching { recorder?.stop() }
    runCatching { recorder?.release() }
    recorder = null
    runCatching { outputFile?.delete() }
    outputFile = null
  }

  fun clearError() {
    recorderError = null
  }
}

@Composable
fun rememberAudioRecorderController(): AudioRecorderController {
  val context = LocalContext.current.applicationContext
  val scope = rememberCoroutineScope()
  val controller = remember(context) { AudioRecorderController(context, scope) }
  DisposableEffect(controller) {
    onDispose { controller.cancel() }
  }
  return controller
}
