package io.github.magicalwig34653.visualinspector.preview

import java.awt.BorderLayout
import javax.swing.JComponent
import javax.swing.JPanel

/** The address field has its own row: next to the buttons it is unreadable at the default tool window width. */
fun previewToolbar(address: JComponent, actions: JComponent): JPanel = JPanel(BorderLayout()).apply {
    add(address, BorderLayout.NORTH)
    add(actions, BorderLayout.SOUTH)
}
