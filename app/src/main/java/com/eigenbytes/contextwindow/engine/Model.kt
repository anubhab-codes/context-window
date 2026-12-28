package com.eigenbytes.contextwindow.engine

/** Token prices used by the simulation. One unit is one token. */
object Cost {
    const val SYSTEM = 24
    const val EMBED = 64
    const val PER_ITEM = 96
    const val EXAMPLE = 256
    const val COT = 128
    const val TOOL = 48
    const val COMPACT = 32
    const val ANSWER = 256
    const val CHUNK = 256
    const val COMPACT_RATIO = 0.25
    const val CACHE_RATIO = 0.10
    const val SUB_AGENT = 24 + EMBED
}

data class Doc(
    val id: String,
    val title: String,
    val tokens: Int,
    val relevance: Double,
    val evidence: Boolean = false,
    val salience: Double = 1.0,
)

data class Concept(val name: String, val body: String)

enum class Block {
    RETRIEVE,
    CHUNK,
    COMPACT,
    EXAMPLES,
    COT,
    TOOL,
    SUB_AGENTS,
    CACHE,
}

data class Level(
    val number: Int,
    val chapter: String,
    val title: String,
    val brief: String,
    val question: String,
    val corpus: String,
    val docs: List<Doc>,
    val window: Int,
    val budget: Int,
    val par: Int,
    val allowed: Set<Block>,
    val concept: Concept,
    val intro: List<IntroBeat>,
    val turns: Int = 1,
    val needsReasoning: Boolean = false,
    val needsExactFigure: Boolean = false,
    val noise: Int = 0,
    val threshold: Double = 0.8,
    val solution: Config,
    val naive: Config?,
    val naiveFailure: Failure?,
)

data class Config(
    val retrieve: Boolean = false,
    val k: Int = 0,
    val chunk: Boolean = false,
    val compact: Boolean = false,
    val examples: Int = 0,
    val cot: Boolean = false,
    val tools: Int = 0,
    val subAgents: Boolean = false,
    val cache: Boolean = false,
) {
    fun uses(block: Block): Boolean = when (block) {
        Block.RETRIEVE -> retrieve
        Block.CHUNK -> chunk
        Block.COMPACT -> compact
        Block.EXAMPLES -> examples > 0
        Block.COT -> cot
        Block.TOOL -> tools > 0
        Block.SUB_AGENTS -> subAgents
        Block.CACHE -> cache
    }
}

enum class StepKind { PROMPT, CONTEXT, RETRIEVAL, COMPRESSION, TOOL, COMPLETION, REASONING, CHECK, WARNING }

enum class TraceTone { AMBER, BLUE, GREEN, RED, NEUTRAL }
data class TraceBar(val label: String, val value: Int, val limit: Int, val tone: TraceTone = TraceTone.AMBER)
data class TraceTile(val rank: Int, val selected: Boolean, val needed: Boolean, val retained: Boolean)
data class TraceSelection(val tiles: List<TraceTile>, val corpusSize: Int)

data class Step(
    val label: String,
    val detail: String,
    val tokens: Int,
    val kind: StepKind,
    val explanation: String = "",
    val calculation: String = "",
    val bars: List<TraceBar> = emptyList(),
    val selection: TraceSelection? = null,
)

enum class Failure { OVERFLOW, BUDGET, QUALITY }

data class Result(
    val steps: List<Step>,
    val contextTokens: Int,
    val windowUsed: Int,
    val total: Int,
    val coverage: Double,
    val quality: Double,
    val stars: Int,
    val failure: Failure?,
) {
    val solved: Boolean get() = failure == null
}
