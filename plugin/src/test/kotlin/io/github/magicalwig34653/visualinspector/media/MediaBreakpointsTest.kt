package io.github.magicalwig34653.visualinspector.media

import io.github.magicalwig34653.visualinspector.media.Boundary.Kind.MAX
import io.github.magicalwig34653.visualinspector.media.Boundary.Kind.MIN
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path

class MediaBreakpointsTest {
    private val fixtures = Path.of(System.getProperty("user.dir")).resolveSibling("test-fixtures")
    private val site = fixtures.resolve("responsive-site").toRealPath()
    private val resolver = MediaBreakpoints(site, "responsive-site") { Files.readString(it) }

    private fun bounds(query: String) = MediaQueries.boundaries(query).map { "${it.kind} ${it.px}" }

    @Test fun readsTheWidthBoundariesOfAQuery() {
        assertEquals(listOf("MAX 480"), bounds("screen and (max-width: 480px)"))
        assertEquals(listOf("MIN 600", "MAX 899"), bounds("(min-width:600px) and (max-width: 899.98px)"))
        assertEquals(listOf("MIN 640"), bounds("(min-width: 40em)"))
        assertEquals(listOf("MAX 599"), bounds("(width < 600px)"))
        assertEquals(listOf("MIN 401", "MAX 800"), bounds("(400px < width <= 800px)"))
        assertEquals(listOf("MAX 500", "MIN 900"), bounds("(max-width: 500px), (min-width: 900px)"))
    }

    @Test fun ignoresQueriesThatAreNotAboutTheScreenWidth() {
        for (query in listOf("print", "print and (max-width: 500px)", "not screen and (max-width: 500px)",
            "(prefers-color-scheme: dark)", "(max-height: 500px)", "(max-device-width: 500px)", "(min-width: calc(1px + 2px))")) {
            assertEquals(query, emptyList<String>(), bounds(query))
        }
    }

    @Test fun findsMediaRulesOutsideCommentsAndStrings() {
        val css = "/* @media (max-width: 1px) {} */\n.a { content: \"@media x {\" }\n@supports (a:b) { @media (max-width: 2px) { .b {} } }"
        val rules = MediaQueries.find(css)
        assertEquals(listOf("(max-width: 2px)"), rules.map { it.query })
        assertEquals(css.indexOf("@media (max-width: 2px)"), rules.single().offset)
    }

    @Test fun listsOneBarPerBoundaryWithTheLineOfItsRule() {
        val report = MediaReport.parse("""{"sheets":[{"href":"/css/site.css"},{"href":"/css/print.css"}]}""")!!
        val found = resolver.resolve(report)
        assertEquals(
            listOf("MAX 480 css/site.css:21", "MAX 900 css/site.css:14", "MIN 1100 css/site.css:28"),
            found.breakpoints.map { b -> "${b.boundary.kind} ${b.boundary.px} " + b.places.joinToString { "${it.path}:${it.line}" } },
        )
        assertEquals(setOf("css/site.css", "css/print.css"), found.files)
    }

    @Test fun readsStyleBlocksOfAPageWithFileOffsets() {
        val dir = Files.createTempDirectory("media").toRealPath()
        val page = "<?php \$a = 1; ?>\n<style>\n@media (max-width: 300px) { p {} }\n</style>\n"
        Files.writeString(dir.resolve("index.php"), page)
        val found = MediaBreakpoints(dir, "x") { Files.readString(it) }
            .resolve(MediaReport.parse("""{"sheets":[{"src":"index.php:${page.indexOf("<style")}"}]}""")!!)
        val place = found.breakpoints.single().places.single()
        assertEquals(page.indexOf("@media"), place.offset)
        assertEquals(3, place.line)
    }

    @Test fun dropsReportsThatAreNotWhatThePageScriptSends() {
        assertNull(MediaReport.parse("nonsense"))
        assertNull(MediaReport.parse("""{"sheets":1}"""))
        assertNull(MediaReport.parse(" ".repeat(70_000)))
        val report = MediaReport.parse("""{"sheets":[{"src":"../x.php:1"},{"href":"/../../etc/x.css"}]}""")!!
        assertEquals(emptySet<String>(), resolver.resolve(report).files)
    }
}
