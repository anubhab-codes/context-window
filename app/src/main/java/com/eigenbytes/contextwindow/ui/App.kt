package com.eigenbytes.contextwindow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.eigenbytes.contextwindow.engine.levelByNumber
import com.eigenbytes.contextwindow.engine.levels

sealed interface Route {
    data object Home : Route
    data class Intro(val number: Int) : Route
    data class Level(val number: Int) : Route
    data object Sandbox : Route
}

@Composable
fun App() {
    val context = LocalContext.current
    val store = remember { ProgressStore(context) }
    var route by remember { mutableStateOf<Route>(Route.Home) }
    var stars by remember { mutableStateOf(store.all()) }

    BackHandler(enabled = route != Route.Home) { route = Route.Home }

    AppTheme {
        Surface(color = Ink.base, modifier = Modifier.fillMaxSize()) {
            when (val current = route) {
                Route.Home -> HomeScreen(
                    stars = stars,
                    isUnlocked = store::isUnlocked,
                    onOpen = {
                        route = if (store.seenIntro(it)) Route.Level(it) else Route.Intro(it)
                    },
                    onSandbox = { route = Route.Sandbox },
                )

                is Route.Intro -> {
                    val level = levelByNumber(current.number)
                    IntroScreen(
                        level = level,
                        onDone = {
                            store.markIntroSeen(level.number)
                            route = Route.Level(level.number)
                        },
                    )
                }

                is Route.Level -> {
                    val level = levelByNumber(current.number)
                    LevelScreen(
                        level = level,
                        best = stars[level.number] ?: 0,
                        onBack = { route = Route.Home },
                        onSolved = { number, earned ->
                            store.record(number, earned)
                            stars = store.all()
                        },
                        onIntro = { route = Route.Intro(level.number) },
                        onNext = {
                            route = if (level.number < levels.size) {
                                if (store.seenIntro(level.number + 1)) Route.Level(level.number + 1)
                                else Route.Intro(level.number + 1)
                            } else {
                                Route.Home
                            }
                        },
                    )
                }

                Route.Sandbox -> SandboxScreen(onBack = { route = Route.Home })
            }
        }
    }
}
