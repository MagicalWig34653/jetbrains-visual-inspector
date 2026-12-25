package io.github.magicalwig34653.visualinspector.bridge

import java.net.URI
import java.nio.file.Path

/**
 * The project file behind an address of the previewed page. With the web root [docroot] reported by the server
 * it is exact; otherwise the root is one of the folders above the page's files [sources], and only a single hit
 * counts.
 */
class AddressResolver(
    private val base: Path,
    private val projectName: String,
    private val docroot: String?,
    sources: Collection<String>,
) {
    private val roots = linkedSetOf("").also { roots ->
        for (source in sources) {
            var dir = source.substringBeforeLast('/', "")
            while (dir.isNotEmpty() && roots.add(dir)) dir = dir.substringBeforeLast('/', "")
        }
    }

    fun file(address: String): String? {
        val path = try {
            URI(address).path?.removePrefix("/")
        } catch (e: java.net.URISyntaxException) {
            null
        } ?: return null
        docroot?.let { root ->
            val exact = if (root == ".") path else "$root/$path"
            if (exists(exact)) return exact
        }
        val candidates = roots.map { if (it.isEmpty()) path else "$it/$path" }.toMutableList()
        // The IDE's own web server puts the project name in front of the path.
        if (path.startsWith("$projectName/")) candidates += path.removePrefix("$projectName/")
        return candidates.filter(::exists).distinct().singleOrNull()
    }

    fun exists(path: String) = ProjectPathResolver.resolve(path, base) is PathResolution.Resolved
}
