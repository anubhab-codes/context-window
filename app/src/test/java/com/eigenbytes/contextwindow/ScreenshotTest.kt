package com.eigenbytes.contextwindow

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.eigenbytes.contextwindow.engine.levelByNumber
import com.eigenbytes.contextwindow.ui.AppTheme
import com.eigenbytes.contextwindow.ui.HomeScreen
import com.eigenbytes.contextwindow.ui.LevelPhase
import com.eigenbytes.contextwindow.ui.LevelScreen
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
