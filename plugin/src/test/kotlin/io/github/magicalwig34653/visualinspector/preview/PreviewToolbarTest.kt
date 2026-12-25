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
    private val bar = previewToolbar(address, actions)

    /** The default tool window is too narrow to read an address next to the buttons. */
    @Test fun theAddressHasItsOwnRowAtEveryWidth() {
        for (width in listOf(320, 560, 1200)) {
            bar.setSize(width, 100)
            bar.doLayout()
            assertEquals(width, address.width)
            assertTrue(actions.y >= address.y + address.height)
        }
    }
}
