package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.audio.MetronomeMode
import com.example.audio.MetronomeState
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.cos
import kotlin.math.sin

/**
 * Always-visible pinned top Start / Stop bar that stays fixed above the scrollable content.
 * Smoothly reveals a compact live BPM readout whenever the main PlaybackDeck scrolls out of view.
 */
@Composable
fun StickyPlaybackBar(
    state: MetronomeState,
    activeMode: MetronomeMode,
    previewBpm: Int,
    showCompactBpm: Boolean,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val displayBpm = if (state.isPlaying) state.currentBpm else previewBpm
    val isTransition = state.isPlaying && state.isTransitionPhase

    val accentColor by animateColorAsState(
        targetValue = if (isTransition) colors.secondary else colors.primary,
        label = "stickyAccentColor"
    )

    val playLabel = if (state.isPlaying) {
        stringResource(R.string.action_stop)
    } else if (activeMode == MetronomeMode.CHAIN) {
        "СТАРТ ЛАНЦЮГА"
    } else {
        "СТАРТ МЕТРОНОМА"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = colors.surface,
        tonalElevation = 3.dp,
        shadowElevation = 10.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            HorizontalDivider(color = colors.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            AnimatedVisibility(
                visible = showCompactBpm,
                enter = fadeIn() + expandHorizontally(),
                exit = fadeOut() + shrinkHorizontally()
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isTransition) colors.secondaryContainer else colors.primaryContainer,
                    border = BorderStroke(1.dp, accentColor.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$displayBpm",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = if (isTransition) colors.onSecondaryContainer else colors.onPrimaryContainer
                        )
                        Text(
                            text = "BPM",
                            style = MaterialTheme.typography.labelMedium,
                            color = accentColor
                        )
                    }
                }
            }

            Button(
                onClick = onTogglePlay,
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .testTag("action_play_stop"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (state.isPlaying) colors.error else accentColor,
                    contentColor = if (state.isPlaying) Color.White else if (isTransition) colors.onSecondary else colors.onPrimary
                )
            ) {
                Icon(
                    imageVector = if (state.isPlaying) Icons.Default.Stop else Icons.Default.PlayArrow,
                    contentDescription = playLabel,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = playLabel,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontSize = 15.sp,
                        letterSpacing = 1.sp
                    )
                )
            }
            }
        }
    }
}

@Composable
fun PlaybackDeck(
    state: MetronomeState,
    previewBpm: Int,
    previewTotalSeconds: Float,
    previewBeatsPerMeasure: Int,
    rawPulse: Int,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val displayBpm = if (state.isPlaying) state.currentBpm else previewBpm
    val displayTotalSeconds = if (state.isPlaying) state.totalSeconds else previewTotalSeconds
    val displayElapsedSeconds = if (state.isPlaying) state.elapsedSeconds else 0f
    val displayMeter = if (state.isPlaying) state.beatsPerMeasure else previewBeatsPerMeasure
    val isTransition = state.isPlaying && state.isTransitionPhase

    val accentColor by animateColorAsState(
        targetValue = if (isTransition) colors.secondary else colors.primary,
        label = "deckAccentColor"
    )

    val pulseScale = remember { Animatable(1f) }
    LaunchedEffect(rawPulse) {
        if (state.isPlaying && rawPulse > 0) {
            pulseScale.snapTo(1.06f)
            pulseScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium
                )
            )
        }
    }

    val statusText = when {
        !state.isPlaying -> stringResource(R.string.status_ready)
        state.mode == MetronomeMode.SINGLE -> stringResource(R.string.status_single_active)
        state.isTransitionPhase -> stringResource(R.string.status_transition)
        else -> "СЕГМЕНТ ${state.currentSegmentIndex + 1} / ${state.totalSegments.coerceAtLeast(1)}"
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant),
        tonalElevation = 2.dp,
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accentColor.copy(alpha = 0.06f),
                            Color.Transparent
                        )
                    )
                )
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Compact beat-locked pendulum gauge (~half previous height)
                PendulumCanvas(
                    normalizedAngle = state.pendulumAngle,
                    isPlaying = state.isPlaying,
                    accentColor = accentColor,
                    trackColor = colors.onSurfaceVariant,
                    modifier = Modifier
                        .width(96.dp)
                        .height(64.dp)
                )

                // Right column: status chip, live BPM readout, and beat dots
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (isTransition) {
                                colors.secondaryContainer
                            } else if (state.isPlaying) {
                                colors.primaryContainer
                            } else {
                                colors.surfaceVariant
                            }
                        ) {
                            Text(
                                text = statusText,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp
                                ),
                                color = if (isTransition) {
                                    colors.onSecondaryContainer
                                } else if (state.isPlaying) {
                                    colors.onPrimaryContainer
                                } else {
                                    colors.onSurfaceVariant
                                },
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            modifier = Modifier.scale(pulseScale.value)
                        ) {
                            Text(
                                text = "$displayBpm",
                                style = MaterialTheme.typography.displayLarge.copy(
                                    fontSize = 36.sp,
                                    lineHeight = 38.sp
                                ),
                                color = colors.onSurface,
                                modifier = Modifier.testTag("bpm_hero_readout")
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "BPM",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.Bold
                                ),
                                color = accentColor,
                                modifier = Modifier.padding(bottom = 5.dp)
                            )
                        }

                        // Compact beat indicator dots
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            for (beat in 1..displayMeter.coerceIn(2, 7)) {
                                val isActive = state.isPlaying && state.currentBeatInMeasure == beat
                                val dotColor = if (isActive) accentColor else colors.outline.copy(alpha = 0.55f)
                                val dotScale by animateFloatAsState(
                                    targetValue = if (isActive) 1.3f else 1.0f,
                                    animationSpec = spring(stiffness = Spring.StiffnessHigh),
                                    label = "beatDotScale_$beat"
                                )
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .scale(dotScale)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Slim session progress bar & timer
            val progressFraction = if (displayTotalSeconds > 0f) {
                (displayElapsedSeconds / displayTotalSeconds).coerceIn(0f, 1f)
            } else {
                0f
            }

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp)),
                color = accentColor,
                trackColor = colors.surfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatSecondsFloat(displayElapsedSeconds),
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp
                    ),
                    color = colors.onSurfaceVariant
                )
                Text(
                    text = if (displayTotalSeconds > 0f) {
                        formatSecondsFloat(displayTotalSeconds)
                    } else {
                        "∞ Без обмежень"
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontSize = 11.sp
                    ),
                    color = colors.onSurfaceVariant.copy(alpha = 0.8f)
                )
            }
        }
    }
}

