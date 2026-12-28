package com.eigenbytes.contextwindow.ui

import com.eigenbytes.contextwindow.engine.Block

data class BlockInfo(val title: String, val cost: String, val blurb: String)

val blockInfo: Map<Block, BlockInfo> = mapOf(
    Block.RETRIEVE to BlockInfo(
        "Retrieval",
        "64 + 96 per item",
        "Embed the question and pull back the closest k items. Cheaper than the whole corpus, and it can miss.",
    ),
    Block.CHUNK to BlockInfo(
        "Chunking",
        "256 per chunk",
        "Retrieve passages instead of whole documents, so more of the corpus fits in the same window.",
    ),
    Block.COMPACT to BlockInfo(
        "Compaction",
        "32, compresses 4:1",
        "Summarise the history to a quarter of its size. Cheap, and it drops detail without asking.",
    ),
    Block.EXAMPLES to BlockInfo(
        "Worked examples",
        "256 each",
        "Few-shot examples lift consistency on noisy input. Permanent prompt overhead on every call.",
    ),
    Block.COT to BlockInfo(
        "Chain of thought",
        "+128 output",
        "Give the model room to think before answering. Worth it on multi-hop questions, waste on lookups.",
    ),
    Block.TOOL to BlockInfo(
        "Tool calls",
        "48 each",
        "Look the figure up instead of inferring it. Turns a guess into a check.",
    ),
    Block.SUB_AGENTS to BlockInfo(
        "Sub-agents",
        "88 overhead, second window",
        "Split the work across two isolated windows so the limit applies per agent, not per task.",
    ),
    Block.CACHE to BlockInfo(
        "Prompt cache",
        "10% of the prefix",
        "Reuse the unchanged prefix across turns instead of paying for it again.",
    ),
)
