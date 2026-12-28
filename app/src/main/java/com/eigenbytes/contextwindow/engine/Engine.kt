package com.eigenbytes.contextwindow.engine

import kotlin.math.roundToInt

/**
 * Runs one pipeline against one level. Pure and deterministic, so the UI can show a
 * projected cost while the player is still assembling the pipeline.
 */
fun simulate(level: Level, config: Config): Result {
    val steps = mutableListOf<Step>()
    var spend = Cost.SYSTEM
    steps += Step("System prompt", "Instructions and tool schema", Cost.SYSTEM, StepKind.PROMPT)

    val evidence = level.docs.filter { it.evidence }
    var context = 0
    var coverage = 1.0
    var visibleIds = level.docs.map { it.id }.toSet()
    var retrievalCost = 0

    if (!config.retrieve) {
        context = level.docs.sumOf { it.tokens }
        steps += Step(
            "Context",
            "All ${level.docs.size} documents pasted into the window",
            context,
            StepKind.CONTEXT,
        )
    } else {
        val k = config.k.coerceAtLeast(1)
        val ranked = level.docs.sortedWith(
            compareByDescending<Doc> { it.relevance }.thenBy { it.id },
        )
        val picked = ranked.take(k)
        visibleIds = picked.map { it.id }.toSet()
        context = picked.sumOf { if (config.chunk) minOf(Cost.CHUNK, it.tokens) else it.tokens }
        retrievalCost = Cost.EMBED + k * Cost.PER_ITEM
        steps += Step(
            "Retrieval",
            "Embedded the question, pulled back $k ${if (config.chunk) "chunks" else "documents"}",
            retrievalCost,
            StepKind.RETRIEVAL,
        )
        steps += Step(
            "Context",
            "${picked.size} ${if (config.chunk) "chunks" else "documents"} in the window",
            context,
            StepKind.CONTEXT,
        )
        val found = evidence.count { it.id in visibleIds }
        coverage = if (evidence.isEmpty()) 1.0 else found.toDouble() / evidence.size
    }

    if (config.compact) {
        val lost = evidence.count { it.id in visibleIds && it.salience < 0.5 }
        context = (context * Cost.COMPACT_RATIO).roundToInt()
        if (evidence.isNotEmpty()) {
            coverage = (coverage - lost.toDouble() / evidence.size).coerceAtLeast(0.0)
        }
        val detail = if (lost > 0) {
            "History compressed 4:1, $lost low-salience detail${if (lost == 1) "" else "s"} dropped"
        } else {
            "History compressed 4:1, nothing that mattered was lost"
        }
        steps += Step("Compaction", detail, Cost.COMPACT, StepKind.COMPRESSION)
    }

    if (config.subAgents) {
        steps += Step(
            "Sub-agents",
            "Work split across two isolated windows",
            Cost.SUB_AGENT,
            StepKind.PROMPT,
        )
    }

    val examplesCost = config.examples * Cost.EXAMPLE
    if (config.examples > 0) {
        steps += Step(
            "Examples",
            "${config.examples} worked example${if (config.examples == 1) "" else "s"} in the prompt",
            examplesCost,
            StepKind.CONTEXT,
        )
    }

    val perWindowContext = if (config.subAgents) context / 2 else context
    val windowUsed = Cost.SYSTEM + perWindowContext + examplesCost

    if (config.tools > 0) {
        steps += Step(
            "Tool calls",
            "${config.tools} lookup${if (config.tools == 1) "" else "s"} to check the figures",
            config.tools * Cost.TOOL,
            StepKind.TOOL,
        )
    }

    val answerPerTurn = Cost.ANSWER + (if (config.cot) Cost.COT else 0) + config.tools * Cost.TOOL
    val completion = answerPerTurn * level.turns
    val repeat = (level.turns - 1) * (if (config.cache) {
        (context * Cost.CACHE_RATIO).roundToInt()
    } else {
        context
    })

    steps += Step(
        "Answer",
        if (level.turns > 1) {
            "${level.turns} turns of output" + if (config.cot) ", thinking included" else ""
        } else {
            "Output" + if (config.cot) ", thinking included" else ""
        },
        completion,
        StepKind.COMPLETION,
    )

    if (level.turns > 1) {
        steps += Step(
            "Re-sent history",
            if (config.cache) {
                "Cached prefix, 90% cheaper on turns 2-${level.turns}"
            } else {
                "The same ${fmt(context)}-token prefix sent again on every turn"
            },
            repeat,
            StepKind.CONTEXT,
        )
    }

    spend += retrievalCost + context + examplesCost + completion + repeat +
        (if (config.compact) Cost.COMPACT else 0) + (if (config.subAgents) Cost.SUB_AGENT else 0)

    val verified = config.tools >= 1 || (!config.retrieve && !config.compact)
    var quality = 0.30 + 0.50 * coverage
    quality += minOf(config.examples, 3) * 0.05
    if (level.needsReasoning) quality += if (config.cot) 0.12 else -0.20
    if (level.needsExactFigure) quality += if (verified) 0.05 else -0.22
    quality -= level.noise * 0.04
    quality = quality.coerceIn(0.0, 1.0)

    if (windowUsed > level.window) {
        steps += Step(
            "Window",
            "${fmt(windowUsed)} tokens against a ${fmt(level.window)} window",
            0,
            StepKind.WARNING,
        )
    }

    val failure = when {
        windowUsed > level.window -> Failure.OVERFLOW
        spend > level.budget -> Failure.BUDGET
        quality < level.threshold -> Failure.QUALITY
        else -> null
    }

    val stars = when {
        failure != null -> 0
        spend <= (level.par * 0.75).roundToInt() -> 3
        spend <= level.par -> 2
        else -> 1
    }

    return Result(
        steps = steps,
        contextTokens = context,
        windowUsed = windowUsed,
        total = spend,
        coverage = coverage,
        quality = quality,
        stars = stars,
        failure = failure,
    )
}

internal fun fmt(value: Int): String = "%,d".format(value)
