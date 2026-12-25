package io.github.magicalwig34653.visualinspector.related

import com.intellij.ui.components.ActionLink
import com.intellij.ui.components.JBLabel
import com.intellij.util.ui.JBUI
import io.github.magicalwig34653.visualinspector.media.CAPTION_COLOR
import java.nio.file.Files
import java.nio.file.Path
import javax.swing.Scrollable
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RelatedFilesTest {
    private val repo = Path.of(System.getProperty("user.dir")).parent
    private val temp = Files.createTempDirectory("vi-related").toRealPath()

    @After fun tearDown() {
        temp.toFile().deleteRecursively()
    }

    private fun project(vararg files: String): Path {
        for (file in files) temp.resolve(file).also { Files.createDirectories(it.parent) }.let { Files.writeString(it, "") }
        return temp
    }

    /** The report a real browser sends for the shop page (written by the E2E test). */
    @Test fun theShopPageListsItsIncludeStylesheetsAndScript() {
        val report = RelatedReport.parse(Files.readString(repo.resolve("test-fixtures/protocol/related-files.json")))!!
        val site = "test-fixtures/php-site"
        assertEquals(
            listOf("$site/shop.php", "$site/partials/menu.php", "$site/css/shop.css", "$site/css/base.css", "$site/js/shop.js"),
            RelatedFiles(repo, "shop").resolve(report, setOf("$site/partials/menu.php", "$site/shop.php")),
        )
    }

    @Test fun includesWithoutMarkupAreListedAndDependenciesAreNot() {
        val base = project(
            "index.php", "lib/settings.php", "vendor/autoload.php", "node_modules/x/a.js", "vendor/theme.css",
        )
        val report = RelatedReport(
            "/", ".", listOf("index.php", "lib/settings.php", "vendor/autoload.php", "gone.php", "../x.php"),
            listOf("/vendor/theme.css", "/missing.css", "/%2e%2e/secret.css"), listOf("/node_modules/x/a.js", "/index.php"),
        )
        assertEquals(listOf("index.php", "lib/settings.php"), RelatedFiles(base, "p").resolve(report, emptySet()))
    }

    @Test fun thePageComesFirstAlsoUnderTheIdesOwnServer() {
        val base = project("site/page.html", "site/style.css", "site/app.js")
        val report = RelatedReport("/p/site/page.html", null, emptyList(), listOf("/p/site/style.css"), listOf("/p/site/app.js"))
        assertEquals(
            listOf("site/page.html", "site/style.css", "site/app.js"),
            RelatedFiles(base, "p").resolve(report, setOf("site/page.html")),
        )
    }

    @Test fun anythingUnexpectedInTheReportIsDropped() {
        assertNull(RelatedReport.parse(null))
        assertNull(RelatedReport.parse("nonsense"))
        assertNull(RelatedReport.parse("x".repeat(300_000)))
        val report = RelatedReport.parse("""{"page":"/a","docroot":"../x","includes":[1,{}],"styles":"no"}""")!!
        assertNull(report.docroot)
        assertEquals(listOf("1"), report.includes)
        assertTrue(report.styles.isEmpty() && report.scripts.isEmpty())
    }

    @Test fun theBarShowsOneLinkPerFileAndOpensItOnClick() {
        val opened = mutableListOf<String>()
        val bar = RelatedFilesBar { opened += it }
        assertFalse(bar.isVisible)
        bar.show(listOf("shop.php", "css/base.css", "admin/shop.php"))
        assertTrue(bar.isVisible)
        assertEquals(listOf("shop.php", "base.css", "admin/shop.php"), bar.links().map(ActionLink::getText))
        assertEquals("css/base.css", bar.links()[1].toolTipText)
        // The IDE's help text grey is below 4.5:1; the caption uses the plugin's own one.
        val caption = bar.links()[0].parent.components.filterIsInstance<JBLabel>().single()
        assertEquals(CAPTION_COLOR, caption.foreground)
        assertTrue(bar.links().all { it.preferredSize.height >= JBUI.scale(20) })
        bar.links()[1].doClick()
        assertEquals(listOf("css/base.css"), opened)
        bar.show(emptyList())
        assertFalse(bar.isVisible)
        assertTrue(bar.links().isEmpty())
    }

    @Test fun aLongListShowsWholeRowsOnly() {
        val bar = RelatedFilesBar {}
        bar.show(List(40) { "blocks/block-$it.php" })
        val list = bar.links()[0].parent
        list.setSize(300, 10_000)
        list.doLayout()
        val height = (list as Scrollable).preferredScrollableViewportSize.height
        assertTrue(height < list.preferredSize.height)
        assertTrue(bar.links().none { it.y < height && it.y + it.height > height })
    }
}
