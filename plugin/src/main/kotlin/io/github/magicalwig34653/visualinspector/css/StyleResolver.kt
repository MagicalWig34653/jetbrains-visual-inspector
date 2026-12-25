package io.github.magicalwig34653.visualinspector.css

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.magicalwig34653.visualinspector.bridge.BridgeMessageValidator
import io.github.magicalwig34653.visualinspector.bridge.PathResolution
import io.github.magicalwig34653.visualinspector.bridge.ProjectPathResolver
import java.net.URI
import java.nio.file.Path

data class SourceRef(val path: String, val offset: Int)

data class RuleRef(
    val selector: List<String>,
    val nth: Int,
    val href: String?,
    val src: SourceRef?,
    val media: String?,
    val state: RuleState,
)

/** Longhands a rule sets on the element and those of them that another declaration overrides. */
data class RuleState(val set: Set<String>, val lost: Set<String>, val inactive: Boolean = false)

/** What the page reports about the CSS of a clicked element. Untrusted: anything unexpected is dropped. */
data class StylesReport(
    val label: String,
    val docroot: String?,
    val sources: List<String>,
    val element: SourceRef?,
    val inline: Boolean,
    val rules: List<RuleRef>,
    val inlineState: RuleState,
    val shorthands: Map<String, List<String>>,
    val computed: Map<String, String>,
) {
    companion object {
        private const val MAX_CHARS = 256_000
        private const val MAX_PROPERTIES = 200
        private const val MAX_COMPUTED = 400
        private const val MAX_TEXT = 512
        private const val MAX_ITEMS = 50

        fun parse(raw: String?): StylesReport? {
            if (raw == null || raw.length > MAX_CHARS) return null
            return try {
                val o = JsonParser.parseString(raw).asJsonObject
                val tag = o.text("tag") ?: return null
                StylesReport(
                    label = o.text("label") ?: tag,
                    docroot = o.text("docroot")?.takeIf { it == "." || BridgeMessageValidator.isValidPath(it) },
                    sources = o.getAsJsonArray("sources").take(MAX_ITEMS).mapNotNull {
                        it.asString.takeIf(BridgeMessageValidator::isValidPath)
                    },
                    element = ref(o.text("element")),
                    inline = o.get("inline").asBoolean,
                    rules = o.getAsJsonArray("rules").take(MAX_ITEMS).mapNotNull { rule(it.asJsonObject) },
                    inlineState = state(o.getAsJsonObject("inlineState")),
                    shorthands = o.getAsJsonObject("shorthands")?.entrySet().orEmpty().take(MAX_PROPERTIES)
                        .associate { it.key.take(MAX_TEXT) to names(it.value.asJsonArray) },
                    computed = o.getAsJsonObject("computed")?.entrySet().orEmpty().take(MAX_COMPUTED)
                        .associate { it.key.take(MAX_TEXT) to it.value.asString.take(MAX_TEXT) },
                )
            } catch (e: RuntimeException) { // not JSON, or a field of the wrong kind
                null
            }
        }

        private fun rule(o: JsonObject): RuleRef? {
            val selector = o.getAsJsonArray("selector").take(8).map { it.asString }
            if (selector.isEmpty() || selector.any { it.isEmpty() || it.length > MAX_TEXT }) return null
            val nth = o.get("nth").asInt.takeIf { it >= 0 } ?: return null
            val href = o.text("href")
            val src = ref(o.text("src"))
            return if (href == null && src == null) null else RuleRef(selector, nth, href, src, o.text("media"), state(o))
        }

        private fun state(o: JsonObject?) = RuleState(
            names(o?.getAsJsonArray("set")).toSet(),
            names(o?.getAsJsonArray("lost")).toSet(),
            o?.get("inactive")?.asBoolean == true,
        )

        private fun names(array: JsonArray?): List<String> =
            array?.take(MAX_PROPERTIES)?.map { it.asString.take(MAX_TEXT) }.orEmpty()

        private fun ref(value: String?): SourceRef? {
            val cut = value?.lastIndexOf(':') ?: return null
            if (cut <= 0) return null
            val path = value.substring(0, cut).takeIf(BridgeMessageValidator::isValidPath) ?: return null
            val offset = value.substring(cut + 1).toIntOrNull()?.takeIf { it >= 0 } ?: return null
            return SourceRef(path, offset)
        }

        private fun JsonObject.text(name: String): String? =
            get(name)?.asString?.takeIf { it.isNotEmpty() && it.length <= MAX_TEXT }
    }
}

/** One line of the style list. Without [path] there is nothing to open; without [line] the line is unknown. */
data class StyleEntry(
    val title: String,
    val path: String?,
    val offset: Int,
    val line: Int?,
    val declarations: List<Declaration> = emptyList(),
    val cascade: Cascade? = null,
)

/** Turns a [StylesReport] into places in project files. [read] returns the text whose offsets the IDE uses. */
class StyleResolver(private val base: Path, private val projectName: String, private val read: (Path) -> String) {

