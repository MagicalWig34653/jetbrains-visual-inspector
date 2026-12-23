package io.github.magicalwig34653.visualinspector.css

/** A declaration as written in the file; [offset] is where its name starts. */
data class RawDeclaration(val name: String, val value: String, val offset: Int)

/** One property of a rule as the list shows it. */
data class Declaration(
    val name: String,
    val value: String,
    val offset: Int,
    val line: Int,
    val overridden: Boolean,
    val computed: String?,
)

/**
 * What the page said about one rule: the longhands the browser holds for it ([set]), those another
 * declaration overrides ([lost]), how shorthands expand and what the element computes to.
 */
data class Cascade(
    val set: Set<String>,
    val lost: Set<String>,
    val inactive: Boolean,
    val shorthands: Map<String, List<String>>,
    val computed: Map<String, String>,
) {
    fun describe(raw: List<RawDeclaration>, lineOf: (Int) -> Int): List<Declaration> {
        // null: the browser does not hold this name for the rule, so nothing is claimed about it.
        val longhands = raw.map { declaration ->
            (shorthands[declaration.name] ?: listOf(declaration.name)).takeIf { set.containsAll(it) }
        }
        val important = raw.map { IMPORTANT.containsMatchIn(it.value) }
        return raw.mapIndexed { i, declaration ->
            val own = longhands[i]
            val overridden = own != null && own.all { longhand ->
                longhand in lost || (i + 1 until raw.size).any { j ->
                    longhands[j]?.contains(longhand) == true && (important[j] || !important[i])
                }
            }
            Declaration(
                declaration.name, declaration.value, declaration.offset, lineOf(declaration.offset), overridden,
                if (own == null || inactive) null else computed[declaration.name],
            )
        }
    }

    private companion object {
        val IMPORTANT = Regex("!\\s*important$", RegexOption.IGNORE_CASE)
    }
}
