package io.github.magicalwig34653.visualinspector.css

/** Blanks `<?php ... ?>` blocks to the same length (line breaks stay), so offsets remain file offsets. */
object PhpBlocks {
    fun blank(text: String): String {
        val out = StringBuilder(text)
        var start = text.indexOf("<?")
        while (start >= 0) {
            val end = endOf(text, start + 2)
            for (i in start until end) if (text[i] != '\n') out.setCharAt(i, ' ')
            start = text.indexOf("<?", end)
        }
        return out.toString()
    }

    private val HEREDOC = Regex("""<<<[ \t]*["']?([A-Za-z_]\w*)["']?""")

    /** Index after the `?>` that closes the block; strings, comments and heredocs may contain `?>`. */
    private fun endOf(text: String, from: Int): Int {
        var i = from
        while (i < text.length) {
            val c = text[i]
            when {
                text.startsWith("?>", i) -> return i + 2
                c == '\'' || c == '"' || c == '`' -> i = afterString(text, i)
                text.startsWith("/*", i) -> i = text.indexOf("*/", i + 2).let { if (it < 0) text.length else it + 2 }
                // `#[` opens an attribute, not a comment. A line comment also ends at `?>`.
                text.startsWith("//", i) || c == '#' && !text.startsWith("#[", i) -> {
                    while (i < text.length && text[i] != '\n' && !text.startsWith("?>", i)) i++
                }
                text.startsWith("<<<", i) -> {
                    val open = HEREDOC.matchAt(text, i)
                    i = if (open == null) i + 3 else {
                        val close = Regex("(?m)^[ \\t]*" + open.groupValues[1] + "\\b").find(text, open.range.last + 1)
                        close?.range?.last?.plus(1) ?: text.length
                    }
                }
                else -> i++
            }
        }
        return text.length
    }

    private fun afterString(text: String, quote: Int): Int {
        var i = quote + 1
        while (i < text.length) {
            if (text[i] == '\\') i += 2 else if (text[i] == text[quote]) return i + 1 else i++
        }
        return text.length
    }
}

/** One style rule of a stylesheet text. [chain] holds the enclosing selectors and its own; [offset] its start. */
data class CssRule(val chain: List<String>, val offset: Int, val end: Int)

/** The style rules of a CSS text in the order the browser lists them, with their positions. */
object CssRules {
    private val GROUPS = listOf("@media", "@supports", "@container", "@layer", "@scope", "@starting-style")

    private class Block(val chain: List<String>, val skipped: Boolean, val rule: Int)

    fun parse(css: String): List<CssRule> {
        val rules = mutableListOf<CssRule>()
        val open = ArrayDeque<Block>()
        val prelude = StringBuilder()
        var start = -1
        var depth = 0 // inside () or [] a `;` or brace belongs to the value
        var i = 0
        fun reset() {
            prelude.setLength(0)
            start = -1
        }
        while (i < css.length) {
            val c = css[i]
            if (css.startsWith("/*", i)) {
                i = css.indexOf("*/", i + 2).let { if (it < 0) css.length else it + 2 }
                prelude.append(' ')
                continue
            }
            if (start < 0 && !c.isWhitespace() && c != '}' && c != ';') start = i
            if (c == '"' || c == '\'') {
                var j = i + 1
                while (j < css.length && css[j] != c && css[j] != '\n') j += if (css[j] == '\\') 2 else 1
                val next = (j + 1).coerceAtMost(css.length)
                prelude.append(css, i, next)
                i = next
                continue
            }
            if (c == '\\' && i + 1 < css.length) {
                prelude.append(css, i, i + 2)
                i += 2
                continue
            }
            if (c == '(' || c == '[') depth++
            if ((c == ')' || c == ']') && depth > 0) depth--
            when {
                depth > 0 -> prelude.append(c)
                c == '{' -> {
                    val head = prelude.toString().trim().replace(Regex("\\s+"), " ")
                    val parent = open.lastOrNull()
                    val chain = parent?.chain.orEmpty()
                    val skipped = parent?.skipped == true
                    if (head.startsWith("@")) {
                        open.addLast(Block(chain, skipped || GROUPS.none { head.startsWith(it, ignoreCase = true) }, -1))
                    } else if (skipped || head.isEmpty()) {
                        open.addLast(Block(chain, true, -1))
                    } else {
                        rules += CssRule(chain + head, start, css.length)
                        open.addLast(Block(chain + head, false, rules.lastIndex))
                    }
                    reset()
                }
                c == '}' -> {
                    val block = open.removeLastOrNull()
                    if (block != null && block.rule >= 0) rules[block.rule] = rules[block.rule].copy(end = i + 1)
                    reset()
                }
                c == ';' -> reset()
                else -> prelude.append(c)
            }
            i++
        }
        return rules
    }

    private val NAME = Regex("-{0,2}[A-Za-z_][A-Za-z0-9_-]*")

