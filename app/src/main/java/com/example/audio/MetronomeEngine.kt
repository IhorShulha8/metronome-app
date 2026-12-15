package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Process
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.data.ChainSegment
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt

/**
 * Sample-accurate 44.1 kHz continuous PCM metronome engine.
 *
 * Timing is driven directly by sample counts written to AudioTrack rather than
 * coroutine delays, ensuring sub-millisecond stability, click-free live BPM edits,
 * and exact phase integration across linear speed-transition chains.
 */
class MetronomeEngine(
    context: Context,
    private val synthesizer: ClickSynthesizer = ClickSynthesizer()
) {
    companion object {
        private const val TAG = "MetronomeEngine"
        private const val SAMPLE_RATE = ClickSynthesizer.SAMPLE_RATE
        private const val CHUNK_SAMPLES = 512 // ~11.6 ms per render block (~86 Hz UI update)
        private const val MAX_ACTIVE_VOICES = 6
    }

    private class ActiveVoice(
        var buffer: ShortArray? = null,
        var index: Int = 0
    )

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null

    private val _state = MutableStateFlow(MetronomeState())
    val state: StateFlow<MetronomeState> = _state.asStateFlow()

    private val _beatPulse = MutableStateFlow(0)
    val beatPulse: StateFlow<Int> = _beatPulse.asStateFlow()

    private val running = AtomicBoolean(false)
    private var renderThread: Thread? = null
    private val controlLock = Any()

    // Live mutable playback parameters updated safely from UI thread
    @Volatile private var liveSingleBpm: Int = 120
    @Volatile private var liveBeatsPerMeasure: Int = 4
    @Volatile private var activeTimbre: SoundTimbre = SoundTimbre.TONE_3
    @Volatile private var hapticEnabled: Boolean = false
    @Volatile private var liveLoopChain: Boolean = false

    fun updateLiveSingleBpm(bpm: Int) {
        liveSingleBpm = bpm.coerceIn(20, 300)
    }

    fun updateLiveTimeSignature(beats: Int) {
        liveBeatsPerMeasure = beats.coerceIn(1, 12)
    }

    fun updateTimbre(timbre: SoundTimbre) {
        activeTimbre = timbre
    }

    fun updateHapticEnabled(enabled: Boolean) {
        hapticEnabled = enabled
    }

    fun updateLoopChain(loop: Boolean) {
        liveLoopChain = loop
    }

    fun playTestClick() {
        synthesizer.playTestClick(activeTimbre)
        if (hapticEnabled) triggerHaptic()
    }

    fun startSingle(
        bpm: Int,
        durationSeconds: Int,
        beatsPerMeasure: Int
    ) {
        synchronized(controlLock) {
            stopInternal()
            val clampedBpm = bpm.coerceIn(20, 300)
            val clampedBeats = beatsPerMeasure.coerceIn(1, 12)
            val clampedDuration = durationSeconds.coerceAtLeast(0)

            liveSingleBpm = clampedBpm
            liveBeatsPerMeasure = clampedBeats

            _state.value = MetronomeState(
                isPlaying = true,
                mode = MetronomeMode.SINGLE,
                currentBpm = clampedBpm,
                exactBpm = clampedBpm.toFloat(),
                pendulumAngle = -1f,
                elapsedSeconds = 0f,
                totalSeconds = clampedDuration.toFloat(),
                currentSegmentIndex = 0,
                totalSegments = 1,
                currentBeatInMeasure = 1,
                beatsPerMeasure = clampedBeats,
                isTransitionPhase = false
            )

            launchAudioLoop(
                mode = MetronomeMode.SINGLE,
                singleDurationSeconds = clampedDuration,
                chainSegments = emptyList(),
                initialBpm = clampedBpm
            )
        }
    }

    fun startChain(
        segments: List<ChainSegment>,
        beatsPerMeasure: Int,
        loopChain: Boolean
    ) {
        if (segments.isEmpty()) return
        synchronized(controlLock) {
            stopInternal()
            val epochs = TimelineCompiler.compile(segments)
            if (epochs.isEmpty()) return

            val totalSec = epochs.last().endTime
            val firstBpm = segments.first().tempo.coerceIn(20, 300)
            val clampedBeats = beatsPerMeasure.coerceIn(1, 12)

            liveBeatsPerMeasure = clampedBeats
            liveLoopChain = loopChain

            _state.value = MetronomeState(
                isPlaying = true,
                mode = MetronomeMode.CHAIN,
                currentBpm = firstBpm,
                exactBpm = firstBpm.toFloat(),
                pendulumAngle = -1f,
                elapsedSeconds = 0f,
                totalSeconds = totalSec,
                currentSegmentIndex = 0,
                totalSegments = segments.size,
                currentBeatInMeasure = 1,
                beatsPerMeasure = clampedBeats,
                isTransitionPhase = false
            )

            launchAudioLoop(
                mode = MetronomeMode.CHAIN,
                singleDurationSeconds = 0,
                chainSegments = segments,
                initialBpm = firstBpm
            )
        }
    }

    fun stop() {
        synchronized(controlLock) {
            stopInternal()
        }
    }

    fun release() {
        stop()
    }

    private fun stopInternal() {
        running.set(false)
        val threadToJoin = renderThread
        renderThread = null
        if (threadToJoin != null && threadToJoin !== Thread.currentThread()) {
            try {
                threadToJoin.join(600)
            } catch (_: InterruptedException) {
            }
        }
        abandonAudioFocus()
        _state.update {
            it.copy(
                isPlaying = false,
                currentBeatInMeasure = 0,
                pendulumAngle = 0f,
                isTransitionPhase = false
            )
        }
    }

    private fun launchAudioLoop(
        mode: MetronomeMode,
        singleDurationSeconds: Int,
        chainSegments: List<ChainSegment>,
        initialBpm: Int
    ) {
        val epochs = if (mode == MetronomeMode.CHAIN) TimelineCompiler.compile(chainSegments) else emptyList()
        val totalChainSeconds = epochs.lastOrNull()?.endTime?.toDouble() ?: 0.0

        running.set(true)
        requestAudioFocus()

        val thread = Thread({
            try {
                Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
            } catch (_: Throwable) {
            }

            var track: AudioTrack? = null
            try {
                val minBufBytes = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
                val bufferBytes = maxOf(minBufBytes, CHUNK_SAMPLES * 2 * 4)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.setVolume(AudioTrack.getMaxVolume())

                val voices = Array(MAX_ACTIVE_VOICES) { ActiveVoice() }
                val chunk = ShortArray(CHUNK_SAMPLES)

                var elapsedSamples = 0L
                var beatPhase = 0.0
                var beatInMeasure = 1
                var swingParity = 0 // 0 = swinging left->right, 1 = right->left
                var currentBpm = initialBpm.toDouble()
                var currentSegIdx = 0
                var currentIsTransition = false
                var finished = false

                fun triggerVoice() {
                    val sampleBuf = synthesizer.getWaveform(activeTimbre)
                    // Prefer an empty voice slot; otherwise recycle the oldest voice
                    var slot = voices.firstOrNull { it.buffer == null }
                    if (slot == null) {
                        slot = voices.maxBy { it.index }
                    }
                    slot.buffer = sampleBuf
                    slot.index = 0
                }

                // Trigger Beat #1 right at sample 0!
                triggerVoice()
                _beatPulse.update { it + 1 }
                if (hapticEnabled) triggerHaptic()

                fun renderChunk(): Int {
                    var rendered = 0
                    val meter = liveBeatsPerMeasure.coerceIn(1, 12)

                    for (i in 0 until CHUNK_SAMPLES) {
                        if (!running.get()) break

                        val tSec = elapsedSamples.toDouble() / SAMPLE_RATE

                        // Check session completion & compute instantaneous BPM
                        if (mode == MetronomeMode.SINGLE) {
                            if (singleDurationSeconds > 0 && tSec >= singleDurationSeconds.toDouble()) {
                                finished = true
                                break
                            }
                            currentBpm = liveSingleBpm.toDouble()
                            currentSegIdx = 0
                            currentIsTransition = false
                        } else {
                            if (totalChainSeconds <= 0.0) {
                                finished = true
                                break
                            }
                            val evalTime = if (liveLoopChain) {
                                tSec % totalChainSeconds
                            } else {
                                if (tSec >= totalChainSeconds) {
                                    finished = true
                                    break
                                }
                                tSec
                            }
                            val eval = TimelineCompiler.evaluateAt(evalTime, epochs, initialBpm)
                            currentBpm = eval.bpm
                            currentSegIdx = eval.segmentIndex
                            currentIsTransition = eval.isTransition
                        }

                        // Advance phase for all samples after sample 0
                        if (elapsedSamples > 0L) {
                            beatPhase += (currentBpm / 60.0) / SAMPLE_RATE
                            if (beatPhase >= 1.0) {
                                beatPhase -= 1.0
                                beatInMeasure = (beatInMeasure % meter) + 1
                                swingParity = 1 - swingParity
                                triggerVoice()
                                _beatPulse.update { it + 1 }
                                if (hapticEnabled) triggerHaptic()
                            }
                        }

                        // Mix active click voices cleanly without clipping
                        var mix = 0
                        for (v in voices) {
                            val buf = v.buffer
                            if (buf != null) {
                                mix += buf[v.index].toInt()
                                v.index++
                                if (v.index >= buf.size) {
                                    v.buffer = null
                                    v.index = 0
                                }
                            }
                        }
                        chunk[i] = mix.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                        elapsedSamples++
                        rendered++
                    }
                    return rendered
                }

                // Pre-fill initial frames (Beat #1 at sample 0) non-blocking before play()
                val prefillFrames = minOf(CHUNK_SAMPLES * 2, bufferBytes / 4).coerceAtLeast(CHUNK_SAMPLES)
                var prefilled = 0
                while (prefilled < prefillFrames && running.get() && !finished) {
                    val count = renderChunk()
                    if (count > 0) {
                        val written = track.write(chunk, 0, count, AudioTrack.WRITE_NON_BLOCKING)
                        if (written <= 0) break
                        prefilled += written
                    } else {
                        break
                    }
                }

                if (running.get()) {
                    track.play()
                    Log.d(TAG, "Sample-accurate AudioTrack started (mode=$mode, bufferBytes=$bufferBytes)")
                }

                // Main render loop
                while (running.get() && !finished) {
                    val count = renderChunk()
                    if (count > 0) {
                        val written = track.write(chunk, 0, count, AudioTrack.WRITE_BLOCKING)
                        if (written < 0) {
                            Log.e(TAG, "AudioTrack write error: $written")
                            break
                        }
                    }

                    val rawElapsedSec = elapsedSamples.toFloat() / SAMPLE_RATE.toFloat()
                    val displayElapsed = if (mode == MetronomeMode.CHAIN && liveLoopChain && totalChainSeconds > 0.0) {
                        (rawElapsedSec % totalChainSeconds.toFloat())
                    } else {
                        rawElapsedSec
                    }
                    val angle = (-cos(PI * (swingParity + beatPhase))).toFloat()

                    _state.update {
                        it.copy(
                            isPlaying = true,
                            mode = mode,
                            currentBpm = currentBpm.roundToInt().coerceIn(20, 300),
                            exactBpm = currentBpm.toFloat(),
                            pendulumAngle = angle,
                            elapsedSeconds = displayElapsed,
                            totalSeconds = if (mode == MetronomeMode.CHAIN) totalChainSeconds.toFloat() else singleDurationSeconds.toFloat(),
                            currentSegmentIndex = currentSegIdx,
                            totalSegments = if (mode == MetronomeMode.CHAIN) chainSegments.size else 1,
                            currentBeatInMeasure = beatInMeasure,
                            beatsPerMeasure = liveBeatsPerMeasure,
                            isTransitionPhase = currentIsTransition
                        )
                    }
                }

                // Let final click tail finish briefly if ended naturally
                if (finished && running.get()) {
                    val tailSilence = ShortArray(CHUNK_SAMPLES)
                    track.write(tailSilence, 0, tailSilence.size, AudioTrack.WRITE_BLOCKING)
                }
            } catch (e: Exception) {
                Log.e(TAG, "Error in sample-accurate audio loop", e)
            } finally {
                running.set(false)
                try {
                    track?.pause()
                    track?.flush()
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
                abandonAudioFocus()
                _state.update {
                    it.copy(
                        isPlaying = false,
                        currentBeatInMeasure = 0,
                        pendulumAngle = 0f,
                        isTransitionPhase = false
                    )
                }
            }
        }, "MetronomeAudioClock")

        renderThread = thread
        thread.start()
    }

    private fun requestAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
                val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(attrs)
                    .setWillPauseWhenDucked(false)
                    .build()
                audioFocusRequest = req
                audioManager.requestAudioFocus(req)
            } else {
                @Suppress("DEPRECATION")
                audioManager.requestAudioFocus(
                    null,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
                )
            }
        } catch (e: Exception) {
            Log.w(TAG, "AudioFocus request warning", e)
        }
    }

    private fun abandonAudioFocus() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                audioFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
                audioFocusRequest = null
            } else {
                @Suppress("DEPRECATION")
                audioManager.abandonAudioFocus(null)
            }
        } catch (_: Exception) {
        }
    }

    private fun triggerHaptic() {
        try {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                vm?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            } ?: return

            if (!vibrator.hasVibrator()) return
            val durationMs = 10L
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(durationMs, 140))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(durationMs)
            }
        } catch (_: Exception) {
        }
    }
}
