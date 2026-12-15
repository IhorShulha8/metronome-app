package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.audio.TimelineCompiler
import com.example.data.ChainSegment
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ChainProfileChart(
    segments: List<ChainSegment>,
    isPlayingChain: Boolean,
    elapsedSeconds: Float,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val epochs = remember(segments) { TimelineCompiler.compile(segments) }
    val totalSec = epochs.lastOrNull()?.endTime ?: 0f

    val minBpm = remember(segments) {
        ((segments.minOfOrNull { it.tempo } ?: 60) - 15).coerceAtLeast(20).toFloat()
    }
    val maxBpm = remember(segments) {
        ((segments.maxOfOrNull { it.tempo } ?: 160) + 15).coerceAtMost(310).toFloat()
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = colors.surfaceVariant.copy(alpha = 0.55f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Профіль зміни темпу",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = "${minBpm.toInt() + 15}–${maxBpm.toInt() - 15} BPM • ${formatDuration(totalSec.toInt())}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(92.dp)
            ) {
                if (epochs.isEmpty() || totalSec <= 0f) return@Canvas

                val padX = 8f
                val padTop = 10f
                val padBottom = 10f
                val chartW = (size.width - padX * 2f).coerceAtLeast(1f)
                val chartH = (size.height - padTop - padBottom).coerceAtLeast(1f)
                val bpmRange = (maxBpm - minBpm).coerceAtLeast(20f)

                fun xFor(t: Float): Float = padX + (t / totalSec).coerceIn(0f, 1f) * chartW
                fun yFor(bpm: Float): Float = padTop + (1f - ((bpm - minBpm) / bpmRange).coerceIn(0f, 1f)) * chartH

                // Horizontal reference grid lines
                for (step in 0..2) {
                    val y = padTop + (chartH / 2f) * step
                    drawLine(
                        color = colors.outline.copy(alpha = 0.28f),
                        start = Offset(padX, y),
                        end = Offset(size.width - padX, y),
                        strokeWidth = 1.5f
                    )
                }

                // Soft gradient area under the entire tempo profile
                val fillPath = Path().apply {
                    val first = epochs.first()
                    moveTo(xFor(first.startTime), size.height - padBottom)
                    lineTo(xFor(first.startTime), yFor(first.startBpm))
                    for (epoch in epochs) {
                        lineTo(xFor(epoch.endTime), yFor(epoch.endBpm))
                    }
                    lineTo(xFor(epochs.last().endTime), size.height - padBottom)
                    close()
                }
                drawPath(
                    path = fillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            colors.primary.copy(alpha = 0.24f),
                            colors.primary.copy(alpha = 0.02f)
                        )
                    )
                )

                // Draw each plateau (primary) and linear ramp (secondary amber)
                for (epoch in epochs) {
                    val startPt = Offset(xFor(epoch.startTime), yFor(epoch.startBpm))
                    val endPt = Offset(xFor(epoch.endTime), yFor(epoch.endBpm))
                    val strokeColor = if (epoch.isTransition) colors.secondary else colors.primary

                    drawLine(
                        color = strokeColor,
                        start = startPt,
                        end = endPt,
                        strokeWidth = if (epoch.isTransition) 5.5f else 6.5f,
                        cap = StrokeCap.Round
                    )

                    // Node markers at plateau boundaries
                    if (!epoch.isTransition) {
                        drawCircle(
                            color = colors.surface,
                            radius = 6f,
                            center = startPt
                        )
                        drawCircle(
                            color = colors.primary,
                            radius = 6f,
                            center = startPt,
                            style = Stroke(width = 3f)
                        )
                    }
                }

                // Live playhead cursor when chain is playing
                if (isPlayingChain) {
                    val clampedT = elapsedSeconds.coerceIn(0f, totalSec)
                    val eval = TimelineCompiler.evaluateAt(
                        timeSeconds = clampedT.toDouble(),
                        epochs = epochs,
                        fallbackBpm = segments.first().tempo
                    )
                    val px = xFor(clampedT)
                    val py = yFor(eval.bpm.toFloat())
                    val headColor = if (eval.isTransition) colors.secondary else colors.primary

                    drawLine(
                        color = headColor.copy(alpha = 0.65f),
                        start = Offset(px, padTop),
                        end = Offset(px, size.height - padBottom),
                        strokeWidth = 2.5f
                    )
                    drawCircle(
                        color = headColor.copy(alpha = 0.28f),
                        radius = 13f,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = headColor,
                        radius = 6.5f,
                        center = Offset(px, py)
                    )
                    drawCircle(
                        color = Color.White,
                        radius = 2.5f,
                        center = Offset(px, py)
                    )
                }
            }
        }
    }
}
