package com.eigenbytes.contextwindow

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.eigenbytes.contextwindow.engine.Visual
import com.eigenbytes.contextwindow.engine.levelByNumber
import com.eigenbytes.contextwindow.engine.Config
import com.eigenbytes.contextwindow.engine.simulate
import com.eigenbytes.contextwindow.engine.lessonChecks
import com.eigenbytes.contextwindow.ui.AppTheme
import com.eigenbytes.contextwindow.ui.BeatVisual
import com.eigenbytes.contextwindow.ui.HomeScreen
import com.eigenbytes.contextwindow.ui.Ink
import com.eigenbytes.contextwindow.ui.IntroScreen
import com.eigenbytes.contextwindow.ui.LevelPhase
import com.eigenbytes.contextwindow.ui.LevelScreen
import com.eigenbytes.contextwindow.ui.PredictionCard
import com.eigenbytes.contextwindow.ui.SimulationFrame
import org.junit.Rule
import org.junit.Test

class ScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.NoActionBar",
        showSystemUi = false,
    )

    @Test
    fun home() {
        paparazzi.snapshot {
            AppTheme {
                HomeScreen(
                    stars = mapOf(1 to 3, 2 to 2, 3 to 1),
                    isUnlocked = { it <= 4 },
                    onOpen = {},
                    onSandbox = {},
                )
            }
        }
    }

    @Test
    fun introScreen() {
        paparazzi.snapshot {
            AppTheme { IntroScreen(level = levelByNumber(2), onDone = {}) }
        }
    }

    @Test
    fun predictionFeedback() {
        paparazzi.snapshot {
            AppTheme {
                Column(Modifier.fillMaxWidth().background(Ink.base).padding(22.dp)) {
                    PredictionCard(lessonChecks.getValue(4), chosen = 1, onChoose = {})
                }
            }
        }
    }

    @Test
    fun introVisuals() {
        paparazzi.snapshot {
            AppTheme {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Ink.base)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Visual.entries.take(5).forEach { visual -> BeatVisual(visual, 1f) }
                }
            }
        }
    }

    @Test
    fun introVisualsPartTwo() {
        paparazzi.snapshot {
            AppTheme {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Ink.base)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Visual.entries.drop(5).take(5).forEach { visual -> BeatVisual(visual, 1f) }
                }
            }
        }
    }

    @Test
    fun levelBrief() {
        paparazzi.snapshot {
            AppTheme {
                LevelScreen(
                    level = levelByNumber(4),
                    best = 0,
                    onBack = {},
                    onSolved = { _, _ -> },
                    onNext = {},
                )
            }
        }
    }

    @Test
    fun levelBuild() {
        paparazzi.snapshot {
            AppTheme {
                LevelScreen(
                    level = levelByNumber(10),
                    best = 0,
                    onBack = {},
                    onSolved = { _, _ -> },
                    onNext = {},
                    initialPhase = LevelPhase.BUILD,
                )
            }
        }
    }

    @Test
    fun levelOverflow() {
        paparazzi.snapshot {
            AppTheme {
                LevelScreen(
                    level = levelByNumber(9),
                    best = 0,
                    onBack = {},
                    onSolved = { _, _ -> },
                    onNext = {},
                    initialPhase = LevelPhase.RESULT,
                    initialConfig = levelByNumber(9).naive!!,
                )
            }
        }
    }

    @Test
    fun guidedSimulation() {
        paparazzi.snapshot {
            AppTheme {
                LevelScreen(level = levelByNumber(1), best = 0, onBack = {},
                    onSolved = { _, _ -> }, onNext = {}, initialPhase = LevelPhase.RUN)
            }
        }
    }

    @Test
    fun retrievalExplanation() {
        val level = levelByNumber(2)
        val step = simulate(level, Config(retrieve = true, k = 5)).steps.single { it.label == "Retrieval" }
        paparazzi.snapshot {
            AppTheme {
                Column(Modifier.fillMaxWidth().background(Ink.base).padding(22.dp)) {
                    SimulationFrame(step, 568, level.budget)
                }
            }
        }
    }

    @Test
    fun overflowExplanation() {
        val level = levelByNumber(2)
        val step = simulate(level, Config()).steps.single { it.label == "Window check" }
        paparazzi.snapshot {
            AppTheme {
                Column(Modifier.fillMaxWidth().background(Ink.base).padding(22.dp)) {
                    SimulationFrame(step, 28024, level.budget)
                }
            }
        }
    }

    @Test
    fun levelResult() {
        paparazzi.snapshot {
            AppTheme {
                LevelScreen(
                    level = levelByNumber(6),
                    best = 0,
                    onBack = {},
                    onSolved = { _, _ -> },
                    onNext = {},
                    initialPhase = LevelPhase.RESULT,
                    initialConfig = levelByNumber(6).solution,
                )
            }
        }
    }
}
