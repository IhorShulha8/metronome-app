package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.TouchApp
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.SinglePreset
import com.example.ui.theme.JetBrainsMonoFontFamily

@Composable
fun SingleControllerCard(
    bpm: Int,
    durationSeconds: Int,
    timeSignature: Int,
    onUpdateBpm: (Int) -> Unit,
    onTapTempo: () -> Unit,
    onUpdateDuration: (Int) -> Unit,
    onUpdateTimeSignature: (Int) -> Unit,
    onSavePreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val focusManager = LocalFocusManager.current
    var presetName by remember { mutableStateOf("") }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Налаштування темпу",
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.onSurface
                )
                OutlinedButton(
                    onClick = onTapTempo,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, colors.primary),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("tap_tempo_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.TouchApp,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = colors.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.action_tap_tempo),
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = colors.primary
                    )
                }
            }

            // BPM slider + fine-tune steppers
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Темп (жива зміна)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = "$bpm BPM",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.primary
                    )
                }

                Slider(
                    value = bpm.toFloat(),
                    onValueChange = { onUpdateBpm(it.toInt()) },
                    valueRange = 20f..300f,
                    colors = SliderDefaults.colors(
                        activeTrackColor = colors.primary,
                        inactiveTrackColor = colors.surfaceVariant,
                        thumbColor = colors.primary
                    ),
                    modifier = Modifier.testTag("bpm_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(-5, -1, 1, 5).forEach { delta ->
                        val label = if (delta > 0) "+$delta" else "$delta"
                        FineTuneChip(
                            text = label,
                            onClick = { onUpdateBpm(bpm + delta) },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("bpm_step_$label")
                        )
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            // Time signature selector
            TimeSignatureRow(
                selectedBeats = timeSignature,
                onSelectBeats = onUpdateTimeSignature
            )

            HorizontalDivider(color = colors.outlineVariant)

            // Duration controls
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Тривалість сесії",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.onSurfaceVariant
                    )
                    Text(
                        text = formatDuration(durationSeconds),
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = colors.primary
                    )
                }

                Slider(
                    value = durationSeconds.coerceAtMost(600).toFloat(),
                    onValueChange = { onUpdateDuration((it.toInt() / 10) * 10) },
                    valueRange = 0f..600f,
                    steps = 59,
                    colors = SliderDefaults.colors(
                        activeTrackColor = colors.primary,
                        inactiveTrackColor = colors.surfaceVariant,
                        thumbColor = colors.primary
                    ),
                    modifier = Modifier.testTag("single_duration_slider")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val quickDurations = listOf(
                        0 to "∞",
                        30 to "30с",
                        60 to "1хв",
                        180 to "3хв",
                        300 to "5хв"
                    )
                    quickDurations.forEach { (sec, label) ->
                        val selected = durationSeconds == sec
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (selected) colors.primaryContainer else colors.surfaceVariant)
                                .clickable { onUpdateDuration(sec) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = colors.outlineVariant)

            // Save single preset bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = presetName,
                    onValueChange = { presetName = it },
                    label = { Text("Назва пресету") },
                    singleLine = true,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("single_preset_name_input"),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() })
                )
                Button(
                    onClick = {
                        onSavePreset(presetName)
                        presetName = ""
                        focusManager.clearFocus()
                    },
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .height(56.dp)
                        .testTag("save_single_preset_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Save,
                        contentDescription = "Зберегти пресет"
                    )
                }
            }
        }
    }
}

@Composable
fun SinglePresetsCard(
    presets: List<SinglePreset>,
    onLoad: (SinglePreset) -> Unit,
    onPlayPreset: (SinglePreset) -> Unit,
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
                text = "Збережені одиночні пресети",
                style = MaterialTheme.typography.titleMedium,
                color = colors.onSurface,
                modifier = Modifier.padding(bottom = 12.dp)
            )

            if (presets.isEmpty()) {
                EmptyPresetPlaceholder(
                    icon = Icons.Default.LibraryMusic,
                    message = "Поки немає збережених пресетів. Введіть назву вище та збережіть улюблений темп."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    presets.forEach { preset ->
                        PresetItemRow(
                            title = preset.name,
                            details = "${preset.tempo} BPM • ${preset.timeSignatureBeats}/4 • ${formatDuration(preset.durationSeconds)}",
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

@Composable
fun TimeSignatureRow(
    selectedBeats: Int,
    onSelectBeats: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = "Розмір такту (візуальний лічильник)",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            listOf(2, 3, 4, 5, 6, 7).forEach { beats ->
                val selected = selectedBeats == beats
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (selected) colors.primaryContainer else colors.surfaceVariant)
                        .clickable { onSelectBeats(beats) }
                        .testTag("meter_${beats}_4"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$beats/4",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun FineTuneChip(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = colors.surfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, colors.outlineVariant)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 14.sp
                ),
                color = colors.onSurface
            )
        }
    }
}

@Composable
fun PresetItemRow(
    title: String,
    details: String,
    onSelect: () -> Unit,
    onInstantPlay: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.surfaceVariant.copy(alpha = 0.55f))
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(16.dp))
            .clickable(onClick = onSelect)
            .padding(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Bold),
                color = colors.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = details,
                style = MaterialTheme.typography.bodySmall.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = colors.onSurfaceVariant
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onInstantPlay,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.PlayArrow,
                    contentDescription = "Запустити пресет",
                    tint = colors.primary
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = "Видалити пресет",
                    tint = colors.error
                )
            }
        }
    }
}

@Composable
fun EmptyPresetPlaceholder(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    message: String
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 20.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = colors.onSurfaceVariant.copy(alpha = 0.45f),
            modifier = Modifier.size(40.dp)
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = colors.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}
