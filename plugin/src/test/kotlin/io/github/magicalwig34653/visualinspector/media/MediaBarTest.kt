package io.github.magicalwig34653.visualinspector.media

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.Component
import java.awt.Container
import javax.swing.AbstractButton
import javax.swing.JPanel
import kotlin.math.pow

class MediaBarTest {
    private val widths = mutableListOf<Int?>()
    private val opened = mutableListOf<Place>()
    private val bar = MediaBar({ widths += it }) { opened += it }
    private val phoneRule = Place("css/site.css", 120, 21)

    private fun buttons(of: Component = bar): List<AbstractButton> =
        listOfNotNull(of as? AbstractButton) + (of as? Container)?.components.orEmpty().flatMap(::buttons)

    private fun button(name: String) = buttons().single { it.text == name || it.accessibleContext.accessibleName == name }

    @Test fun thePresetsSetTheirWidth() {
        for (name in listOf("Phone 390", "Tablet 768", "Desktop 1280", "Full width")) button(name).doClick()
        assertEquals(listOf<Int?>(390, 768, 1280, null), widths)
    }

    @Test fun aClickOnABarSetsTheWidthAndTheSecondWayOpensTheRule() {
        bar.show(listOf(Breakpoint(Boundary(Boundary.Kind.MAX, 480), listOf(phoneRule))))
        button("Set width to 480 px (up to 480 px)").doClick()
        button("site.css:21").doClick()
        assertEquals(listOf<Int?>(480), widths)
        assertEquals(listOf(phoneRule), opened)
    }

    @Test fun aPageWithoutQueriesSaysSo() {
        bar.show(emptyList())
        assertTrue(bar.note.isVisible)
        bar.show(listOf(Breakpoint(Boundary(Boundary.Kind.MIN, 900), listOf(phoneRule))))
        assertTrue(!bar.note.isVisible)
    }

    private val content = JPanel()
    private var zoom = 0.0
    private val frame = WidthFrame(content) { zoom = it }

    private fun layOut(width: Int) {
        frame.setSize(width, 500)
        frame.doLayout()
    }

    @Test fun aWidthThatFitsIsShownAtThatWidthInTheMiddle() {
        frame.target = 390
        layOut(600)
        assertEquals(390, content.width)
        assertEquals(105, content.x)
        assertEquals(0.0, zoom, 0.0)
    }

    @Test fun aWidthWiderThanTheWindowIsZoomedOutSoThatThePageStillSeesIt() {
        frame.target = 1280
        layOut(640)
        assertEquals(640, content.width)
        assertEquals(0.5, 1.2.pow(zoom), 1e-9)
    }

    @Test fun fullWidthFillsTheWindowWithoutZoom() {
        frame.target = 1280
        layOut(640)
        frame.target = null
        layOut(640)
        assertEquals(640, content.width)
        assertEquals(0.0, zoom, 0.0)
    }
}
