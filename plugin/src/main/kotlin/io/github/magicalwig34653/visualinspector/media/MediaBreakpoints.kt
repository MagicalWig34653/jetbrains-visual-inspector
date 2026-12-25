package io.github.magicalwig34653.visualinspector.media

import com.google.gson.JsonParser
import io.github.magicalwig34653.visualinspector.bridge.BridgeMessageValidator
import io.github.magicalwig34653.visualinspector.bridge.PathResolution
import io.github.magicalwig34653.visualinspector.bridge.ProjectPathResolver
import io.github.magicalwig34653.visualinspector.css.CssRules
import io.github.magicalwig34653.visualinspector.css.PhpBlocks
import io.github.magicalwig34653.visualinspector.css.SourceRef
import io.github.magicalwig34653.visualinspector.css.StyleResolver
import java.nio.file.Path

/**
 * A stylesheet of the page: a file behind an address, or the `<style>` tag at [src]. [queries] are its media
 * queries as the page sees them; [unread] names a sheet the page was not allowed to read.
 */
data class SheetRef(val href: String?, val src: SourceRef?, val queries: List<String> = emptyList(), val unread: String? = null)

/** What the page reports about its stylesheets. Untrusted: anything unexpected is dropped. */
data class MediaReport(val docroot: String?, val sheets: List<SheetRef>) {
    companion object {
        private const val MAX_CHARS = 64_000
        private const val MAX_SHEETS = 40
        private const val MAX_QUERIES = 150
        private const val MAX_QUERY_CHARS = 200
        private const val MAX_NAME_CHARS = 100

        fun parse(raw: String?): MediaReport? {
            if (raw == null || raw.length > MAX_CHARS) return null
            return try {
                val o = JsonParser.parseString(raw).asJsonObject
                val sheets = o.getAsJsonArray("sheets").take(MAX_SHEETS).mapNotNull { item ->
                    val sheet = item.asJsonObject
                    val href = sheet.get("href")?.asString
                    val src = sheet.get("src")?.asString?.let { value ->
                        val path = value.substringBeforeLast(':', "").takeIf(BridgeMessageValidator::isValidPath)
                        val offset = value.substringAfterLast(':').toIntOrNull()?.takeIf { it >= 0 }
                        if (path == null || offset == null) null else SourceRef(path, offset)
                    }
                    val queries = sheet.getAsJsonArray("queries")?.take(MAX_QUERIES).orEmpty()
                        .map { it.asString.take(MAX_QUERY_CHARS) }
                    val unread = sheet.get("unread")?.asString?.filterNot { it.isISOControl() }?.take(MAX_NAME_CHARS)
                    if (href == null && src == null && queries.isEmpty() && unread == null) null
                    else SheetRef(href, src, queries, unread)
                }
                val docroot = o.get("docroot")?.asString?.takeIf { it == "." || BridgeMessageValidator.isValidPath(it) }
                MediaReport(docroot, sheets)
            } catch (e: RuntimeException) { // not JSON, or a field of the wrong kind
                null
            }
        }
    }
}

/** The `@media` rule behind a bar. */
data class Place(val path: String, val offset: Int, val line: Int)

/** One width boundary; [places] is empty when no project file has the rule. */
data class Breakpoint(val boundary: Boundary, val places: List<Place>, val queries: Set<String>) {
    /** Judged by the whole query of each rule, not by this boundary alone. */
    fun appliesAt(width: Int): Applies = queries.maxOfOrNull { MediaQueries.applies(it, width) } ?: Applies.NO
}

/** [files] are the project files read, so that edits in them refresh the bars. */
data class MediaResult(val breakpoints: List<Breakpoint>, val files: Set<String>, val unread: List<String>)

/** Turns a [MediaReport] into one entry per width boundary. [read] returns the text whose offsets the IDE uses. */
class MediaBreakpoints(private val base: Path, projectName: String, private val read: (Path) -> String) {
    private val styles = StyleResolver(base, projectName, read)

    private class Found {
        val places = linkedSetOf<Place>()
        val queries = linkedSetOf<String>()
    }

    fun resolve(report: MediaReport): MediaResult {
        val found = sortedMapOf<Boundary, Found>(compareBy<Boundary> { it.kind }.thenBy { it.px })
        val files = mutableSetOf<String>()
        val unread = linkedSetOf<String>()
        val sources = report.sheets.mapNotNull { it.src?.path }.distinct()
        fun add(query: String, place: Place?) = MediaQueries.boundaries(query).forEach {
            val bar = found.getOrPut(it, ::Found)
            bar.queries += query
            if (place != null) bar.places += place
        }
        for (sheet in report.sheets) {
            val path = sheet.src?.path
                ?: sheet.href?.let { styles.fileOfStylesheet(report.docroot, sources, it) }
            val file = path?.let { (ProjectPathResolver.resolve(it, base) as? PathResolution.Resolved)?.file }
            if (path == null || file == null) {
                sheet.unread?.let { unread += it }
                sheet.queries.forEach { add(it, null) }
                continue
            }
            val text = read(file)
            files += path
            var from = 0
            var css = text
            sheet.src?.let { src ->
                val block = CssRules.styleBlocks(text, src.offset.coerceAtMost(text.length)).firstOrNull()
                from = block?.first ?: 0
                css = block?.let { PhpBlocks.blank(text).substring(it.first, it.last + 1) }.orEmpty()
            }
            val rules = MediaQueries.find(css)
            for (rule in rules) {
                val offset = from + rule.offset
                add(rule.query, Place(path, offset, 1 + text.take(offset).count { it == '\n' }))
            }
            // A script may have written the rules: a .css or .html file says all there is, others may not.
            if (rules.isEmpty() && !path.endsWith(".css") && !path.endsWith(".html")) sheet.queries.forEach { add(it, null) }
        }
        return MediaResult(found.map { Breakpoint(it.key, it.value.places.toList(), it.value.queries) }, files, unread.toList())
    }
}
