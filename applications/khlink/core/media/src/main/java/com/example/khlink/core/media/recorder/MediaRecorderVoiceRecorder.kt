package com.example.khlink.core.media.recorder

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import com.example.khlink.core.media.waveform.VoiceWaveformGenerator
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Запись голоса через [MediaRecorder] в контейнер MPEG-4/AAC.
 *
 * Пока идёт запись, каждые 50 мс читается `maxAmplitude`, нормализуется в 0..1
 * и складывается в историю для live-волны и итогового waveform сообщения.
 */
@Singleton
class MediaRecorderVoiceRecorder @Inject constructor(
    @ApplicationContext private val context: Context
) : VoiceRecorder {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val lock = Any()
    private val samplesLock = Any()

    private val _isRecording = MutableStateFlow(false)
    override val isRecording = _isRecording.asStateFlow()

    private val _progress = MutableStateFlow(RecordingProgress())
    override val progress = _progress.asStateFlow()

    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var pollJob: Job? = null
    private var startedAtElapsed: Long = 0L
    private var startedAtWall: Long = 0L
    private val rawAmplitudes = ArrayList<Float>()

    override fun start(): Result<Unit> = synchronized(lock) {
        if (_isRecording.value) return Result.success(Unit)

        val granted = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) {
            return Result.failure(IllegalStateException("Нужен доступ к микрофону"))
        }

        val dir = File(context.cacheDir, "voice").apply { mkdirs() }
        val file = File(dir, "voice_${System.currentTimeMillis()}.m4a")
        val created = createRecorder()
        try {
            created.setAudioSource(MediaRecorder.AudioSource.MIC)
            created.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            created.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            created.setAudioEncodingBitRate(64_000)
            created.setAudioSamplingRate(44_100)
            created.setOutputFile(file.absolutePath)
            created.prepare()
            created.start()
        } catch (e: Exception) {
            runCatching { created.release() }
            runCatching { file.delete() }
            return Result.failure(IllegalStateException("Не удалось начать запись"))
        }

        recorder = created
        outputFile = file
        startedAtElapsed = SystemClock.elapsedRealtime()
        startedAtWall = System.currentTimeMillis()
        synchronized(samplesLock) {
            rawAmplitudes.clear()
            rawAmplitudes += 0.06f
        }
        _progress.value = RecordingProgress(0L, listOf(0.06f))
        _isRecording.value = true
        startPolling(created)
        Result.success(Unit)
    }

    private fun startPolling(activeRecorder: MediaRecorder) {
        pollJob?.cancel()
        pollJob = scope.launch {
            while (isActive && _isRecording.value) {
                val raw = runCatching { activeRecorder.maxAmplitude }.getOrDefault(0)
                val normalized = (raw.coerceAtLeast(0) / 32767f).let { value ->
                    (0.06f + value * 0.94f).coerceIn(0.06f, 1f)
                }
                val elapsed = SystemClock.elapsedRealtime() - startedAtElapsed
                val recent = synchronized(samplesLock) {
                    rawAmplitudes += normalized
                    rawAmplitudes.takeLast(MAX_LIVE_BARS)
                }
                _progress.value = RecordingProgress(elapsed, recent)
                delay(50)
            }
        }
    }

    override fun stop(): Result<VoiceRecording> = synchronized(lock) {
        val active = recorder ?: return Result.failure(IllegalStateException("Запись не активна"))
        if (!_isRecording.value) return Result.failure(IllegalStateException("Запись не активна"))

        _isRecording.value = false
        pollJob?.cancel()
        pollJob = null
        val elapsed = (SystemClock.elapsedRealtime() - startedAtElapsed).coerceAtLeast(0L)
        val file = outputFile
        val samples = synchronized(samplesLock) { rawAmplitudes.toList() }

        val stopped = runCatching { active.stop() }
        runCatching { active.release() }
        recorder = null
        outputFile = null

        if (stopped.isFailure) {
            runCatching { file?.delete() }
            _progress.value = RecordingProgress()
            return Result.failure(IllegalStateException("Слишком короткая запись"))
        }
        if (elapsed < MIN_DURATION_MS) {
            runCatching { file?.delete() }
            _progress.value = RecordingProgress()
            return Result.failure(IllegalStateException("Слишком короткая запись"))
        }

        val bytes = runCatching { file?.takeIf { it.exists() }?.readBytes() }.getOrNull()
        runCatching { file?.delete() }
        if (bytes == null || bytes.isEmpty()) {
            _progress.value = RecordingProgress()
            return Result.failure(IllegalStateException("Не удалось сохранить запись"))
        }

        val waveform = VoiceWaveformGenerator.normalize(samples)
        val fileName = "voice_${startedAtWall.coerceAtLeast(1L)}.m4a"
        _progress.value = RecordingProgress()
        Result.success(
            VoiceRecording(
                fileName = fileName,
                mimeType = "audio/x-m4a",
                bytes = bytes,
                durationMs = elapsed,
                amplitudes = waveform
            )
        )
    }

    override fun cancel() {
        synchronized(lock) {
            _isRecording.value = false
            pollJob?.cancel()
            pollJob = null
            val active = recorder
            recorder = null
            runCatching { active?.stop() }
            runCatching { active?.release() }
            runCatching { outputFile?.delete() }
            outputFile = null
            _progress.value = RecordingProgress()
        }
    }

    @Suppress("DEPRECATION")
    private fun createRecorder(): MediaRecorder =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            MediaRecorder()
        }

    private companion object {
        const val MIN_DURATION_MS = 500L
        const val MAX_LIVE_BARS = 64
    }
}
