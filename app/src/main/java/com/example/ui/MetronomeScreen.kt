package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.audio.MetronomeMode
import com.example.audio.TimelineCompiler
import com.example.ui.components.ChainControllerCard
import com.example.ui.components.ChainPresetsCard
import com.example.ui.components.CompactAudioBar
import com.example.ui.components.PlaybackDeck
import com.example.ui.components.SingleControllerCard
import com.example.ui.components.SinglePresetsCard
import com.example.ui.components.StickyPlaybackBar
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MetronomeScreen(
    viewModel: MetronomeViewModel,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val state by viewModel.metronomeState.collectAsStateWithLifecycle()
    val rawPulse by viewModel.beatPulse.collectAsStateWithLifecycle()
    val activeMode by viewModel.activeMode.collectAsStateWithLifecycle()

    val singleBpm by viewModel.singleBpm.collectAsStateWithLifecycle()
    val singleDuration by viewModel.singleDuration.collectAsStateWithLifecycle()
    val singleTimeSignature by viewModel.singleTimeSignature.collectAsStateWithLifecycle()
    val singlePresets by viewModel.singlePresets.collectAsStateWithLifecycle()

    val chainSegments by viewModel.chainSegments.collectAsStateWithLifecycle()
    val chainTimeSignature by viewModel.chainTimeSignature.collectAsStateWithLifecycle()
    val loopChain by viewModel.loopChain.collectAsStateWithLifecycle()
    val chainPresets by viewModel.chainPresets.collectAsStateWithLifecycle()

    val selectedTimbre by viewModel.selectedTimbre.collectAsStateWithLifecycle()
    val hapticEnabled by viewModel.hapticEnabled.collectAsStateWithLifecycle()
    val currentVolume by viewModel.currentStreamVolume.collectAsStateWithLifecycle()
    val feedbackMsg by viewModel.uiFeedbackMessage.collectAsStateWithLifecycle()

    // Refresh device stream volume when returning to the app
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshVolume()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(feedbackMsg) {
        if (feedbackMsg != null) {
            delay(2800)
            viewModel.clearFeedbackMessage()
        }
    }

    val chainTotalSeconds = remember(chainSegments) {
        TimelineCompiler.totalDurationSeconds(chainSegments)
    }
    val previewBpm = if (activeMode == MetronomeMode.SINGLE) {
        singleBpm
    } else {
        chainSegments.firstOrNull()?.tempo ?: 120
    }
    val previewTotalSeconds = if (activeMode == MetronomeMode.SINGLE) {
        singleDuration.toFloat()
    } else {
        chainTotalSeconds
    }
    val previewMeter = if (activeMode == MetronomeMode.SINGLE) {
        singleTimeSignature
    } else {
        chainTimeSignature
    }

    val listState = rememberLazyListState()
    val showCompactBpm by remember {
        derivedStateOf {
            listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 90
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = colors.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                StickyPlaybackBar(
                    state = state,
                    activeMode = activeMode,
                    previewBpm = previewBpm,
                    showCompactBpm = showCompactBpm,
                    onTogglePlay = { viewModel.togglePlayback() },
                    modifier = Modifier.widthIn(max = 640.dp)
                )
            }
        },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Speed,
                                contentDescription = null,
                                tint = colors.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = colors.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = colors.background,
                    titleContentColor = colors.onBackground
                )
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .padding(innerPadding)
                .fillMaxSize(),
            contentAlignment = Alignment.TopCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 640.dp)
            ) {
                // Mode switcher pill
                ModeSwitcherPill(
                    activeMode = activeMode,
                    onSelectMode = { viewModel.selectMode(it) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )

                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    item(key = "playback_deck") {
                        PlaybackDeck(
                            state = state,
                            previewBpm = previewBpm,
                            previewTotalSeconds = previewTotalSeconds,
                            previewBeatsPerMeasure = previewMeter,
                            rawPulse = rawPulse
                        )
                    }

                    item(key = "audio_bar") {
                        CompactAudioBar(
                            selectedTimbre = selectedTimbre,
                            hapticEnabled = hapticEnabled,
                            currentVolume = currentVolume,
                            maxVolume = viewModel.maxStreamVolume,
                            onSelectTimbre = { viewModel.selectTimbre(it) },
                            onToggleHaptic = { viewModel.toggleHaptic(it) },
                            onTestClick = { viewModel.playTestClick() },
                            onUpdateVolume = { viewModel.updateStreamVolume(it) },
                            onSetComfortVolume = { viewModel.setComfortVolume() }
                        )
                    }

                    if (activeMode == MetronomeMode.SINGLE) {
                        item(key = "single_controls") {
                            SingleControllerCard(
                                bpm = singleBpm,
                                durationSeconds = singleDuration,
                                timeSignature = singleTimeSignature,
                                onUpdateBpm = { viewModel.updateSingleBpm(it) },
                                onTapTempo = { viewModel.tapTempo() },
                                onUpdateDuration = { viewModel.updateSingleDuration(it) },
                                onUpdateTimeSignature = { viewModel.updateSingleTimeSignature(it) },
                                onSavePreset = { viewModel.saveCurrentSinglePreset(it) }
                            )
                        }
                        item(key = "single_presets") {
                            SinglePresetsCard(
                                presets = singlePresets,
                                onLoad = { viewModel.loadSinglePreset(it, autoStart = false) },
                                onPlayPreset = { viewModel.loadSinglePreset(it, autoStart = true) },
                                onDelete = { viewModel.deleteSinglePreset(it) }
                            )
                        }
                    } else {
                        item(key = "chain_controls") {
                            ChainControllerCard(
                                segments = chainSegments,
                                chainTimeSignature = chainTimeSignature,
                                loopChain = loopChain,
                                isPlayingChain = state.isPlaying && state.mode == MetronomeMode.CHAIN,
                                activeSegmentIndex = state.currentSegmentIndex,
                                isTransitionPhase = state.isTransitionPhase,
                                elapsedSeconds = state.elapsedSeconds,
                                onUpdateTimeSignature = { viewModel.updateChainTimeSignature(it) },
                                onToggleLoopChain = { viewModel.updateLoopChain(it) },
                                onUpdateSegment = { idx, t, d, tr ->
                                    viewModel.updateSegment(idx, tempo = t, durationSeconds = d, transitionSeconds = tr)
                                },
                                onAddSegment = { viewModel.addSegment() },
                                onRemoveSegment = { viewModel.removeSegment(it) },
                                onSaveChainPreset = { viewModel.saveCurrentChainPreset(it) }
                            )
                        }
                        item(key = "chain_presets") {
                            ChainPresetsCard(
                                presets = chainPresets,
                                onLoad = { viewModel.loadChainPreset(it, autoStart = false) },
                                onPlayPreset = { viewModel.loadChainPreset(it, autoStart = true) },
                                onDelete = { viewModel.deleteChainPreset(it) }
                            )
                        }
                    }
                }
            }

            // Status toast overlay positioned cleanly above the bottom Start/Stop bar
            AnimatedVisibility(
                visible = feedbackMsg != null,
                enter = fadeIn() + slideInVertically(initialOffsetY = { it }),
                exit = fadeOut() + slideOutVertically(targetOffsetY = { it }),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp, start = 24.dp, end = 24.dp)
            ) {
                Surface(
                    color = colors.surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, colors.outline),
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Check,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = feedbackMsg ?: "",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ModeSwitcherPill(
    activeMode: MetronomeMode,
    onSelectMode: (MetronomeMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(colors.surfaceVariant)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        ModeTabButton(
            title = stringResource(R.string.tab_single),
            selected = activeMode == MetronomeMode.SINGLE,
            onClick = { onSelectMode(MetronomeMode.SINGLE) },
            modifier = Modifier
                .weight(1f)
                .testTag("tab_single")
        )
        ModeTabButton(
            title = stringResource(R.string.tab_chain),
            selected = activeMode == MetronomeMode.CHAIN,
            onClick = { onSelectMode(MetronomeMode.CHAIN) },
            modifier = Modifier
                .weight(1f)
                .testTag("tab_chain")
        )
    }
}

@Composable
private fun ModeTabButton(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(CircleShape)
            .background(if (selected) colors.surface else colors.surfaceVariant)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) colors.primary else colors.onSurfaceVariant
        )
    }
}
