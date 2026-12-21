package io.github.magicalwig34653.visualinspector.action

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.nio.file.Files
import java.nio.file.Path

class HighlightTargetTest : BasePlatformTestCase() {
    private val html = "<html><body><div class=\"a\"><span>hi</span> text</div></body></html>"

    fun testCaretMapsToEnclosingTagOffset() {
        val psi = myFixture.configureByText("index.html", html)
        assertEquals(html.indexOf("<span"), HighlightTarget.tagOffsetAt(psi, html.indexOf("hi<")))
        assertEquals(html.indexOf("<div"), HighlightTarget.tagOffsetAt(psi, html.indexOf(" text")))
        assertEquals(html.indexOf("<div"), HighlightTarget.tagOffsetAt(psi, html.indexOf("class")))
        assertEquals(html.indexOf("<span"), HighlightTarget.tagOffsetAt(psi, html.indexOf("</span")))
        assertEquals(html.indexOf("<body"), HighlightTarget.tagOffsetAt(psi, html.indexOf("</body")))
    }

    fun testAnyCaretInAVueComponentMapsToTheComponentFile() {
        val source = "<template>\n  <li class=\"item\">x</li>\n</template>\n"
        val psi = myFixture.configureByText("TodoItem.vue", source)
        assertEquals(0, HighlightTarget.tagOffsetAt(psi, source.indexOf("x<")))
    }

    fun testNextIndexCycles() {
        assertEquals(0, HighlightTarget.nextIndex(null, 3))
        assertEquals(2, HighlightTarget.nextIndex(1, 3))
        assertEquals(0, HighlightTarget.nextIndex(2, 3))
        assertEquals(1, HighlightTarget.nextIndex(0, null))
    }

    /** Code to preview on the real fixture: the offsets sent to the page are the ones the overlay tests expect. */
    fun testCaretOnStaticHtmlFixtureMapsToTheTagsTheOverlayHighlights() {
        val source = Files.readString(
            Path.of(System.getProperty("user.dir")).resolveSibling("test-fixtures/static-html/index.html"))
        val psi = myFixture.configureByText("index.html", source)
        assertEquals(source.indexOf("<span id=\"deep\""), HighlightTarget.tagOffsetAt(psi, source.indexOf("Deeply")))
        assertEquals(source.indexOf("<td>"), HighlightTarget.tagOffsetAt(psi, source.indexOf("Cell")))
        // The source has no <tbody>: a caret between the table and its row maps to the table, the nearest real tag.
        assertEquals(source.indexOf("<table"), HighlightTarget.tagOffsetAt(psi, source.indexOf("<tr>") - 1))
    }
}
