package com.eigenbytes.contextwindow.engine

/** The small visual vocabulary the level intros are built from. */
enum class Visual {
    TOKENIZE,
    RECALL,
    CHUNK_COMPARE,
    WINDOW,
    RETRIEVE,
    CHUNK,
    EXAMPLES,
    SHRINK,
    TOOL,
    THINK,
    TURNS,
    SPLIT,
    LEDGER,
}

/**
 * One screen of a level's explainer: a caption plus a diagram that animates while it is
 * read. Beats are data so the content can be tested and rewritten without touching the UI.
 */
data class IntroBeat(val title: String, val body: String, val visual: Visual)