@Composable
private fun PendulumCanvas(
    normalizedAngle: Float,
    isPlaying: Boolean,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    val maxRad = 0.54f // ~31 degrees left and right

    Canvas(modifier = modifier) {
        val width = size.width
        val height = size.height
        val pivotX = width / 2f
        val pivotY = height - 8f
        val rodLength = (height - 16f).coerceAtLeast(24f)

        val angle = if (isPlaying) normalizedAngle.coerceIn(-1f, 1f) * maxRad else 0f
        val tipX = pivotX + rodLength * sin(angle)
        val tipY = pivotY - rodLength * cos(angle)

        // Studio arc scale above pivot
        val arcTopLeft = Offset(pivotX - rodLength, pivotY - rodLength)
        val arcSize = Size(rodLength * 2f, rodLength * 2f)
        drawArc(
            color = trackColor.copy(alpha = 0.18f),
            startAngle = 233f,
            sweepAngle = 74f,
            useCenter = false,
            topLeft = arcTopLeft,
            size = arcSize,
            style = Stroke(width = 2.5f, cap = StrokeCap.Round)
        )

        // Calibrated tick notches
        for (i in -2..2) {
            val tickAngle = (i / 2f) * maxRad
            val isEdge = i == -2 || i == 2 || i == 0
            val innerR = rodLength - if (isEdge) 7f else 4f
            val outerR = rodLength + if (isEdge) 7f else 4f
            drawLine(
                color = if (isEdge) accentColor.copy(alpha = 0.45f) else trackColor.copy(alpha = 0.25f),
                start = Offset(pivotX + innerR * sin(tickAngle), pivotY - innerR * cos(tickAngle)),
                end = Offset(pivotX + outerR * sin(tickAngle), pivotY - outerR * cos(tickAngle)),
                strokeWidth = if (isEdge) 2.5f else 1.5f,
                cap = StrokeCap.Round
            )
        }

        // Pendulum rod
        drawLine(
            color = trackColor.copy(alpha = 0.78f),
            start = Offset(pivotX, pivotY),
            end = Offset(tipX, tipY),
            strokeWidth = 3.5f,
            cap = StrokeCap.Round
        )

        // Sliding metronome weight bob
        val weightRadius = rodLength * 0.72f
        val bobX = pivotX + weightRadius * sin(angle)
        val bobY = pivotY - weightRadius * cos(angle)

        drawCircle(
            color = accentColor.copy(alpha = if (isPlaying) 0.22f else 0.10f),
            radius = 12f,
            center = Offset(bobX, bobY)
        )
        drawCircle(
            color = accentColor,
            radius = 7.5f,
            center = Offset(bobX, bobY)
        )
        drawCircle(
            color = Color.White,
            radius = 2.5f,
            center = Offset(bobX, bobY)
        )

        // Pivot housing
        drawCircle(
            color = trackColor,
            radius = 4.5f,
            center = Offset(pivotX, pivotY)
        )
    }
}
