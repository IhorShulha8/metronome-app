package com.example.audio

import com.example.data.ChainSegment

enum class MetronomeMode {
    SINGLE,
    CHAIN
}

data class MetronomeState(
    val isPlaying: Boolean = false,
    val mode: MetronomeMode = MetronomeMode.SINGLE,
    val currentBpm: Int = 120,
    val exactBpm: Float = 120f,
    val pendulumAngle: Float = 0f, // -1f..1f synchronized directly to audio beat phase
    val elapsedSeconds: Float = 0f,
    val totalSeconds: Float = 0f,
    val currentSegmentIndex: Int = 0, // 0-based for chain
    val totalSegments: Int = 0,
    val currentBeatInMeasure: Int = 0, // 1..beatsPerMeasure while playing, 0 when stopped
    val beatsPerMeasure: Int = 4,
    val isTransitionPhase: Boolean = false
)

data class TimelineEpoch(
    val isTransition: Boolean,
    val segmentIndex: Int, // 0-based source segment index
    val startTime: Float,  // seconds
    val endTime: Float,    // seconds
    val startBpm: Float,
    val endBpm: Float
)

data class TimelineSample(
    val bpm: Double,
    val segmentIndex: Int,
    val isTransition: Boolean
)

object TimelineCompiler {
    fun compile(segments: List<ChainSegment>): List<TimelineEpoch> {
        val epochs = mutableListOf<TimelineEpoch>()
        if (segments.isEmpty()) return epochs

        var currentTime = 0f
        for (i in segments.indices) {
            val seg = segments[i]
            val clampedTempo = seg.tempo.coerceIn(20, 300).toFloat()
            if (seg.durationSeconds > 0) {
                epochs.add(
                    TimelineEpoch(
                        isTransition = false,
                        segmentIndex = i,
                        startTime = currentTime,
                        endTime = currentTime + seg.durationSeconds,
                        startBpm = clampedTempo,
                        endBpm = clampedTempo
                    )
                )
                currentTime += seg.durationSeconds
            }

            if (i < segments.lastIndex && seg.transitionSeconds > 0) {
                val nextTempo = segments[i + 1].tempo.coerceIn(20, 300).toFloat()
                epochs.add(
                    TimelineEpoch(
                        isTransition = true,
                        segmentIndex = i,
                        startTime = currentTime,
                        endTime = currentTime + seg.transitionSeconds,
                        startBpm = clampedTempo,
                        endBpm = nextTempo
                    )
                )
                currentTime += seg.transitionSeconds
            }
        }
        return epochs
    }

    fun totalDurationSeconds(segments: List<ChainSegment>): Float {
        return compile(segments).lastOrNull()?.endTime ?: 0f
    }

    fun evaluateAt(
        timeSeconds: Double,
        epochs: List<TimelineEpoch>,
        fallbackBpm: Int
    ): TimelineSample {
        if (epochs.isEmpty()) {
            return TimelineSample(
                bpm = fallbackBpm.coerceIn(20, 300).toDouble(),
                segmentIndex = 0,
                isTransition = false
            )
        }
        val t = timeSeconds.coerceAtLeast(0.0)
        for (epoch in epochs) {
            if (t >= epoch.startTime && t <= epoch.endTime) {
                val bpm = if (epoch.isTransition && epoch.endTime > epoch.startTime) {
                    val progress = ((t - epoch.startTime) / (epoch.endTime - epoch.startTime)).coerceIn(0.0, 1.0)
                    epoch.startBpm + progress * (epoch.endBpm - epoch.startBpm)
                } else {
                    epoch.startBpm.toDouble()
                }
                return TimelineSample(
                    bpm = bpm.coerceIn(20.0, 300.0),
                    segmentIndex = epoch.segmentIndex,
                    isTransition = epoch.isTransition
                )
            }
        }
        val last = epochs.last()
        return TimelineSample(
            bpm = last.endBpm.toDouble().coerceIn(20.0, 300.0),
            segmentIndex = last.segmentIndex,
            isTransition = false
        )
    }
}
