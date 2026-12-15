package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "single_presets")
data class SinglePreset(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val tempo: Int,
    val durationSeconds: Int, // 0 means infinite
    val timeSignatureBeats: Int = 4, // beats per measure (e.g. 4)
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "chain_presets")
data class ChainPreset(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val segmentsString: String, // format: "tempo:duration:transition,tempo:duration:transition..."
    val timestamp: Long = System.currentTimeMillis()
)

data class ChainSegment(
    val tempo: Int = 120,
    val durationSeconds: Int = 10,
    val transitionSeconds: Int = 5
)

fun parseSegmentsString(str: String): List<ChainSegment> {
    if (str.isEmpty()) return emptyList()
    return try {
        str.split(",").map { segmentStr ->
            val parts = segmentStr.split(":")
            ChainSegment(
                tempo = parts[0].toInt(),
                durationSeconds = parts[1].toInt(),
                transitionSeconds = parts[2].toInt()
            )
        }
    } catch (e: Exception) {
        listOf(ChainSegment(120, 10, 5), ChainSegment(140, 15, 0))
    }
}

fun serializeSegments(segments: List<ChainSegment>): String {
    return segments.joinToString(",") { "${it.tempo}:${it.durationSeconds}:${it.transitionSeconds}" }
}
