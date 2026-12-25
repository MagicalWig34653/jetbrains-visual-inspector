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
            listOf("MAX 480 css/site.css:20", "MAX 900 css/site.css:13", "MIN 1100 css/site.css:27"),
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

    private fun applies(query: String, width: Int) = MediaQueries.applies(query, width)

    @Test fun aRuleWithTwoBoundsAppliesOnlyBetweenThem() {
        val range = "(min-width: 600px) and (max-width: 899px)"
        assertEquals(Applies.NO, applies(range, 599))
        assertEquals(Applies.YES, applies(range, 700))
        assertEquals(Applies.NO, applies(range, 1280))
        assertEquals(Applies.YES, applies("screen and (400px < width <= 800px)", 800))
        assertEquals(Applies.YES, applies("(max-width: 400px), (min-width: 900px)", 1000))
        assertEquals(Applies.YES, applies("(max-width: 400px) or (min-width: 900px)", 1000))
        assertEquals(Applies.NO, applies("print and (max-width: 500px)", 400))
    }

    @Test fun aRuleWithAConditionBesideTheWidthIsNotClaimedToApply() {
        assertEquals(Applies.IF_OTHER, applies("(max-width: 600px) and (prefers-color-scheme: dark)", 400))
        assertEquals(Applies.IF_OTHER, applies("(max-width: 600px) and (max-height: 400px)", 400))
        assertEquals(Applies.IF_OTHER, applies("(max-width: 600px) and (min-width: 50vw)", 400))
        assertEquals(Applies.NO, applies("(max-width: 600px) and (prefers-color-scheme: dark)", 700))
    }

    @Test fun aBarAppliesWhenOneOfItsRulesDoes() {
        val found = resolver.resolve(MediaReport.parse(
            """{"sheets":[{"queries":["(min-width: 600px) and (max-width: 899px)"]}]}""")!!)
        val from600 = found.breakpoints.single { it.boundary.kind == MIN }
        assertEquals(Applies.YES, from600.appliesAt(700))
        assertEquals(Applies.NO, from600.appliesAt(1280))
    }

    @Test fun showsTheQueriesOfSheetsWithoutAProjectFileAndNamesUnreadableOnes() {
        val found = resolver.resolve(MediaReport.parse(
            """{"sheets":[{"queries":["(max-width: 500px)"]},{"href":"/@vite/gone.css","queries":["(max-width: 700px)"]},
                {"unread":"cdn.example.com/kit.css"}]}""")!!)
        assertEquals(listOf(500, 700), found.breakpoints.map { it.boundary.px })
        assertEquals(emptyList<Place>(), found.breakpoints.flatMap { it.places })
        assertEquals(listOf("cdn.example.com/kit.css"), found.unread)
    }

    @Test fun aProjectFileWinsOverWhatThePageReports() {
        val found = resolver.resolve(MediaReport.parse("""{"sheets":[{"href":"/css/site.css","queries":["(max-width: 77px)"]}]}""")!!)
        assertEquals(listOf(480, 900, 1100), found.breakpoints.map { it.boundary.px })
    }

    @Test fun dropsReportsThatAreNotWhatThePageScriptSends() {
        assertNull(MediaReport.parse("nonsense"))
        assertNull(MediaReport.parse("""{"sheets":1}"""))
        assertNull(MediaReport.parse(" ".repeat(70_000)))
        val report = MediaReport.parse("""{"sheets":[{"src":"../x.php:1"},{"href":"/../../etc/x.css"}]}""")!!
        assertEquals(emptySet<String>(), resolver.resolve(report).files)
    }
}
