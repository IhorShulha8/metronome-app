package com.example.ui

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.MetronomeEngine
import com.example.audio.MetronomeMode
import com.example.audio.MetronomeState
import com.example.audio.SoundTimbre
import com.example.audio.TimelineCompiler
import com.example.data.ChainPreset
import com.example.data.ChainSegment
import com.example.data.MetronomeDatabase
import com.example.data.MetronomeRepository
import com.example.data.SinglePreset
import com.example.data.parseSegmentsString
import com.example.data.serializeSegments
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class MetronomeViewModel(application: Application) : AndroidViewModel(application) {
    private val database = MetronomeDatabase.getDatabase(application)
    private val repository = MetronomeRepository(database.metronomeDao())
    private val audioManager = application.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val metronomeEngine = MetronomeEngine(application)

    val metronomeState: StateFlow<MetronomeState> = metronomeEngine.state
    val beatPulse: StateFlow<Int> = metronomeEngine.beatPulse

    // Active tab mode (Single Source of Truth for Play/Stop button)
    private val _activeMode = MutableStateFlow(MetronomeMode.SINGLE)
    val activeMode: StateFlow<MetronomeMode> = _activeMode.asStateFlow()

    // Single mode configuration
    private val _singleBpm = MutableStateFlow(120)
    val singleBpm: StateFlow<Int> = _singleBpm.asStateFlow()

    private val _singleDuration = MutableStateFlow(0) // 0 = infinite
    val singleDuration: StateFlow<Int> = _singleDuration.asStateFlow()

    private val _singleTimeSignature = MutableStateFlow(4)
    val singleTimeSignature: StateFlow<Int> = _singleTimeSignature.asStateFlow()

    // Chain mode configuration (2 to 5 segments)
    private val _chainSegments = MutableStateFlow(
        listOf(
            ChainSegment(tempo = 80, durationSeconds = 10, transitionSeconds = 5),
            ChainSegment(tempo = 120, durationSeconds = 12, transitionSeconds = 6),
            ChainSegment(tempo = 160, durationSeconds = 15, transitionSeconds = 0)
        )
    )
    val chainSegments: StateFlow<List<ChainSegment>> = _chainSegments.asStateFlow()

    private val _chainTimeSignature = MutableStateFlow(4)
    val chainTimeSignature: StateFlow<Int> = _chainTimeSignature.asStateFlow()

    private val _loopChain = MutableStateFlow(false)
    val loopChain: StateFlow<Boolean> = _loopChain.asStateFlow()

    // Audio & tactile preferences
    private val _selectedTimbre = MutableStateFlow(SoundTimbre.TONE_3)
    val selectedTimbre: StateFlow<SoundTimbre> = _selectedTimbre.asStateFlow()

    private val _hapticEnabled = MutableStateFlow(false)
    val hapticEnabled: StateFlow<Boolean> = _hapticEnabled.asStateFlow()

    val maxStreamVolume: Int = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    private val _currentStreamVolume = MutableStateFlow(audioManager.getStreamVolume(AudioManager.STREAM_MUSIC))
    val currentStreamVolume: StateFlow<Int> = _currentStreamVolume.asStateFlow()

    // Presets from Room
    val singlePresets: StateFlow<List<SinglePreset>> = repository.allSinglePresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chainPresets: StateFlow<List<ChainPreset>> = repository.allChainPresets
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Status toast feedback
    private val _uiFeedbackMessage = MutableStateFlow<String?>(null)
    val uiFeedbackMessage: StateFlow<String?> = _uiFeedbackMessage.asStateFlow()

    // Tap tempo timestamps
    private val tapTimestamps = ArrayDeque<Long>()

    fun selectMode(mode: MetronomeMode) {
        if (_activeMode.value != mode) {
            metronomeEngine.stop()
            _activeMode.value = mode
        }
    }

    fun togglePlayback() {
        refreshVolume()
        if (metronomeState.value.isPlaying) {
            stopMetronome()
        } else {
            when (_activeMode.value) {
                MetronomeMode.SINGLE -> startSingleMetronome()
                MetronomeMode.CHAIN -> startChainMetronome()
            }
        }
    }

    fun startSingleMetronome() {
        refreshVolume()
        _activeMode.value = MetronomeMode.SINGLE
        metronomeEngine.updateTimbre(_selectedTimbre.value)
        metronomeEngine.updateHapticEnabled(_hapticEnabled.value)
        metronomeEngine.startSingle(
            bpm = _singleBpm.value,
            durationSeconds = _singleDuration.value,
            beatsPerMeasure = _singleTimeSignature.value
        )
    }

    fun startChainMetronome() {
        refreshVolume()
        _activeMode.value = MetronomeMode.CHAIN
        val sanitized = sanitizeChain(_chainSegments.value)
        _chainSegments.value = sanitized
        val totalSec = TimelineCompiler.totalDurationSeconds(sanitized)
        if (totalSec <= 0f) {
            showFeedback("Додайте тривалість хоча б одному сегменту")
            return
        }
        metronomeEngine.updateTimbre(_selectedTimbre.value)
        metronomeEngine.updateHapticEnabled(_hapticEnabled.value)
        metronomeEngine.startChain(
            segments = sanitized,
            beatsPerMeasure = _chainTimeSignature.value,
            loopChain = _loopChain.value
        )
    }

    fun stopMetronome() {
        metronomeEngine.stop()
    }

    // Single settings
    fun updateSingleBpm(bpm: Int) {
        val clamped = bpm.coerceIn(20, 300)
        _singleBpm.value = clamped
        metronomeEngine.updateLiveSingleBpm(clamped)
    }

    fun updateSingleDuration(sec: Int) {
        _singleDuration.value = sec.coerceIn(0, 3600)
    }

    fun updateSingleTimeSignature(beats: Int) {
        val clamped = beats.coerceIn(2, 7)
        _singleTimeSignature.value = clamped
        if (_activeMode.value == MetronomeMode.SINGLE) {
            metronomeEngine.updateLiveTimeSignature(clamped)
        }
    }

    fun tapTempo() {
        val now = SystemClock.elapsedRealtime()
        if (tapTimestamps.isNotEmpty() && now - tapTimestamps.last() > 2500L) {
            tapTimestamps.clear()
        }
        tapTimestamps.addLast(now)
        while (tapTimestamps.size > 5) {
            tapTimestamps.removeFirst()
        }
        if (tapTimestamps.size >= 2) {
            val totalSpan = tapTimestamps.last() - tapTimestamps.first()
            val intervals = tapTimestamps.size - 1
            if (totalSpan > 0) {
                val avgIntervalMs = totalSpan.toDouble() / intervals
                val calculatedBpm = (60_000.0 / avgIntervalMs).roundToInt().coerceIn(20, 300)
                updateSingleBpm(calculatedBpm)
            }
        }
        if (!metronomeState.value.isPlaying) {
            metronomeEngine.playTestClick()
        }
    }

    // Chain settings
    fun updateChainTimeSignature(beats: Int) {
        val clamped = beats.coerceIn(2, 7)
        _chainTimeSignature.value = clamped
        if (_activeMode.value == MetronomeMode.CHAIN) {
            metronomeEngine.updateLiveTimeSignature(clamped)
        }
    }

    fun updateLoopChain(loop: Boolean) {
        _loopChain.value = loop
        metronomeEngine.updateLoopChain(loop)
    }

    fun addSegment() {
        val current = _chainSegments.value
        if (current.size >= 5) {
            showFeedback("Максимум 5 сегментів у ланцюгу")
            return
        }
        val last = current.lastOrNull() ?: ChainSegment(120, 10, 5)
        val updated = current.mapIndexed { idx, seg ->
            if (idx == current.lastIndex && seg.transitionSeconds == 0) {
                seg.copy(transitionSeconds = 5)
            } else {
                seg
            }
        }
        val nextSeg = ChainSegment(
            tempo = (last.tempo + 20).coerceIn(20, 300),
            durationSeconds = last.durationSeconds.coerceIn(1, 120),
            transitionSeconds = 0
        )
        _chainSegments.value = sanitizeChain(updated + nextSeg)
        showFeedback("Додано сегмент #${_chainSegments.value.size}")
    }

    fun removeSegment(index: Int) {
        val current = _chainSegments.value
        if (current.size <= 2) {
            showFeedback("У ланцюгу має бути щонайменше 2 сегменти")
            return
        }
        if (index !in current.indices) return
        val mutable = current.toMutableList()
        mutable.removeAt(index)
        _chainSegments.value = sanitizeChain(mutable)
        showFeedback("Сегмент видалено")
    }

    fun updateSegment(
        index: Int,
        tempo: Int? = null,
        durationSeconds: Int? = null,
        transitionSeconds: Int? = null
    ) {
        val current = _chainSegments.value
        if (index !in current.indices) return
        val updated = current.mapIndexed { idx, seg ->
            if (idx == index) {
                seg.copy(
                    tempo = (tempo ?: seg.tempo).coerceIn(20, 300),
                    durationSeconds = (durationSeconds ?: seg.durationSeconds).coerceIn(1, 180),
                    transitionSeconds = if (idx == current.lastIndex) {
                        0
                    } else {
                        (transitionSeconds ?: seg.transitionSeconds).coerceIn(0, 60)
                    }
                )
            } else {
                seg
            }
        }
        _chainSegments.value = updated
    }

    private fun sanitizeChain(segments: List<ChainSegment>): List<ChainSegment> {
        return segments.mapIndexed { idx, seg ->
            seg.copy(
                tempo = seg.tempo.coerceIn(20, 300),
                durationSeconds = seg.durationSeconds.coerceIn(1, 180),
                transitionSeconds = if (idx == segments.lastIndex) 0 else seg.transitionSeconds.coerceIn(0, 60)
            )
        }
    }

    // Audio controls
    fun selectTimbre(timbre: SoundTimbre) {
        _selectedTimbre.value = timbre
        metronomeEngine.updateTimbre(timbre)
        if (!metronomeState.value.isPlaying) {
            refreshVolume()
            metronomeEngine.playTestClick()
        }
    }

    fun toggleHaptic(enabled: Boolean) {
        _hapticEnabled.value = enabled
        metronomeEngine.updateHapticEnabled(enabled)
    }

    fun playTestClick() {
        refreshVolume()
        metronomeEngine.playTestClick()
        if (_currentStreamVolume.value == 0) {
            showFeedback("Гучність медіа на 0 — увімкніть звук")
        }
    }

    fun refreshVolume() {
        _currentStreamVolume.value = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    }

    fun setComfortVolume() {
        val target = ((maxStreamVolume * 0.75f).roundToInt()).coerceIn(1, maxStreamVolume)
        audioManager.setStreamVolume(
            AudioManager.STREAM_MUSIC,
            target,
            AudioManager.FLAG_SHOW_UI
        )
        _currentStreamVolume.value = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        metronomeEngine.playTestClick()
        showFeedback("Гучність встановлено на комфорті $target/$maxStreamVolume")
    }

    fun updateStreamVolume(vol: Int) {
        val target = vol.coerceIn(0, maxStreamVolume)
        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        _currentStreamVolume.value = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    }

    // Presets
    fun saveCurrentSinglePreset(name: String) {
        viewModelScope.launch {
            val preset = SinglePreset(
                name = name.trim().ifBlank { "Темп ${_singleBpm.value} BPM" },
                tempo = _singleBpm.value,
                durationSeconds = _singleDuration.value,
                timeSignatureBeats = _singleTimeSignature.value
            )
            repository.insertSinglePreset(preset)
            showFeedback("Збережено пресет «${preset.name}»")
        }
    }

    fun loadSinglePreset(preset: SinglePreset, autoStart: Boolean = false) {
        metronomeEngine.stop()
        _activeMode.value = MetronomeMode.SINGLE
        _singleBpm.value = preset.tempo.coerceIn(20, 300)
        _singleDuration.value = preset.durationSeconds.coerceIn(0, 3600)
        _singleTimeSignature.value = preset.timeSignatureBeats.coerceIn(2, 7)
        if (autoStart) {
            startSingleMetronome()
        } else {
            showFeedback("Завантажено «${preset.name}»")
        }
    }

    fun deleteSinglePreset(id: Int) {
        viewModelScope.launch {
            repository.deleteSinglePreset(id)
            showFeedback("Пресет видалено")
        }
    }

    fun saveCurrentChainPreset(name: String) {
        viewModelScope.launch {
            val sanitized = sanitizeChain(_chainSegments.value)
            val preset = ChainPreset(
                name = name.trim().ifBlank { "Ланцюг (${sanitized.first().tempo}→${sanitized.last().tempo} BPM)" },
                segmentsString = serializeSegments(sanitized)
            )
            repository.insertChainPreset(preset)
            showFeedback("Збережено ланцюг «${preset.name}»")
        }
    }

    fun loadChainPreset(preset: ChainPreset, autoStart: Boolean = false) {
        val parsed = parseSegmentsString(preset.segmentsString)
        if (parsed.size >= 2) {
            metronomeEngine.stop()
            _activeMode.value = MetronomeMode.CHAIN
            _chainSegments.value = sanitizeChain(parsed)
            if (autoStart) {
                startChainMetronome()
            } else {
                showFeedback("Завантажено ланцюг «${preset.name}»")
            }
        }
    }

    fun deleteChainPreset(id: Int) {
        viewModelScope.launch {
            repository.deleteChainPreset(id)
            showFeedback("Ланцюг видалено")
        }
    }

    fun clearFeedbackMessage() {
        _uiFeedbackMessage.value = null
    }

    private fun showFeedback(message: String) {
        _uiFeedbackMessage.value = message
    }

    override fun onCleared() {
        super.onCleared()
        metronomeEngine.release()
    }
}
