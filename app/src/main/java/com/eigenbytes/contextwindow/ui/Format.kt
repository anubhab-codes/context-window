package com.eigenbytes.contextwindow.ui

import android.content.Context
import com.eigenbytes.contextwindow.engine.levels

class ProgressStore(context: Context) {
    private val prefs = context.getSharedPreferences("progress", Context.MODE_PRIVATE)

    fun best(number: Int): Int = prefs.getInt("stars_$number", 0)

    fun all(): Map<Int, Int> = levels.associate { it.number to best(it.number) }

    fun record(number: Int, stars: Int) {
        if (stars > best(number)) {
            prefs.edit().putInt("stars_$number", stars).apply()
        }
    }

    fun isUnlocked(number: Int): Boolean = number == 1 || best(number - 1) > 0

    fun seenIntro(number: Int): Boolean = prefs.getBoolean("intro_$number", false)

    fun markIntroSeen(number: Int) {
        prefs.edit().putBoolean("intro_$number", true).apply()
    }

    fun totalStars(): Int = all().values.sum()
}

fun format(n: Int): String = "%,d".format(n)

fun pct(value: Double): String = "${(value * 100).toInt()}%"
