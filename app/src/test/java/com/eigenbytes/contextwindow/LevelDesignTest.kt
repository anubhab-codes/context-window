package com.eigenbytes.contextwindow

import com.eigenbytes.contextwindow.engine.Block
import com.eigenbytes.contextwindow.engine.Config
import com.eigenbytes.contextwindow.engine.Failure
import com.eigenbytes.contextwindow.engine.Visual
import com.eigenbytes.contextwindow.engine.INTRO_BEAT_MILLIS
import com.eigenbytes.contextwindow.engine.INTRO_BEATS_PER_LEVEL
import com.eigenbytes.contextwindow.engine.lessonChecks
import com.eigenbytes.contextwindow.engine.levelByNumber
import com.eigenbytes.contextwindow.engine.levels
import com.eigenbytes.contextwindow.engine.simulate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelDesignTest {

    @Test
    fun `every level is solvable by its intended pipeline`() {
        for (level in levels) {
            val result = simulate(level, level.solution)
            assertTrue(
                "level ${level.number} (${level.title}) failed with ${result.failure}: " +
                    "quality ${result.quality}, window ${result.windowUsed}/${level.window}, " +
                    "spend ${result.total}/${level.budget}",
                result.solved,
            )
            assertTrue(
                "level ${level.number} should earn at least two stars, got ${result.stars}",
                result.stars >= 2,
            )
            assertTrue(
                "level ${level.number} solution should not exceed par ${level.par}, was ${result.total}",
                result.total <= level.par,
            )
        }
    }

    @Test
    fun `the naive approach fails for the reason the level teaches`() {
        for (level in levels) {
            val naive = level.naive ?: continue
            val result = simulate(level, naive)
            assertEquals(
                "level ${level.number} (${level.title}) should fail with ${level.naiveFailure}",
                level.naiveFailure,
                result.failure,
            )
        }
    }

    @Test
    fun `intended solutions use only blocks the level offers`() {
        for (level in levels) {
            for (block in Block.entries) {
                if (level.solution.uses(block)) {
                    assertTrue(
                        "level ${level.number} solution uses $block which is not allowed",
                        block in level.allowed,
                    )
                }
            }
        }
    }

    @Test
    fun `every level after the first teaches a failure mode`() {
        for (level in levels.drop(1)) {
            assertNotNull("level ${level.number} has no naive attempt", level.naive)
            assertNotNull("level ${level.number} has no designed failure", level.naiveFailure)
        }
    }

    @Test
    fun `chunking costs a quarter of whole documents`() {
        val level = levelByNumber(5)
        val chunked = simulate(level, Config(retrieve = true, k = 6, chunk = true))
        val whole = simulate(level, Config(retrieve = true, k = 6))
        assertEquals(6 * 256, chunked.contextTokens)
        assertEquals(6 * 700, whole.contextTokens)
        assertEquals(1.0, chunked.coverage, 0.0001)
        assertEquals(1.0, whole.coverage, 0.0001)
    }

    @Test
    fun `compaction silently drops the low salience figure`() {
        val level = levelByNumber(6)
        val plain = simulate(level, Config(retrieve = true, k = 2, tools = 1))
        val compacted = simulate(level, Config(retrieve = true, k = 2, tools = 1, compact = true))
        assertEquals(1.0, plain.coverage, 0.0001)
        assertEquals(0.0, compacted.coverage, 0.0001)
        assertTrue(compacted.total < plain.total)
        assertEquals(Failure.QUALITY, compacted.failure)
    }

    @Test
    fun `prompt caching removes most of the repeated prefix`() {
        val level = levelByNumber(8)
        val cached = simulate(level, Config(retrieve = true, k = 4, cache = true))
        val uncached = simulate(level, Config(retrieve = true, k = 4))
        assertTrue(cached.solved)
        assertEquals(Failure.BUDGET, uncached.failure)
        assertTrue(uncached.total - cached.total > 7_000)
    }

    @Test
    fun `isolation is the only way through level nine`() {
        val level = levelByNumber(9)
        val single = simulate(level, Config(retrieve = true, k = 8))
        val split = simulate(level, Config(retrieve = true, k = 8, subAgents = true))
        assertEquals(Failure.OVERFLOW, single.failure)
        assertTrue(split.solved)
        assertEquals(split.contextTokens, single.contextTokens)
    }

    @Test
    fun `three stars need a meaningfully cheaper pipeline`() {
        val level = levelByNumber(10)
        val lean = simulate(level, Config(retrieve = true, k = 7, chunk = true, cot = true, tools = 1))
        assertEquals(3, lean.stars)
        val wasteful = simulate(level, Config(retrieve = true, k = 7, chunk = true, cot = true, tools = 1, examples = 3))
        assertTrue(wasteful.total > lean.total)
        assertTrue(wasteful.stars < lean.stars)
    }

    @Test
    fun `every level explains itself before it is played`() {
        for (level in levels) {
            assertEquals("level ${level.number} must have six beats", INTRO_BEATS_PER_LEVEL, level.intro.size)
            assertEquals("level ${level.number} timing", 120_000, level.intro.size * INTRO_BEAT_MILLIS)
            for (beat in level.intro) {
                assertTrue("level ${level.number} has an untitled beat", beat.title.isNotBlank())
                assertTrue(
                    "level ${level.number} beat '${beat.title}' is too short to teach anything",
                    beat.body.length >= 80,
                )
                assertTrue(
                    "level ${level.number} beat '${beat.title}' is too long for a phone screen",
                    beat.body.length <= 230,
                )
            }
        }
    }

    @Test
    fun `each guided lesson has an independent prediction`() {
        assertEquals(levels.map { it.number }.toSet(), lessonChecks.keys)
        for ((number, check) in lessonChecks) {
            assertTrue("missing question for $number", check.question.isNotBlank())
            assertEquals(2, check.options.distinct().size)
            assertTrue(check.correct in check.options.indices)
            assertTrue(check.explanation.isNotBlank())
        }
    }

    @Test
    fun `every visual in the vocabulary is used by some level`() {
        val used = levels.flatMap { it.intro }.map { it.visual }.toSet()
        assertEquals(Visual.entries.toSet(), used)
    }

    @Test
    fun `simulation is deterministic`() {
        val level = levelByNumber(10)
        val first = simulate(level, level.solution)
        val second = simulate(level, level.solution)
        assertEquals(first, second)
    }

    @Test
    fun `overflow is reported before budget`() {
        val level = levelByNumber(2)
        val result = simulate(level, Config())
        assertEquals(Failure.OVERFLOW, result.failure)
        assertTrue(result.total > level.budget)
    }
}
