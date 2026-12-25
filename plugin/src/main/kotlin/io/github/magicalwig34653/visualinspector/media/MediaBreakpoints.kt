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

/** A stylesheet of the page: a file behind an address, or the `<style>` tag at [src]. */
data class SheetRef(val href: String?, val src: SourceRef?)

/** What the page reports about its stylesheets. Untrusted: anything unexpected is dropped. */
data class MediaReport(val docroot: String?, val sheets: List<SheetRef>) {
    companion object {
        private const val MAX_CHARS = 64_000
        private const val MAX_SHEETS = 40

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
                    if (href == null && src == null) null else SheetRef(href, src)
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

data class Breakpoint(val boundary: Boundary, val places: List<Place>)

/** [files] are the project files read, so that edits in them refresh the bars. */
data class MediaResult(val breakpoints: List<Breakpoint>, val files: Set<String>)

/** Turns a [MediaReport] into one entry per width boundary. [read] returns the text whose offsets the IDE uses. */
class MediaBreakpoints(private val base: Path, projectName: String, private val read: (Path) -> String) {
    private val styles = StyleResolver(base, projectName, read)

    fun resolve(report: MediaReport): MediaResult {
        val places = sortedMapOf<Boundary, MutableSet<Place>>(compareBy<Boundary> { it.kind }.thenBy { it.px })
        val files = mutableSetOf<String>()
        val sources = report.sheets.mapNotNull { it.src?.path }.distinct()
        for (sheet in report.sheets) {
            val path = sheet.src?.path
                ?: sheet.href?.let { styles.fileOfStylesheet(report.docroot, sources, it) } ?: continue
            val file = (ProjectPathResolver.resolve(path, base) as? PathResolution.Resolved)?.file ?: continue
            val text = read(file)
            files += path
            var from = 0
            var css = text
            sheet.src?.let { src ->
                val block = CssRules.styleBlocks(text, src.offset.coerceAtMost(text.length)).firstOrNull()
                from = block?.first ?: 0
                css = block?.let { PhpBlocks.blank(text).substring(it.first, it.last + 1) }.orEmpty()
            }
            for (rule in MediaQueries.find(css)) {
                val offset = from + rule.offset
                val place = Place(path, offset, 1 + text.take(offset).count { it == '\n' })
                MediaQueries.boundaries(rule.query).forEach { places.getOrPut(it, ::linkedSetOf) += place }
            }
        }
        return MediaResult(places.map { Breakpoint(it.key, it.value.toList()) }, files)
    }
}
