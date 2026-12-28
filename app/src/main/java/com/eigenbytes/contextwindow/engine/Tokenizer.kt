package com.eigenbytes.contextwindow.engine

/**
 * Deliberately rough stand-in for a BPE tokenizer: words, punctuation and newlines split
 * apart, long words broken every four characters. Close enough to show why the same
 * sentence costs more in one language than another.
 */
object Tokenizer {

    private val pattern = Regex("""\s+|[\p{L}\p{N}]+|[^\s\p{L}\p{N}]""")

    fun pieces(text: String): List<String> {
        val out = mutableListOf<String>()
        for (match in pattern.findAll(text)) {
            val piece = match.value
            when {
                piece.isBlank() -> out += piece
                piece.length <= 4 -> out += piece
                piece.all { it.isDigit() } -> out += chunk(piece, 3)
                else -> out += chunk(piece, 4)
            }
        }
        return out
    }

    fun count(text: String): Int = pieces(text).count { it.isNotBlank() }

    private fun chunk(value: String, size: Int): List<String> {
        val pieces = mutableListOf<String>()
        var index = 0
        while (index < value.length) {
            val end = minOf(index + size, value.length)
            pieces += value.substring(index, end)
            index = end
        }
        return pieces
    }
}
