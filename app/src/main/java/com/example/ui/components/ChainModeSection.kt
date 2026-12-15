package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.ChainPreset
import com.example.data.ChainSegment
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun ChainControllerCard(
    segments: List<ChainSegment>,
    chainTimeSignature: Int,
    loopChain: Boolean,
    isPlayingChain: Boolean,
    activeSegmentIndex: Int,
    isTransitionPhase: Boolean,
    elapsedSeconds: Float,
    onUpdateTimeSignature: (Int) -> Unit,
    onToggleLoopChain: (Boolean) -> Unit,
    onUpdateSegment: (index: Int, tempo: Int?, durationSeconds: Int?, transitionSeconds: Int?) -> Unit,
    onAddSegment: () -> Unit,
    onRemoveSegment: (Int) -> Unit,
    onSaveChainPreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var chainName by remember { mutableStateOf("") }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Ланцюг лінійних переходів",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(colors.primaryContainer)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = "${segments.size} / 5",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.onPrimaryContainer
                    )
                }
            }

            // Live Canvas tempo-curve visualization
            ChainProfileChart(
                segments = segments,
                isPlayingChain = isPlayingChain,
                elapsedSeconds = elapsedSeconds
            )

            // Chain meter + loop option
            TimeSignatureRow(
                selectedBeats = chainTimeSignature,
                onSelectBeats = onUpdateTimeSignature
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Repeat,
                        contentDescription = null,
                        tint = if (loopChain) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Повторювати ланцюг по колу",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = colors.onSurface
                    )
                }
                Switch(
                    checked = loopChain,
                    onCheckedChange = onToggleLoopChain,
                    colors = SwitchDefaults.colors(
                        checkedTrackColor = colors.primary
                    ),
                    modifier = Modifier.testTag("loop_chain_switch")
                )
            }

            // Segment editor list
            segments.forEachIndexed { idx, seg ->
                val isCurrentlyActive = isPlayingChain && activeSegmentIndex == idx
                val borderColor = when {
                    isCurrentlyActive && isTransitionPhase -> colors.secondary
                    isCurrentlyActive -> colors.primary
                    else -> colors.outlineVariant
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(colors.surfaceVariant.copy(alpha = 0.45f))
                        .border(if (isCurrentlyActive) 2.dp else 1.dp, borderColor, RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "Сегмент #${idx + 1}",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (isCurrentlyActive) colors.primary else colors.onSurface
                            )
                            if (isCurrentlyActive) {
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isTransitionPhase) "• ПЕРЕХІД" else "• ГРАЄ",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (isTransitionPhase) colors.secondary else colors.primary
                                )
                            }
                        }

                        if (segments.size > 2) {
                            IconButton(
                                onClick = { onRemoveSegment(idx) },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("remove_segment_$idx")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Видалити сегмент #${idx + 1}",
                                    tint = colors.error
                                )
                            }
                        }
                    }

                    // Segment Tempo
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Темп сегмента",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "${seg.tempo} BPM",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.primary
                        )
                    }
                    Slider(
                        value = seg.tempo.toFloat(),
                        onValueChange = { onUpdateSegment(idx, it.toInt(), null, null) },
                        valueRange = 20f..300f,
                        colors = SliderDefaults.colors(
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.outlineVariant,
                            thumbColor = colors.primary
                        ),
                        modifier = Modifier.testTag("segment_tempo_slider_$idx")
                    )

                    // Segment Hold Duration
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Утримання темпу",
                            style = MaterialTheme.typography.bodySmall,
                            color = colors.onSurfaceVariant
                        )
                        Text(
                            text = "${seg.durationSeconds} с",
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = colors.onSurface
                        )
                    }
                    Slider(
                        value = seg.durationSeconds.toFloat(),
                        onValueChange = { onUpdateSegment(idx, null, it.toInt(), null) },
                        valueRange = 1f..120f,
                        colors = SliderDefaults.colors(
                            activeTrackColor = colors.primary,
                            inactiveTrackColor = colors.outlineVariant,
                            thumbColor = colors.primary
                        ),
                        modifier = Modifier.testTag("segment_duration_slider_$idx")
                    )

                    // Linear Transition Ramp to Next Segment
                    if (idx < segments.lastIndex) {
                        val nextTempo = segments[idx + 1].tempo
                        HorizontalDivider(color = colors.outlineVariant)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.TrendingUp,
                                    contentDescription = null,
                                    tint = colors.secondary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Лінійний перехід (${seg.tempo} → $nextTempo BPM)",
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = colors.onSurfaceVariant
                                )
                            }
                            Text(
                                text = if (seg.transitionSeconds == 0) "Миттєво" else "${seg.transitionSeconds} с",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = colors.secondary
                            )
                        }
                        Slider(
                            value = seg.transitionSeconds.toFloat(),
                            onValueChange = { onUpdateSegment(idx, null, null, it.toInt()) },
                            valueRange = 0f..60f,
                            colors = SliderDefaults.colors(
                                activeTrackColor = colors.secondary,
                                inactiveTrackColor = colors.outlineVariant,
                                thumbColor = colors.secondary
                            ),
                            modifier = Modifier.testTag("segment_transition_slider_$idx")
                        )
                    }
                }
            }

            // Add Segment Button
            if (segments.size < 5) {
                OutlinedButton(
                    onClick = onAddSegment,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("add_segment_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, colors.secondary),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = colors.secondary)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Додати сегмент",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            // Save chain preset bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = chainName,
                    onValueChange = { chainName = it },
                    label = { Text("Назва ланцюга") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chain_preset_name_input"),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
                Button(
                    onClick = {
                        onSaveChainPreset(chainName)
                        chainName = ""
                        focusManager.clearFocus()
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colors.secondary,
                        contentColor = colors.onSecondary
                    ),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("save_chain_preset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Зберегти ланцюг"
                    )
                }
            }
        }
    }
}

@Composable
fun ChainPresetsCard(
    presets: List<ChainPreset>,
    onLoad: (ChainPreset) -> Unit,
    onPlayPreset: (ChainPreset) -> Unit,
    onDelete: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = colors.surface,
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Text(
                text = "Збережені ланцюги",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (presets.isEmpty()) {
                EmptyPresetPlaceholder(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    message = "Поки немає збережених ланцюгів. Налаштуйте сегменти вище та збережіть свій маршрут прискорення."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        PresetItemRow(
                            title = preset.name,
                            details = formatPresetChainDetails(preset.segmentsString),
                            onSelect = { onLoad(preset) },
                            onInstantPlay = { onPlayPreset(preset) },
                            onDelete = { onDelete(preset.id) }
                        )
                    }
                }
            }
        }
    }
}
