package io.github.magicalwig34653.visualinspector.related

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import io.github.magicalwig34653.visualinspector.bridge.AddressResolver
import io.github.magicalwig34653.visualinspector.bridge.BridgeMessageValidator
import java.nio.file.Path

/** What the page reports about the files behind it. Untrusted: anything unexpected is dropped. */
data class RelatedReport(
    val page: String,
    val docroot: String?,
    val includes: List<String>,
    val styles: List<String>,
    val scripts: List<String>,
) {
    companion object {
        private const val MAX_CHARS = 256_000
        private const val MAX_ITEMS = 100
        private const val MAX_TEXT = 512

        fun parse(raw: String?): RelatedReport? {
            if (raw == null || raw.length > MAX_CHARS) return null
            return try {
                val o = JsonParser.parseString(raw).asJsonObject
                RelatedReport(
                    page = o.get("page").asString.take(MAX_TEXT),
                    docroot = o.get("docroot")?.asString
                        ?.takeIf { it == "." || BridgeMessageValidator.isValidPath(it) },
                    includes = o.texts("includes"),
                    styles = o.texts("styles"),
                    scripts = o.texts("scripts"),
                )
            } catch (e: RuntimeException) { // not JSON, or a field of the wrong kind
                null
            }
        }

        private fun JsonObject.texts(name: String): List<String> =
            get(name)?.takeIf { it.isJsonArray }?.asJsonArray?.take(MAX_ITEMS)
                ?.mapNotNull { e -> e.takeIf { it.isJsonPrimitive }?.asString?.takeIf { it.length <= MAX_TEXT } }
                .orEmpty()
    }
}

/**
 * The project files of a page in the order the bar shows them: the page, its includes, stylesheets, scripts.
 * Only files that exist inside the project; dependencies (vendor, node_modules) are not the user's own.
 */
class RelatedFiles(private val base: Path, private val projectName: String) {

    /** [markup] are the files that own elements of the page. */
    fun resolve(report: RelatedReport, markup: Set<String>): List<String> {
        val sources = markup + report.includes.filter(BridgeMessageValidator::isValidPath)
        val addresses = AddressResolver(base, projectName, report.docroot, sources)
        val page = if (report.page.endsWith("/")) {
            INDEXES.firstNotNullOfOrNull { addresses.file(report.page + it) }
        } else {
            addresses.file(report.page)?.takeIf { it.extension() in PAGE_EXTENSIONS }
        }
        val includes = (report.includes + markup.sorted())
            .filter { BridgeMessageValidator.isValidPath(it) && addresses.exists(it) }
        val styles = report.styles.mapNotNull(addresses::file).filter { it.extension() == "css" }
        val scripts = report.scripts.mapNotNull(addresses::file).filter { it.extension() in SCRIPT_EXTENSIONS }
        return (listOfNotNull(page) + includes + styles + scripts)
            .filterNot { DEPENDENCY.containsMatchIn(it) }
            .distinct()
    }

    private fun String.extension() = substringAfterLast('.', "").lowercase()

    companion object {
        fun isScript(path: String) = path.substringAfterLast('.', "").lowercase() in SCRIPT_EXTENSIONS

        private val INDEXES = listOf("index.php", "index.html", "index.htm")
        private val PAGE_EXTENSIONS = setOf("php", "html", "htm")
        private val SCRIPT_EXTENSIONS = setOf("js", "mjs", "ts", "jsx", "tsx", "vue")
        private val DEPENDENCY = Regex("(^|/)(vendor|node_modules)/")
    }
}
