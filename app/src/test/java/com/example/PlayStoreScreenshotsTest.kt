package com.example

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.example.audio.MetronomeMode
import com.example.audio.MetronomeState
import com.example.audio.SoundTimbre
import com.example.data.ChainPreset
import com.example.data.ChainSegment
import com.example.data.SinglePreset
import com.example.ui.components.ChainControllerCard
import com.example.ui.components.ChainPresetsCard
import com.example.ui.components.CompactAudioBar
import com.example.ui.components.PlaybackDeck
import com.example.ui.components.SingleControllerCard
import com.example.ui.components.SinglePresetsCard
import com.example.ui.components.StickyPlaybackBar
import com.example.ui.theme.MyApplicationTheme
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = RobolectricDeviceQualifiers.Pixel8, sdk = [36])
class PlayStoreScreenshotsTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val demoChain = listOf(
        ChainSegment(tempo = 80, durationSeconds = 10, transitionSeconds = 5),
        ChainSegment(tempo = 120, durationSeconds = 12, transitionSeconds = 6),
        ChainSegment(tempo = 160, durationSeconds = 15, transitionSeconds = 0)
    )

    @Test
    fun capture_01_single_mode() {
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                ScreenshotShell(
                    activeMode = MetronomeMode.SINGLE,
                    state = MetronomeState(
                        isPlaying = true,
                        mode = MetronomeMode.SINGLE,
                        currentBpm = 120,
                        pendulumAngle = -0.65f,
                        elapsedSeconds = 18.4f,
                        totalSeconds = 60f,
                        currentBeatInMeasure = 1,
                        beatsPerMeasure = 4
                    ),
                    previewBpm = 120
                ) {
                    item {
                        PlaybackDeck(
                            state = MetronomeState(
                                isPlaying = true,
                                mode = MetronomeMode.SINGLE,
                                currentBpm = 120,
                                pendulumAngle = -0.65f,
                                elapsedSeconds = 18.4f,
                                totalSeconds = 60f,
                                currentBeatInMeasure = 1,
                                beatsPerMeasure = 4
                            ),
                            previewBpm = 120,
                            previewTotalSeconds = 60f,
                            previewBeatsPerMeasure = 4,
                            rawPulse = 0
                        )
                    }
                    item {
                        CompactAudioBar(
                            selectedTimbre = SoundTimbre.TONE_3,
                            hapticEnabled = true,
                            currentVolume = 12,
                            maxVolume = 15,
                            onSelectTimbre = {},
                            onToggleHaptic = {},
                            onTestClick = {},
                            onUpdateVolume = {},
                            onSetComfortVolume = {}
                        )
                    }
                    item {
                        SingleControllerCard(
                            bpm = 120,
                            durationSeconds = 60,
                            timeSignature = 4,
                            onUpdateBpm = {},
                            onTapTempo = {},
                            onUpdateDuration = {},
                            onUpdateTimeSignature = {},
                            onSavePreset = {}
                        )
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "../play-store/screenshots/01_single_mode.png")
    }

    @Test
    fun capture_02_chain_mode() {
        val activeState = MetronomeState(
            isPlaying = true,
            mode = MetronomeMode.CHAIN,
            currentBpm = 104,
            pendulumAngle = 0.72f,
            elapsedSeconds = 13.0f,
            totalSeconds = 48f,
            currentSegmentIndex = 0,
            totalSegments = 3,
            currentBeatInMeasure = 2,
            beatsPerMeasure = 4,
            isTransitionPhase = true
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                ScreenshotShell(
                    activeMode = MetronomeMode.CHAIN,
                    state = activeState,
                    previewBpm = 80
                ) {
                    item {
                        PlaybackDeck(
                            state = activeState,
                            previewBpm = 80,
                            previewTotalSeconds = 48f,
                            previewBeatsPerMeasure = 4,
                            rawPulse = 0
                        )
                    }
                    item {
                        ChainControllerCard(
                            segments = demoChain,
                            chainTimeSignature = 4,
                            loopChain = true,
                            isPlayingChain = true,
                            activeSegmentIndex = 0,
                            isTransitionPhase = true,
                            elapsedSeconds = 13.0f,
                            onUpdateTimeSignature = {},
                            onToggleLoopChain = {},
                            onUpdateSegment = { _, _, _, _ -> },
                            onAddSegment = {},
                            onRemoveSegment = {},
                            onSaveChainPreset = {}
                        )
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "../play-store/screenshots/02_chain_mode.png")
    }

    @Test
    fun capture_03_presets() {
        val idleState = MetronomeState(
            isPlaying = false,
            mode = MetronomeMode.SINGLE,
            currentBpm = 110,
            beatsPerMeasure = 4
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = false) {
                ScreenshotShell(
                    activeMode = MetronomeMode.SINGLE,
                    state = idleState,
                    previewBpm = 110
                ) {
                    item {
                        PlaybackDeck(
                            state = idleState,
                            previewBpm = 110,
                            previewTotalSeconds = 0f,
                            previewBeatsPerMeasure = 4,
                            rawPulse = 0
                        )
                    }
                    item {
                        SinglePresetsCard(
                            presets = listOf(
                                SinglePreset(1, "Розігрів (гами)", 90, 180, 4),
                                SinglePreset(2, "Швидкі арпеджіо", 148, 300, 4),
                                SinglePreset(3, "Вальс 3/4", 112, 0, 3)
                            ),
                            onLoad = {},
                            onPlayPreset = {},
                            onDelete = {}
                        )
                    }
                    item {
                        ChainPresetsCard(
                            presets = listOf(
                                ChainPreset(1, "Прискорення 80→160", "80:10:5,120:12:6,160:15:0"),
                                ChainPreset(2, "Розігрів барабанів", "70:20:10,110:20:10,145:20:0")
                            ),
                            onLoad = {},
                            onPlayPreset = {},
                            onDelete = {}
                        )
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "../play-store/screenshots/03_presets.png")
    }

    @Test
    fun capture_04_dark_chain_mode() {
        val activeState = MetronomeState(
            isPlaying = true,
            mode = MetronomeMode.CHAIN,
            currentBpm = 136,
            pendulumAngle = -0.58f,
            elapsedSeconds = 29.5f,
            totalSeconds = 48f,
            currentSegmentIndex = 1,
            totalSegments = 3,
            currentBeatInMeasure = 3,
            beatsPerMeasure = 4,
            isTransitionPhase = true
        )
        composeTestRule.setContent {
            MyApplicationTheme(darkTheme = true) {
                ScreenshotShell(
                    activeMode = MetronomeMode.CHAIN,
                    state = activeState,
                    previewBpm = 80
                ) {
                    item {
                        PlaybackDeck(
                            state = activeState,
                            previewBpm = 80,
                            previewTotalSeconds = 48f,
                            previewBeatsPerMeasure = 4,
                            rawPulse = 0
                        )
                    }
                    item {
                        CompactAudioBar(
                            selectedTimbre = SoundTimbre.TONE_4,
                            hapticEnabled = true,
                            currentVolume = 13,
                            maxVolume = 15,
                            onSelectTimbre = {},
                            onToggleHaptic = {},
                            onTestClick = {},
                            onUpdateVolume = {},
                            onSetComfortVolume = {}
                        )
                    }
                    item {
                        ChainControllerCard(
                            segments = demoChain,
                            chainTimeSignature = 4,
                            loopChain = false,
                            isPlayingChain = true,
                            activeSegmentIndex = 1,
                            isTransitionPhase = true,
                            elapsedSeconds = 29.5f,
                            onUpdateTimeSignature = {},
                            onToggleLoopChain = {},
                            onUpdateSegment = { _, _, _, _ -> },
                            onAddSegment = {},
                            onRemoveSegment = {},
                            onSaveChainPreset = {}
                        )
                    }
                }
            }
        }
        composeTestRule.onRoot().captureRoboImage(filePath = "../play-store/screenshots/04_dark_chain_mode.png")
    }

    @OptIn(ExperimentalMaterial3Api::class)
    @Composable
    private fun ScreenshotShell(
        activeMode: MetronomeMode,
        state: MetronomeState,
        previewBpm: Int,
        content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
    ) {
        val colors = MaterialTheme.colorScheme
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = colors.background,
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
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
                                text = "Метроном",
                                style = MaterialTheme.typography.titleLarge,
                                color = colors.onBackground
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = colors.background
                    )
                )
            },
            bottomBar = {
                StickyPlaybackBar(
                    state = state,
                    activeMode = activeMode,
                    previewBpm = previewBpm,
                    showCompactBpm = false,
                    onTogglePlay = {}
                )
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .padding(innerPadding)
                    .fillMaxSize()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val singleSel = activeMode == MetronomeMode.SINGLE
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(if (singleSel) colors.surface else colors.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Одиночний",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (singleSel) colors.primary else colors.onSurfaceVariant
                        )
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(CircleShape)
                            .background(if (!singleSel) colors.surface else colors.surfaceVariant),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Ланцюговий",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (!singleSel) colors.primary else colors.onSurfaceVariant
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    content = content
                )
            }
        }
    }
}
