package io.github.magicalwig34653.visualinspector.preview

import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.SwingUtilities

/** Address field and buttons in one row; in a narrow tool window the buttons go below, so the address stays. */
class PreviewToolbar(address: JComponent, private val actions: JComponent) : JPanel(BorderLayout()) {
    init {
        add(address, BorderLayout.CENTER)
        add(actions, BorderLayout.EAST)
    }

    override fun doLayout() {
        val place = if (width - actions.preferredSize.width < JBUI.scale(MIN_ADDRESS)) BorderLayout.SOUTH else BorderLayout.EAST
        if ((layout as BorderLayout).getConstraints(actions) != place) {
            add(actions, place) // moves it
            SwingUtilities.invokeLater { revalidate() } // the height changed
        }
        super.doLayout()
    }

    private companion object {
        const val MIN_ADDRESS = 260
    }
}