    fun resolve(report: StylesReport): List<StyleEntry> {
        val inline = report.element?.takeIf { report.inline }?.let { element ->
            val text = textOf(element.path) ?: return@let null
            val attribute = styleAttribute(text, element.offset)
            val cascade = cascade(report, report.inlineState)
            entry("style=\"…\" on this element", element.path, text, attribute ?: element.offset).copy(
                declarations = attribute?.let {
                    cascade.describe(CssRules.inlineDeclarations(PhpBlocks.blank(text), it)) { at -> lineAt(text, at) }
                }.orEmpty(),
                cascade = cascade,
            )
        }
        return listOfNotNull(inline) + report.rules.map { resolve(report, it) }
    }

    /** The project file behind a stylesheet address, for callers without a click on an element. */
    fun fileOfStylesheet(docroot: String?, sources: List<String>, href: String): String? = stylesheet(
        StylesReport("", docroot, sources, null, false, emptyList(), RuleState(emptySet(), emptySet()), emptyMap(), emptyMap()),
        href,
    )

    private fun resolve(report: StylesReport, rule: RuleRef): StyleEntry {
        val title = rule.selector.joinToString(" ") + (rule.media?.let { "  @media $it" } ?: "")
        val src = rule.src
        if (src != null) {
            val text = textOf(src.path) ?: return StyleEntry(title, null, 0, null)
            val block = CssRules.styleBlocks(text, src.offset.coerceAtMost(text.length)).firstOrNull()
            val found = block?.let { find(PhpBlocks.blank(text).substring(it.first, it.last + 1), rule) }
            return if (found == null) StyleEntry(title, src.path, src.offset, null)
            else withDeclarations(entry(title, src.path, text, block.first + found), PhpBlocks.blank(text), cascade(report, rule.state))
        }
        val path = stylesheet(report, rule.href!!) ?: return StyleEntry(title, null, 0, null)
        val text = textOf(path) ?: return StyleEntry(title, null, 0, null)
        val found = find(text, rule) ?: return StyleEntry(title, path, 0, null)
        return withDeclarations(entry(title, path, text, found), text, cascade(report, rule.state))
    }

    private fun cascade(report: StylesReport, state: RuleState) =
        Cascade(state.set, state.lost, state.inactive, report.shorthands, report.computed)

    private fun withDeclarations(entry: StyleEntry, css: String, cascade: Cascade) = entry.copy(
        declarations = cascade.describe(CssRules.declarations(css, entry.offset)) { lineAt(css, it) },
        cascade = cascade,
    )

    private fun lineAt(text: String, offset: Int) = 1 + text.take(offset).count { it == '\n' }

    private fun entry(title: String, path: String, text: String, offset: Int) =
        StyleEntry(title, path, offset, lineAt(text, offset))

    private fun find(css: String, rule: RuleRef): Int? {
        val wanted = rule.selector.map(CssRules::normalize)
        val same = CssRules.parse(css).filter { it.chain.map(CssRules::normalize) == wanted }
        return (same.getOrNull(rule.nth) ?: same.singleOrNull())?.offset
    }

    private fun textOf(path: String): String? =
        (ProjectPathResolver.resolve(path, base) as? PathResolution.Resolved)?.let { read(it.file) }

    /**
     * The project file behind a stylesheet address. With the web root reported by the server it is exact;
     * otherwise the root is one of the folders above the page's files, and only a single hit counts.
     */
    private fun stylesheet(report: StylesReport, href: String): String? {
        val address = try {
            URI(href).path?.removePrefix("/")
        } catch (e: java.net.URISyntaxException) {
            null
        } ?: return null
        if (!address.endsWith(".css", ignoreCase = true)) return null
        fun exists(path: String) = ProjectPathResolver.resolve(path, base) is PathResolution.Resolved
        report.docroot?.let { root ->
            val path = if (root == ".") address else "$root/$address"
            if (exists(path)) return path
        }
        val roots = linkedSetOf("")
        for (source in report.sources) {
            var dir = source.substringBeforeLast('/', "")
            while (dir.isNotEmpty()) {
                roots += dir
                dir = dir.substringBeforeLast('/', "")
            }
        }
        val candidates = roots.map { if (it.isEmpty()) address else "$it/$address" }.toMutableList()
        // The IDE's own web server puts the project name in front of the path.
        if (address.startsWith("$projectName/")) candidates += address.removePrefix("$projectName/")
        return candidates.filter(::exists).distinct().singleOrNull()
    }

    /** Offset of the `style` attribute inside the start tag at [tag]. */
    private fun styleAttribute(text: String, tag: Int): Int? {
        if (tag >= text.length) return null
        val markup = PhpBlocks.blank(text)
        val attribute = Regex("""([^\s"'>/=]+)(\s*=\s*("[^"]*"|'[^']*'|[^\s>]+))?|>""")
        var from = markup.indexOf(' ', tag)
        while (from >= 0) {
            val match = attribute.find(markup, from) ?: return null
            if (match.value == ">") return null
            if (match.groupValues[1].equals("style", ignoreCase = true)) return match.range.first
            from = match.range.last + 1
        }
        return null
    }
}
