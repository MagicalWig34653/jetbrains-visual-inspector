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
        listOf(".name  @media (min-width: 200px) | css/shop.css:14", ".name | css/shop.css:9"),
        entries(golden["name"].toString()),
    )

    @Test fun selectorsTheBrowserRewritesStillFindTheirLine() = assertEquals(
        listOf(".products > li:first-child::before | css/shop.css:26", ".products li | css/shop.css:6"),
        entries(golden["item"].toString()),
    )

    @Test fun webRootIsFoundFromThePageFilesWhenTheServerDidNotSayIt() {
        val raw = golden["name"].asJsonObject.deepCopy().apply { remove("docroot") }.toString()
        assertEquals(listOf(".name  @media (min-width: 200px) | css/shop.css:14", ".name | css/shop.css:9"), entries(raw))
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
}