    /** The declarations of the rule starting at [rule], without those of rules nested in it. */
    fun declarations(css: String, rule: Int): List<RawDeclaration> {
        var i = rule
        var depth = 0
        while (i < css.length) {
            val c = css[i]
            when {
                css.startsWith("/*", i) -> i = afterComment(css, i)
                c == '"' || c == '\'' -> i = afterString(css, i)
                c == '\\' -> i += 2
                c == '{' && depth == 0 -> return declarationList(css, i + 1, css.length)
                else -> {
                    if (c == '(' || c == '[') depth++
                    if ((c == ')' || c == ']') && depth > 0) depth--
                    i++
                }
            }
        }
        return emptyList()
    }

    /** The declarations inside the `style` attribute starting at [attribute]. */
    fun inlineDeclarations(page: String, attribute: Int): List<RawDeclaration> {
        var i = page.indexOf('=', attribute)
        if (i < 0) return emptyList()
        i++
        while (i < page.length && page[i].isWhitespace()) i++
        if (i >= page.length || page[i] != '"' && page[i] != '\'') return emptyList()
        val end = page.indexOf(page[i], i + 1)
        return if (end < 0) emptyList() else declarationList(page, i + 1, end)
    }

    /** Reads `name: value;` pairs from [from] until [to] or the closing brace of the block. */
    private fun declarationList(css: String, from: Int, to: Int): List<RawDeclaration> {
        val found = mutableListOf<RawDeclaration>()
        val piece = StringBuilder()
        var start = -1
        var depth = 0
        var i = from
        fun flush() {
            val colon = piece.indexOf(":")
            if (colon > 0) {
                var name = piece.substring(0, colon).trim()
                val value = piece.substring(colon + 1).trim().replace(Regex("\\s+"), " ")
                if (NAME.matches(name) && value.isNotEmpty()) {
                    if (!name.startsWith("--")) name = name.lowercase()
                    found += RawDeclaration(name, value, start)
                }
            }
            piece.setLength(0)
            start = -1
        }
        while (i < to) {
            val c = css[i]
            if (css.startsWith("/*", i)) {
                i = afterComment(css, i)
                piece.append(' ')
                continue
            }
            if (start < 0 && !c.isWhitespace() && c != ';' && c != '}') start = i
            if (c == '"' || c == '\'' || c == '\\') {
                val next = (if (c == '\\') i + 2 else afterString(css, i)).coerceAtMost(to)
                piece.append(css, i, next)
                i = next
                continue
            }
            if (c == '(' || c == '[') depth++
            if ((c == ')' || c == ']') && depth > 0) depth--
            when {
                depth > 0 -> piece.append(c)
                c == ';' -> flush()
                c == '}' -> break
                // A nested rule: what was read so far is its selector.
                c == '{' -> {
                    i = afterBlock(css, i, to)
                    piece.setLength(0)
                    start = -1
                    continue
                }
                else -> piece.append(c)
            }
            i++
        }
        flush()
        return found
    }

    private fun afterComment(css: String, at: Int): Int = css.indexOf("*/", at + 2).let { if (it < 0) css.length else it + 2 }

    private fun afterString(css: String, quote: Int): Int {
        var i = quote + 1
        while (i < css.length && css[i] != css[quote] && css[i] != '\n') i += if (css[i] == '\\') 2 else 1
        return (i + 1).coerceAtMost(css.length)
    }

    private fun afterBlock(css: String, brace: Int, to: Int): Int {
        var open = 0
        var i = brace
        while (i < to) {
            val c = css[i]
            when {
                css.startsWith("/*", i) -> i = afterComment(css, i)
                c == '"' || c == '\'' -> i = afterString(css, i)
                else -> {
                    if (c == '{') open++
                    i++
                    if (c == '}' && --open == 0) return i
                }
            }
        }
        return to
    }

    /** Selectors as the browser serializes them differ in quotes, spacing and a few spellings. */
    fun normalize(selector: String): String = selector
        .replace("\"", "").replace("'", "")
        .replace(Regex("\\s+"), " ").trim()
        .removePrefix("& ")
        .replace(Regex(" ?([>+~,()=]) ?"), "$1")
        .replace(Regex("(?<!:):(before|after|first-line|first-letter)\\b"), "::$1")
        .replace("(odd)", "(2n+1)").replace("(even)", "(2n)")
        .lowercase()

    /** The full selector of the innermost rule around [offset], as `querySelectorAll` takes it, or null. */
    fun selectorAt(css: String, offset: Int): String? {
        val rule = parse(css).lastOrNull { offset >= it.offset && offset < it.end } ?: return null
        return rule.chain.reduce { parent, own ->
            if ('&' in own) own.replace("&", ":is($parent)") else ":is($parent) $own"
        }
    }

    private val STYLE_BLOCK = Regex("""<style\b[^>]*>(.*?)(</style|\z)""", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

    /** Text of the `<style>` block opening at or after [from]; other text is not included. */
    fun styleBlocks(page: String, from: Int = 0): Sequence<IntRange> =
        STYLE_BLOCK.findAll(PhpBlocks.blank(page), from).map { it.groups[1]!!.range }

    /** Like [selectorAt], for a caret inside a `<style>` block of an HTML or PHP page. */
    fun selectorInPage(page: String, offset: Int): String? {
        val block = styleBlocks(page).firstOrNull { offset >= it.first && offset <= it.last + 1 } ?: return null
        return selectorAt(PhpBlocks.blank(page).substring(block.first, block.last + 1), offset - block.first)
    }
}
