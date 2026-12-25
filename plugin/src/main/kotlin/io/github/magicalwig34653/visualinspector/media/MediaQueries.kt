package io.github.magicalwig34653.visualinspector.media

import kotlin.math.ceil
import kotlin.math.floor

/** A width at which a media query starts ([Kind.MIN]) or stops ([Kind.MAX]) to apply, in CSS pixels. */
data class Boundary(val kind: Kind, val px: Int) {
    enum class Kind { MAX, MIN }
}

/** One `@media` rule of a stylesheet text. */
data class MediaRule(val offset: Int, val query: String)

/** Whether a query holds at a window width: [IF_OTHER] means the width fits but the query asks for more. */
enum class Applies { NO, IF_OTHER, YES }

object MediaQueries {
    private const val MAX_PX = 10_000
    private val SKIPPED = Regex("""/\*.*?(\*/|\z)|"(\\.|[^"\\\n])*"?|'(\\.|[^'\\\n])*'?""", RegexOption.DOT_MATCHES_ALL)
    private val RULE = Regex("""@media\b([^{};]*)\{""", RegexOption.IGNORE_CASE)

    fun find(css: String): List<MediaRule> {
        // Blanked to the same length, so offsets stay those of the text.
        val code = SKIPPED.replace(css) { " ".repeat(it.value.length) }
        return RULE.findAll(code).map { MediaRule(it.range.first, it.groupValues[1].trim().replace(Regex("\\s+"), " ")) }.toList()
    }

    private const val LENGTH = """(\d*\.?\d+)(px|em|rem)"""
    private val PREFIXED = Regex("""\(\s*(min|max)-width\s*:\s*$LENGTH\s*\)""")
    private val AFTER = Regex("""\bwidth\s*(<=|>=|<|>)\s*$LENGTH""")
    private val BEFORE = Regex("""$LENGTH\s*(<=|>=|<|>)\s*width\b""")
    private val NOT_A_WINDOW = Regex("""^\s*(not|(only\s+)?print)\b""")

    /** Width boundaries of a query list. Queries for print or negated ones say nothing about the window. */
    fun boundaries(query: String): List<Boundary> = query.lowercase().split(',')
        .filterNot { NOT_A_WINDOW.containsMatchIn(it) }
        .flatMap { part ->
            val found = mutableListOf<Pair<Int, Boundary>>()
            fun add(at: Int, kind: Boundary.Kind, number: String, unit: String, exclusive: Boolean) {
                val value = (number.toDoubleOrNull() ?: return) * (if (unit == "px") 1 else 16)
                // The last whole pixel at which the query still applies.
                val px = when (kind) {
                    Boundary.Kind.MAX -> if (exclusive) ceil(value).toInt() - 1 else floor(value).toInt()
                    Boundary.Kind.MIN -> if (exclusive) floor(value).toInt() + 1 else ceil(value).toInt()
                }
                if (px in 1..MAX_PX) found += at to Boundary(kind, px)
            }
            for (m in PREFIXED.findAll(part)) {
                val kind = if (m.groupValues[1] == "max") Boundary.Kind.MAX else Boundary.Kind.MIN
                add(m.range.first, kind, m.groupValues[2], m.groupValues[3], false)
            }
            for (m in AFTER.findAll(part)) {
                val (op, number, unit) = m.destructured
                add(m.range.first, if (op.startsWith("<")) Boundary.Kind.MAX else Boundary.Kind.MIN, number, unit, op.length == 1)
            }
            for (m in BEFORE.findAll(part)) {
                val (number, unit, op) = m.destructured
                add(m.range.first, if (op.startsWith("<")) Boundary.Kind.MIN else Boundary.Kind.MAX, number, unit, op.length == 1)
            }
            found.sortedBy { it.first }.map { it.second }
        }.distinct()

    private val ALTERNATIVES = Regex(""",|\s+or\s+""")
    private val WIDTH_CONDITION = Regex(
        """\(\s*(min|max)-width\s*:\s*$LENGTH\s*\)|""" +
            """\(\s*($LENGTH\s*(<=|>=|<|>)\s*)?width\s*((<=|>=|<|>)\s*$LENGTH\s*)?\)""",
    )
    private val NOTHING_MORE = Regex("""\b(only|screen|all|and)\b|\s+""")

    fun applies(query: String, width: Int): Applies = query.lowercase().split(ALTERNATIVES).maxOfOrNull { part ->
        val bounds = boundaries(part)
        val fits = bounds.isNotEmpty() && bounds.all {
            if (it.kind == Boundary.Kind.MAX) width <= it.px else width >= it.px
        }
        when {
            !fits || Regex("""\bnot\b""").containsMatchIn(part) -> Applies.NO
            NOTHING_MORE.replace(WIDTH_CONDITION.replace(part, ""), "").isEmpty() -> Applies.YES
            else -> Applies.IF_OTHER
        }
    } ?: Applies.NO
}
