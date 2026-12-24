package com.example.core

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

data class AudioTrackItem(
    val id: String,
    val title: String,
    val artist: String,
    val durationLabel: String,
    val accentHex: Long,
    val baseFreqHz: Double = 220.0,
    val isLocalFile: Boolean = false,
    val uriString: String? = null,
    val mode: String = "synth",
)

data class AudioPlaybackState(
    val queue: List<AudioTrackItem>,
    val currentIndex: Int = 0,
    val isPlaying: Boolean = false,
    val positionSec: Int = 0,
    val durationSec: Int = 180,
    val waveformSamples: List<Float> = List(28) { 0.15f },
)

class AudioSynthEngine(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null

    private val defaultQueue = listOf(
        AudioTrackItem(
            id = "synth_aurora",
            title = "Aurora Kernel",
            artist = "jiskii Synth Lab",
            durationLabel = "LOOP",
            accentHex = 0xFF00D2FF,
            baseFreqHz = 196.0,
            mode = "ambient",
        ),
        AudioTrackItem(
            id = "synth_nethunter",
            title = "Obsidian Pulse",
            artist = "HUNRUTECH Audio",
            durationLabel = "LOOP",
            accentHex = 0xFF10B981,
            baseFreqHz = 146.83,
            mode = "arp",
        ),
        AudioTrackItem(
            id = "synth_midnight",
            title = "Terminal Rain",
            artist = "Hunter zen RU",
            durationLabel = "LOOP",
            accentHex = 0xFFA855F7,
            baseFreqHz = 164.81,
            mode = "pad",
        ),
    )

    private val _state = MutableStateFlow(AudioPlaybackState(queue = defaultQueue))
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun togglePlayPause() {
        if (_state.value.isPlaying) pause() else playCurrent()
    }

    fun selectTrack(index: Int) {
        val q = _state.value.queue
        if (q.isEmpty()) return
        val safeIdx = index.coerceIn(0, q.lastIndex)
        stopAllPlayback()
        _state.value = _state.value.copy(currentIndex = safeIdx, positionSec = 0)
        playCurrent()
    }

    fun nextTrack() {
        val q = _state.value.queue
        if (q.isEmpty()) return
        selectTrack((_state.value.currentIndex + 1) % q.size)
    }

    fun prevTrack() {
        val q = _state.value.queue
        if (q.isEmpty()) return
        val nextIdx = if (_state.value.currentIndex - 1 < 0) q.lastIndex else _state.value.currentIndex - 1
        selectTrack(nextIdx)
    }

    fun addLocalAudio(uri: Uri, displayName: String) {
        val item = AudioTrackItem(
            id = "file_${uri.hashCode()}",
            title = displayName.substringBeforeLast('.').ifBlank { "Local Audio" },
            artist = "Local Device File",
            durationLabel = "FILE",
            accentHex = 0xFFF59E0B,
            isLocalFile = true,
            uriString = uri.toString(),
        )
        val updated = _state.value.queue + item
        _state.value = _state.value.copy(queue = updated)
        selectTrack(updated.lastIndex)
    }

    fun pause() {
        stopAllPlayback()
        _state.value = _state.value.copy(
            isPlaying = false,
            waveformSamples = List(28) { 0.12f },
        )
    }

    private fun playCurrent() {
        val item = _state.value.queue.getOrNull(_state.value.currentIndex) ?: return
        stopAllPlayback()
        if (item.isLocalFile && !item.uriString.isNullOrBlank()) {
            runCatching {
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build()
                    )
                    setDataSource(context, Uri.parse(item.uriString))
                    prepare()
                    setOnCompletionListener { nextTrack() }
                    start()
                }
                mediaPlayer = mp
                _state.value = _state.value.copy(
                    isPlaying = true,
                    durationSec = (mp.duration / 1000).coerceAtLeast(1),
                )
                startProgressPoller()
            }.onFailure {
                _state.value = _state.value.copy(isPlaying = false)
            }
        } else {
            startSynthLoop(item)
        }
    }

    private fun startProgressPoller() {
        synthJob = scope.launch {
            var tick = 0
            while (isActive && mediaPlayer != null) {
                val mp = mediaPlayer ?: break
                val pos = runCatching { mp.currentPosition / 1000 }.getOrDefault(0)
                val wave = List(28) { i ->
                    val phase = (tick * 0.45 + i * 0.52)
                    (0.22 + 0.65 * kotlin.math.abs(sin(phase))).toFloat().coerceIn(0.08f, 0.96f)
                }
                _state.value = _state.value.copy(positionSec = pos, waveformSamples = wave)
                tick++
                kotlinx.coroutines.delay(140L)
            }
        }
    }

    private fun startSynthLoop(item: AudioTrackItem) {
        val sampleRate = 22050
        val chunkFrames = 2048
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
        ).coerceAtLeast(chunkFrames * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        audioTrack = track
        runCatching { track.play() }
        _state.value = _state.value.copy(isPlaying = true, positionSec = 0, durationSec = 0)

        synthJob = scope.launch {
            val buffer = ShortArray(chunkFrames)
            var sampleIndex = 0L
            var secAccum = 0L
            val intervals = when (item.mode) {
                "arp" -> doubleArrayOf(1.0, 1.189, 1.498, 1.782, 1.498, 1.189)
                "pad" -> doubleArrayOf(1.0, 1.26, 1.498, 1.335)
                else -> doubleArrayOf(1.0, 1.335, 1.498, 1.888)
            }
            var phase1 = 0.0
            var phase2 = 0.0

            while (isActive) {
                val step = ((sampleIndex / (sampleRate / 2)).toInt()) % intervals.size
                val root = item.baseFreqHz * intervals[step]
                val harmonic = root * if (item.mode == "arp") 2.0 else 1.5
                val inc1 = 2.0 * PI * root / sampleRate
                val inc2 = 2.0 * PI * harmonic / sampleRate
                val wavePreview = FloatArray(28)

                for (i in 0 until chunkFrames) {
                    val lfo = 0.7 + 0.3 * sin(2.0 * PI * 0.25 * sampleIndex / sampleRate)
                    val s = (sin(phase1) * 0.55 + sin(phase2) * 0.25) * lfo * 0.35
                    buffer[i] = (s * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                    if (i % (chunkFrames / 28) == 0) {
                        val wi = (i / (chunkFrames / 28)).coerceIn(0, 27)
                        wavePreview[wi] = (kotlin.math.abs(s) * 2.4 + 0.14).toFloat().coerceIn(0.08f, 0.96f)
                    }
                    phase1 += inc1
                    phase2 += inc2
                    sampleIndex++
                }
                runCatching { track.write(buffer, 0, chunkFrames) }
                secAccum += chunkFrames
                val posSec = (secAccum / sampleRate).toInt()
                _state.value = _state.value.copy(
                    positionSec = posSec,
                    waveformSamples = wavePreview.toList(),
                )
            }
        }
    }

    private fun stopAllPlayback() {
        synthJob?.cancel()
        synthJob = null
        runCatching {
            audioTrack?.stop()
            audioTrack?.release()
        }
        audioTrack = null
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
    }

    fun release() {
        stopAllPlayback()
    }
}
