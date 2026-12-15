package com.example.ui.components

import com.example.audio.TimelineCompiler
import com.example.data.parseSegmentsString
import java.util.Locale

fun formatDuration(seconds: Int): String {
    if (seconds <= 0) return "Без обмежень"
    if (seconds < 60) return "$seconds с"
    val m = seconds / 60
    val s = seconds % 60
    return if (s == 0) "$m хв" else "$m хв $s с"
}

fun formatSecondsFloat(seconds: Float): String {
    val safe = seconds.coerceAtLeast(0f)
    val mins = (safe / 60f).toInt()
    val secs = (safe % 60f).toInt()
    val tenths = ((safe % 1f) * 10f).toInt()
    return String.format(Locale.US, "%02d:%02d.%d", mins, secs, tenths)
}

fun formatPresetChainDetails(segmentStr: String): String {
    val list = parseSegmentsString(segmentStr)
    if (list.isEmpty()) return "Порожній ланцюг"
    val tempoText = list.joinToString(" → ") { "${it.tempo}" }
    val totalSec = TimelineCompiler.totalDurationSeconds(list).toInt()
    return "$tempoText BPM • ${formatDuration(totalSec)}"
}
