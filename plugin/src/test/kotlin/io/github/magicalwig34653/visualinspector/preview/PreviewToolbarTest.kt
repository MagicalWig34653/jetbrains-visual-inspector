package io.github.magicalwig34653.visualinspector.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.awt.Dimension
import javax.swing.JPanel
import javax.swing.JTextField

class PreviewToolbarTest {
    private val address = JTextField()
    private val actions = JPanel().apply { preferredSize = Dimension(280, 30) }
    private val bar = PreviewToolbar(address, actions)

    private fun layOut(width: Int) {
        bar.setSize(width, 100)
        bar.doLayout()
    }

    @Test fun inANarrowWindowTheButtonsGoBelowAndTheAddressKeepsTheFullWidth() {
        layOut(320)
        assertEquals(320, address.width)
        assertTrue(actions.y >= address.y + address.height)
    }

    @Test fun inAWideWindowEverythingIsOneRow() {
        layOut(320)
        layOut(700)
        assertEquals(420, address.width)
        assertEquals(420, actions.x)
    }
}
