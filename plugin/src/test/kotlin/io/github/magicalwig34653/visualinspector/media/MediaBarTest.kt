package io.github.magicalwig34653.visualinspector.media

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import java.awt.Component
import java.awt.Container
import javax.swing.AbstractButton
import javax.swing.JLabel
import javax.swing.JPanel
import javax.swing.JToggleButton
import kotlin.math.pow

/** A platform test: the links of the bar need the IDE application. */
class MediaBarTest : BasePlatformTestCase() {
    private val widths = mutableListOf<Int?>()
    private val opened = mutableListOf<Place>()
    private val bar by lazy { MediaBar({ widths += it }) { opened += it } }
    private val phoneRule = Place("css/site.css", 120, 21)

    private fun buttons(of: Component = bar): List<AbstractButton> =
        listOfNotNull(of as? AbstractButton) + (of as? Container)?.components.orEmpty().flatMap(::buttons)

    private fun button(name: String) = buttons().single { it.text == name || it.accessibleContext.accessibleName == name }

    fun testThePresetsSetTheirWidth() {
        for (name in listOf("Phone 390", "Tablet 768", "Desktop 1280", "Full width")) button(name).doClick()
        assertEquals(listOf<Int?>(390, 768, 1280, null), widths.toList())
    }

    fun testOnlyTheChosenPresetCarriesAMark() {
        fun marked() = buttons().filter { it is JToggleButton && it.icon != null }.map { it.text }
        assertEquals(listOf("Full width"), marked())
        button("Phone 390").doClick()
        assertEquals(listOf("Phone 390"), marked())
    }

    fun testAClickOnABarSetsTheWidthAndTheSecondWayOpensTheRule() {
        bar.show(listOf(Breakpoint(Boundary(Boundary.Kind.MAX, 480), listOf(phoneRule), setOf("(max-width: 480px)"))))
        button("Set width to 480 px (up to 480 px)").doClick()
        button("site.css:21").doClick()
        assertEquals(listOf<Int?>(480), widths)
        assertEquals(listOf(phoneRule), opened)
    }

    fun testAPageWithoutQueriesSaysSo() {
        bar.show(emptyList())
        assertTrue(bar.note.isVisible)
        bar.show(listOf(Breakpoint(Boundary(Boundary.Kind.MIN, 900), listOf(phoneRule), setOf("(min-width: 900px)"))))
        assertTrue(!bar.note.isVisible)
    }

    private fun texts(of: Component = bar): List<String> =
        listOfNotNull((of as? JLabel)?.takeIf { it.isVisible }?.text) +
            (of as? Container)?.components.orEmpty().filter { it.isVisible }.flatMap(::texts)

    fun testAnUnreadableStylesheetIsNamedAndNoQueriesAreNotClaimed() {
        bar.show(emptyList(), listOf("cdn.example.com/kit.css"))
        assertTrue(!bar.note.isVisible)
        assertTrue(texts().any { "cdn.example.com/kit.css" in it })
    }

    fun testAReloadKeepsTheBarsAndAnotherPageDropsThem() {
        val bars = listOf(Breakpoint(Boundary(Boundary.Kind.MAX, 480), listOf(phoneRule), setOf("(max-width: 480px)")))
        bar.show(bars)
        val first = button("site.css:21")
        bar.show(bars)
        assertSame(first, button("site.css:21"))
        assertTrue(samePage("http://x/a.html#top", "http://x/a.html"))
        assertTrue(!samePage("http://x/b.html", "http://x/a.html"))
        assertTrue(!samePage("http://x/a.html", null))
    }

    fun testARuleWithoutAProjectFileHasNoLink() {
        bar.show(listOf(Breakpoint(Boundary(Boundary.Kind.MAX, 500), emptyList(), setOf("(max-width: 500px)"))))
        assertTrue("no project file" in texts())
        button("Set width to 500 px (up to 500 px)").doClick()
        assertEquals(listOf<Int?>(500), widths.toList())
    }

    private val content = JPanel()
    private var zoom = 0.0
    private val frame = WidthFrame(content) { zoom = it }

    private fun layOut(width: Int) {
        frame.setSize(width, 500)
        frame.doLayout()
    }

    fun testAWidthThatFitsIsShownAtThatWidthInTheMiddle() {
        frame.target = 390
        layOut(600)
        assertEquals(390, content.width)
        assertEquals(105, content.x)
        assertEquals(0.0, zoom)
    }

    fun testAWidthWiderThanTheWindowIsZoomedOutSoThatThePageStillSeesIt() {
        frame.target = 1280
        layOut(640)
        assertEquals(640, content.width)
        assertEquals(0.5, 1.2.pow(zoom), 1e-9)
    }

    fun testFullWidthFillsTheWindowWithoutZoom() {
        frame.target = 1280
        layOut(640)
        frame.target = null
        layOut(640)
        assertEquals(640, content.width)
        assertEquals(0.0, zoom)
    }
}
