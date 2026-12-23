package io.github.magicalwig34653.visualinspector.css

import com.google.gson.JsonParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.nio.file.Files
import java.nio.file.Path

/** The `styles` messages of the PHP E2E test (real browser, real PHP) lead to the right lines of the fixture. */
class StyleResolverTest {
    private val fixtures = Path.of(System.getProperty("user.dir")).resolveSibling("test-fixtures")
    private val repo = fixtures.parent.toRealPath()
    private val golden = JsonParser.parseString(Files.readString(fixtures.resolve("protocol/styles-messages.json"))).asJsonObject
    private val resolver = StyleResolver(repo, "jetbrains-visual-inspector") { Files.readString(it) }

    private fun entries(raw: String): List<String> = resolver.resolve(StylesReport.parse(raw)!!).map {
        val where = if (it.line == null) it.path ?: "-" else "${it.path!!.removePrefix("test-fixtures/php-site/")}:${it.line}"
        "${it.title} | $where"
    }

    @Test fun inlineStyleAndEmbeddedRule() = assertEquals(
        listOf("style=\"…\" on this element | shop.php:21", ".hero h1, .hero .lead | shop.php:14"),
        entries(golden["lead"].toString()),
    )

    @Test fun externalRulesInCascadeOrderSkippingCommentsAndInactiveMedia() = assertEquals(
        listOf(".name  @media (min-width: 200px) | css/shop.css:14", ".name | css/shop.css:9", "span | css/base.css:2"),
        entries(golden["name"].toString()),
    )

    @Test fun selectorsTheBrowserRewritesStillFindTheirLine() = assertEquals(
        listOf(".products > li:first-child::before | css/shop.css:26", ".products li | css/shop.css:6"),
        entries(golden["item"].toString()),
    )

    @Test fun webRootIsFoundFromThePageFilesWhenTheServerDidNotSayIt() {
        val raw = golden["name"].asJsonObject.deepCopy().apply { remove("docroot") }.toString()
        assertEquals(listOf(".name  @media (min-width: 200px) | css/shop.css:14", ".name | css/shop.css:9", "span | css/base.css:2"), entries(raw))
    }

    @Test fun aStylesheetOutsideTheProjectOrNotCssIsNeverOpened() {
        for (href in listOf("/../../etc/passwd.css", "/css/%2e%2e/%2e%2e/secret.css", "/shop.php", "/missing.css")) {
            val raw = """{"tag":"p","sources":[],"inline":false,"rules":[{"selector":[".a"],"nth":0,"href":"$href"}]}"""
            assertEquals(href, listOf(".a | -"), entries(raw))
        }
    }

    @Test fun messagesOutsideTheSchemaAreDropped() {
        for (raw in listOf(null, "", "[]", "{}", """{"tag":"p","rules":"x"}""", "x".repeat(70_000),
            """{"tag":"p","sources":[],"inline":false,"rules":[{"selector":[],"nth":0,"href":"/a.css"}]}"""
        )) assertNull(raw?.take(80), StylesReport.parse(raw)?.takeIf { it.rules.isNotEmpty() })
    }

    @Test fun caretInACssFileNamesTheSelectorThereIncludingNesting() {
        val css = Files.readString(fixtures.resolve("php-site/css/shop.css"))
        assertEquals(".products li.active", CssRules.selectorAt(css, css.indexOf("background: #fff3c4")))
        assertEquals(":is(.card-like) .name", CssRules.selectorAt(css, css.indexOf("color: #055")))
        assertEquals(".name", CssRules.selectorAt(css, css.indexOf("letter-spacing")))
        assertNull(CssRules.selectorAt(css, 0))
    }

    @Test fun caretInAStyleBlockOfAPhpPageNamesTheSelectorThere() {
        val page = Files.readString(fixtures.resolve("php-site/shop.php"))
        assertEquals(".hero h1, .hero .lead", CssRules.selectorInPage(page, page.indexOf("#1d4f91")))
        assertNull(CssRules.selectorInPage(page, page.indexOf("Level heading")))
    }

    @Test fun aClosingTagInsideAPhpStringDoesNotEndThePhpBlock() {
        val text = "<?php \$a = 'x ?> <b>'; // don't ?><p><?= \"?>\" /* ?> */ ?></p><?php \$h = <<<EOT\n?> <i>\nEOT;\n?><u>"
        val blanked = PhpBlocks.blank(text)
        assertEquals(text.length, blanked.length)
        assertEquals("<p></p><u>", blanked.replace(Regex("\\s+"), ""))
    }

    private fun declarations(entry: StyleEntry): List<String> = entry.declarations.map {
        "${it.name}: ${it.value} | ${it.line}" + (if (it.overridden) " | overridden" else "") + (it.computed?.let { c -> " | $c" } ?: "")
    }

    @Test fun eachRuleShowsItsPropertiesWithLineOverridingAndComputedValue() {
        val entries = resolver.resolve(StylesReport.parse(golden["name"].toString())!!)
        assertEquals(listOf("font-weight: 600 | 10 | 600"), declarations(entries[1]))
        assertEquals(listOf("font-weight: 400 | 2 | overridden | 600"), declarations(entries[2]))
    }

    @Test fun inlineStyleAndEmbeddedRulesShowTheirPropertiesAsWritten() {
        val entries = resolver.resolve(StylesReport.parse(golden["lead"].toString())!!)
        assertEquals(listOf("margin: 0 0 8px | 21 | 0px 0px 8px"), declarations(entries[0]))
        assertEquals(listOf("color: #1d4f91 | 14 | rgb(29, 79, 145)"), declarations(entries[1]))
    }

    @Test fun declarationsSkipCommentsStringsAndNestedRules() {
        val css = "a, .x {\n  /* c: d; */\n  content: \"};\";\n  --Mixed: 1;\n  & b { color: red; }\n  Background : url(a;b.png) !important\n}\n.y { top: 0 }"
        assertEquals(
            listOf("content: \"};\"", "--Mixed: 1", "background: url(a;b.png) !important"),
            CssRules.declarations(css, 0).map { "${it.name}: ${it.value}" },
        )
        assertEquals(css.indexOf("Background"), CssRules.declarations(css, 0).last().offset)
    }

    @Test fun aShorthandIsOverriddenOnlyWhenAllItsLonghandsAre() {
        val state = Cascade(
            set = setOf("margin-top", "margin-left", "color"), lost = setOf("margin-top"), inactive = false,
            shorthands = mapOf("margin" to listOf("margin-top", "margin-left")), computed = emptyMap(),
        )
        fun overridden(css: String) = state.describe(CssRules.declarations(css, 0)) { 1 }.map { it.overridden }
        assertEquals(listOf(false), overridden("a { margin: 0 }"))
        // Later in the same block wins, unless the earlier one is `!important`.
        assertEquals(listOf(true, false), overridden("a { margin-left: 0; margin: 1px }"))
        assertEquals(listOf(false, false), overridden("a { margin-left: 0 !important; margin: 1px }"))
        assertEquals(listOf(true, false), overridden("a { color: red; color: blue }"))
        // A name the browser does not hold is not judged.
        assertEquals(listOf(false), overridden("a { -webkit-thing: 1 }"))
    }
}
