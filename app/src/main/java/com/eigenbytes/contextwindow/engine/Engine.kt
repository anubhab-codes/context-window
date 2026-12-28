package com.eigenbytes.contextwindow.engine

import kotlin.math.roundToInt

/**
 * Pure deterministic teaching simulation. Every charged token appears exactly once in the
 * ledger. Checkpoints carry zero charge. Scores and costs retain the original game model.
 */
fun simulate(level: Level, config: Config): Result {
    val steps = mutableListOf<Step>()
    fun add(label: String, detail: String, tokens: Int, kind: StepKind, explanation: String,
        calculation: String, vararg bars: TraceBar, selection: TraceSelection? = null) {
        steps += Step(label, detail, tokens, kind, explanation, calculation, bars.toList(), selection)
    }
    val evidence = level.docs.filter { it.evidence }
    val documentTokens = level.docs.sumOf { it.tokens }
    val k = if (config.retrieve) config.k.coerceAtLeast(1) else level.docs.size
    val ranked = level.docs.sortedWith(compareByDescending<Doc> { it.relevance }.thenBy { it.id })
    val picked = if (config.retrieve) ranked.take(k) else level.docs
    val pickedIds = picked.map { it.id }.toSet()
    fun selection(afterCompaction: Boolean = false): TraceSelection =
        TraceSelection(ranked.take(12).mapIndexed { index, doc ->
            val selected = doc.id in pickedIds
            val retained = selected && !(afterCompaction && config.compact && doc.evidence && doc.salience < 0.5)
            TraceTile(index + 1, selected, doc.evidence, retained)
        }, level.docs.size)
    var covered = evidence.count { e -> picked.any { it.id == e.id } }
    val evidenceTotal = evidence.size
    var coverage = if (evidence.isEmpty()) 1.0 else covered.toDouble() / evidenceTotal
    val wholeSelected = picked.sumOf { it.tokens }
    val rawContext = picked.sumOf { if (config.retrieve && config.chunk) minOf(Cost.CHUNK, it.tokens) else it.tokens }
    var context = rawContext

    add("System prompt", "Instructions and tool schema", Cost.SYSTEM, StepKind.PROMPT,
        "Before the question is answered, the model receives instructions describing its role and how to respond. Those instructions take up space and count toward the bill.",
        "${Cost.SYSTEM} tokens of instructions",
        TraceBar("Instructions", Cost.SYSTEM, Cost.SYSTEM, TraceTone.BLUE))

    if (config.retrieve) {
        val retrievalCost = Cost.EMBED + k * Cost.PER_ITEM
        add("Retrieval", "Searched ${level.docs.size} documents; selected ${picked.size}", retrievalCost, StepKind.RETRIEVAL,
            "The query is converted to an embedding (a numeric representation). The retriever ranks documents and returns the top k. Only those results can provide evidence to the model. A low cutoff can miss essential facts.",
            "${Cost.EMBED} embed + ${k} × ${Cost.PER_ITEM} items = ${fmt(retrievalCost)}",
            TraceBar("Docs selected", picked.size, level.docs.size, TraceTone.BLUE),
            TraceBar("Required evidence found", covered, evidenceTotal, if (covered == evidenceTotal) TraceTone.GREEN else TraceTone.RED),
            selection = selection())
    }

    if (config.retrieve && config.chunk) {
        add("Chunk the documents", "Use passages instead of full documents", 0, StepKind.CHECK,
            "The same selected documents are represented by smaller passages. That reduces how much text enters the model, but does not change the ranking or recover evidence excluded by top-k.",
            "${fmt(wholeSelected)} whole-document tokens → ${fmt(rawContext)} chunk tokens",
            TraceBar("Whole documents", wholeSelected, wholeSelected, TraceTone.NEUTRAL),
            TraceBar("Selected chunks", rawContext, wholeSelected, TraceTone.GREEN))
    }

    if (config.compact) {
        val lost = evidence.count { e -> picked.any { it.id == e.id } && e.salience < 0.5 }
        context = (rawContext * Cost.COMPACT_RATIO).roundToInt()
        covered = (covered - lost).coerceAtLeast(0)
        if (evidence.isNotEmpty()) coverage = (coverage - lost.toDouble() / evidenceTotal).coerceAtLeast(0.0)
        add("Compaction", if (lost > 0) "$lost low-salience detail(s) lost" else "No required detail lost in this run",
            Cost.COMPACT, StepKind.COMPRESSION,
            "Compaction replaces the selected text with a shorter summary. This simulator keeps one quarter of the text and may drop low-salience evidence. A smaller context can cost less while making an answer less reliable.",
            "${fmt(rawContext)} × 25% = ${fmt(context)} context tokens; ${Cost.COMPACT} token compaction cost",
            TraceBar("Before compaction", rawContext, rawContext, TraceTone.NEUTRAL),
            TraceBar("Retained text", context, rawContext, TraceTone.GREEN),
            TraceBar("Required evidence retained", covered, evidenceTotal, if (lost > 0) TraceTone.RED else TraceTone.GREEN),
            selection = selection(afterCompaction = true))
    }

    add("Context", if (config.retrieve) "${picked.size} selected results enter the window" else "All ${level.docs.size} documents enter the window",
        context, StepKind.CONTEXT,
        "Context is the evidence the model actually gets to read. ${if (!config.retrieve) "Without retrieval, the entire corpus is included, even irrelevant material." else "With retrieval, excluded documents stay outside the model's view."} The game charges for the text that reaches the prompt.",
        "${if (config.compact) "Compressed context" else "Selected text"} = ${fmt(context)} tokens",
        TraceBar("Corpus before selection", documentTokens, maxOf(documentTokens, context), TraceTone.NEUTRAL),
        TraceBar("Text sent", context, maxOf(documentTokens, context), TraceTone.AMBER),
        TraceBar("Evidence retained", covered, evidenceTotal, if (covered == evidenceTotal) TraceTone.GREEN else TraceTone.RED),
        selection = if (config.retrieve) null else selection(afterCompaction = true))

    if (config.subAgents) {
        add("Sub-agents", "Split context into two isolated windows", Cost.SUB_AGENT, StepKind.PROMPT,
            "Two agents each process a slice of the material. The bill still includes all the context and a second setup overhead, but the window limit is applied separately to each agent. Real systems must also combine their results.",
            "${fmt(context)} ÷ 2 = ${fmt(context / 2)} context per window; +${Cost.SUB_AGENT} setup",
            TraceBar("Agent A context", context / 2, context, TraceTone.BLUE),
            TraceBar("Agent B context", context - context / 2, context, TraceTone.AMBER))
    }

    val examplesCost = config.examples * Cost.EXAMPLE
    if (config.examples > 0) {
        add("Worked examples", "Show a pattern for the desired output", examplesCost, StepKind.CONTEXT,
            "A few-shot prompt includes examples of the answer format or task. They can improve consistency but occupy context space and add cost each time. They cannot restore evidence the retriever missed.",
            "${config.examples} × ${Cost.EXAMPLE} = ${fmt(examplesCost)}",
            TraceBar("Example tokens", examplesCost, level.window, TraceTone.BLUE))
    }

    val perWindowContext = if (config.subAgents) context / 2 else context
    val windowUsed = Cost.SYSTEM + perWindowContext + examplesCost
    val overflow = windowUsed > level.window
    add("Window check", if (overflow) "Request cannot fit" else "Input fits in the window", 0,
        if (overflow) StepKind.WARNING else StepKind.CHECK,
        if (overflow) "The context window is a hard input limit in this game. This request cannot be sent. The later token amounts are only a hypothetical projection, not a completed run."
        else "The instructions, context and worked examples fit in one model request. That does not mean the full task is affordable: the token budget and quality still need to pass.",
        "${Cost.SYSTEM} instructions + ${fmt(perWindowContext)} context + ${fmt(examplesCost)} examples = ${fmt(windowUsed)} / ${fmt(level.window)}",
        TraceBar("Input window", windowUsed, level.window, if (overflow) TraceTone.RED else TraceTone.GREEN))

    if (config.tools > 0) {
        val toolCost = config.tools * Cost.TOOL * level.turns
        add("Tool calls", "${config.tools} lookup(s) per turn", toolCost, StepKind.TOOL,
            "A tool requests information from a known source rather than generating a plausible guess. In this game, lookup capability can verify exact figures. Tool calls have their own charge, counted once in the ledger.",
            "${config.tools} × ${Cost.TOOL} × ${level.turns} turn(s) = ${fmt(toolCost)}",
            TraceBar("Tool cost", toolCost, level.budget, TraceTone.BLUE))
    }
    if (config.cot) {
        val reasoningCost = Cost.COT * level.turns
        add("Reasoning", "Additional reasoning output", reasoningCost, StepKind.REASONING,
            "A complex question may need multiple facts combined. Allocating reasoning tokens can improve that kind of answer, but adds output cost. Reasoning is not a substitute for missing evidence.",
            "${Cost.COT} × ${level.turns} turn(s) = ${fmt(reasoningCost)}",
            TraceBar("Reasoning", reasoningCost, level.budget, TraceTone.BLUE))
    }
    val answerCost = Cost.ANSWER * level.turns
    add("Answer", "${level.turns} turn(s) of generated output", answerCost, StepKind.COMPLETION,
        "The model creates output after reading its prompt. The simulator uses a fixed answer length to isolate architecture choices, so changing the pipeline changes cost and quality even if the answer length stays the same.",
        "${Cost.ANSWER} output tokens × ${level.turns} turn(s) = ${fmt(answerCost)}",
        TraceBar("Answer output", answerCost, level.budget, TraceTone.AMBER))

    if (level.turns > 1) {
        val repeatPlain = (level.turns - 1) * context
        val perRepeat = if (config.cache) (context * Cost.CACHE_RATIO).roundToInt() else context
        val repeat = (level.turns - 1) * perRepeat
        add("Re-sent history", if (config.cache) "Stable context prefix discounted" else "Repeated context billed again",
            repeat, StepKind.CONTEXT,
            "Each follow-up request needs the relevant earlier context. The game models repeated context charges for later turns. Caching discounts an unchanged eligible prefix, but the text still takes up window space.",
            "(${level.turns} − 1) × ${fmt(perRepeat)} = ${fmt(repeat)}",
            TraceBar("Without cache", repeatPlain, repeatPlain, TraceTone.NEUTRAL),
            TraceBar("This pipeline", repeat, repeatPlain, if (config.cache) TraceTone.GREEN else TraceTone.AMBER))
    }

    val spend = steps.sumOf { it.tokens }
    val verified = config.tools >= 1 || (!config.retrieve && !config.compact)
    var quality = 0.30 + 0.50 * coverage
    val examplesBonus = minOf(config.examples, 3) * 0.05
    quality += examplesBonus
    val reasoningEffect = if (!level.needsReasoning) 0.0 else if (config.cot) 0.12 else -0.20
    quality += reasoningEffect
    val exactEffect = if (!level.needsExactFigure) 0.0 else if (verified) 0.05 else -0.22
    quality += exactEffect
    val noiseEffect = -level.noise * 0.04
    quality += noiseEffect
    quality = quality.coerceIn(0.0, 1.0)

    val failure = when {
        overflow -> Failure.OVERFLOW
        spend > level.budget -> Failure.BUDGET
        quality < level.threshold -> Failure.QUALITY
        else -> null
    }
    val qualityPct = (quality * 100).roundToInt()
    val thresholdPct = (level.threshold * 100).roundToInt()
    val qualityFormula = buildString {
        append("30 base + ${(coverage * 50).roundToInt()} evidence")
        fun term(value: Double, name: String) {
            val points = (value * 100).roundToInt()
            if (points != 0) append(" ${if (points > 0) "+" else "−"} ${kotlin.math.abs(points)} $name")
        }
        term(examplesBonus, "examples"); term(reasoningEffect, "reasoning")
        term(exactEffect, "verification"); term(noiseEffect, "noise")
        append(" = $qualityPct% (clamped 0–100)")
    }
    add("Budget check", if (spend > level.budget) "Projected spend exceeds budget" else "Projected spend is within budget",
        0, if (spend > level.budget) StepKind.WARNING else StepKind.CHECK,
        "Budget is the total token bill across the entire task, not the size of one request. Each charged ledger row contributes once. The game uses one simplified token unit; real providers price input, output and cached input differently.",
        "${fmt(spend)} total / ${fmt(level.budget)} budget",
        TraceBar("Projected spend", spend, level.budget, if (spend > level.budget) TraceTone.RED else TraceTone.GREEN))
    add("Quality check", if (quality < level.threshold) "Evidence or reasoning is insufficient" else "Projected quality meets the target",
        0, if (quality < level.threshold) StepKind.WARNING else StepKind.CHECK,
        "The simulator assigns a simple teaching score from evidence coverage, worked examples, reasoning, verification and corpus noise. This is a deterministic game score, not a real LLM confidence or accuracy metric. All three checks must pass.",
        qualityFormula,
        TraceBar("Quality score", qualityPct, 100, if (quality < level.threshold) TraceTone.RED else TraceTone.GREEN),
        TraceBar("Required score", thresholdPct, 100, TraceTone.NEUTRAL))

    val stars = when {
        failure != null -> 0
        spend <= (level.par * 0.75).roundToInt() -> 3
        spend <= level.par -> 2
        else -> 1
    }

    return Result(
        steps = steps, contextTokens = context, windowUsed = windowUsed, total = spend,
        coverage = coverage, quality = quality, stars = stars, failure = failure,
    )
}

internal fun fmt(value: Int): String = "%,d".format(value)
