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
import kotlin.math.roundToInt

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
    fun `ledger reconciles with the unchanged game pricing across pipelines`() {
        for (level in levels) {
            val configs = mutableListOf(level.solution, Config())
            level.naive?.let { configs += it }
            for (block in level.allowed) {
                configs += when (block) {
                    Block.RETRIEVE -> level.solution.copy(retrieve = true, k = 1)
                    Block.CHUNK -> level.solution.copy(retrieve = true, chunk = true)
                    Block.COMPACT -> level.solution.copy(compact = true)
                    Block.EXAMPLES -> level.solution.copy(examples = 3)
                    Block.COT -> level.solution.copy(cot = true)
                    Block.TOOL -> level.solution.copy(tools = 2)
                    Block.SUB_AGENTS -> level.solution.copy(subAgents = true)
                    Block.CACHE -> level.solution.copy(cache = false)
                }
            }
            for (config in configs) {
                val result = simulate(level, config)
                val expected = 24 + (if (config.retrieve) 64 + config.k.coerceAtLeast(1) * 96 else 0) +
                    result.contextTokens + config.examples * 256 +
                    (256 + (if (config.cot) 128 else 0) + config.tools * 48) * level.turns +
                    (level.turns - 1) * (if (config.cache) (result.contextTokens * 0.10).roundToInt() else result.contextTokens) +
                    (if (config.compact) 32 else 0) + (if (config.subAgents) 88 else 0)
                assertEquals("pricing changed for level ${level.number}", expected, result.total)
                assertEquals(result.total, result.steps.sumOf { it.tokens })
                assertEquals("Quality check", result.steps.last().label)
                assertTrue(result.steps.all { it.explanation.isNotBlank() && it.calculation.isNotBlank() })
                assertTrue(result.steps.flatMap { it.bars }.all { it.limit >= 0 && it.value >= 0 })
            }
        }
    }

    @Test
    fun `first level explains the exact instruction context and output bill`() {
        val result = simulate(levelByNumber(1), Config())
        assertEquals(1480, result.total)
        assertEquals(listOf(24, 1200, 256), result.steps.filter { it.tokens > 0 }.map { it.tokens })
        assertEquals(1224, result.windowUsed)
        assertEquals(0.8, result.quality, 0.00001)
    }

    @Test
    fun `second level illustrates overflow versus selected evidence`() {
        val level = levelByNumber(2)
        val blocked = simulate(level, Config())
        assertEquals(Failure.OVERFLOW, blocked.failure)
        assertEquals(28024, blocked.windowUsed)
        val window = blocked.steps.single { it.label == "Window check" }
        assertTrue(window.explanation.contains("cannot be sent"))
        val selected = simulate(level, Config(retrieve = true, k = 5))
        assertEquals(4324, selected.total)
        assertEquals(3524, selected.windowUsed)
        assertTrue(selected.solved)
        assertTrue(selected.steps.single { it.label == "Retrieval" }.bars.any { it.label == "Required evidence found" && it.value == it.limit })
    }

    @Test
    fun `evidence map makes the top k cutoff visible`() {
        val level = levelByNumber(4)
        val miss = simulate(level, Config(retrieve = true, k = 5)).steps.single { it.label == "Retrieval" }.selection!!
        val hit = simulate(level, Config(retrieve = true, k = 6)).steps.single { it.label == "Retrieval" }.selection!!
        assertTrue(miss.tiles.single { it.rank == 6 }.needed)
        assertTrue(!miss.tiles.single { it.rank == 6 }.selected)
        assertTrue(hit.tiles.single { it.rank == 6 }.retained)
    }

    @Test
    fun `compaction and tool calls are charged once and not twice`() {
        val level = levelByNumber(6)
        val compact = simulate(level, level.solution.copy(compact = true))
        assertEquals(compact.contextTokens, compact.steps.single { it.label == "Context" }.tokens)
        assertEquals(32, compact.steps.single { it.label == "Compaction" }.tokens)
        assertEquals(48, compact.steps.single { it.label == "Tool calls" }.tokens)
        assertEquals(256, compact.steps.single { it.label == "Answer" }.tokens)
        assertEquals(compact.total, compact.steps.sumOf { it.tokens })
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
