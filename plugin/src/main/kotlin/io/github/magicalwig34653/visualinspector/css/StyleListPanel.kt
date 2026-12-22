package io.github.magicalwig34653.visualinspector.css

import com.intellij.ui.ColoredListCellRenderer
import com.intellij.ui.SimpleTextAttributes
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBList
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import java.awt.BorderLayout
import java.awt.event.KeyEvent
import java.awt.event.MouseAdapter
import java.awt.event.MouseEvent
import javax.swing.DefaultListModel
import javax.swing.JList
import javax.swing.JPanel
import javax.swing.KeyStroke
import javax.swing.ListSelectionModel

/** The CSS rules of the clicked element, strongest first; a click opens the line. */
class StyleListPanel(private val open: (StyleEntry) -> Unit) : JPanel(BorderLayout()) {
    private val header = JBLabel(EMPTY).apply { border = JBUI.Borders.empty(4, 8) }
    private val model = DefaultListModel<StyleEntry>()
    val list = JBList(model)

    init {
        list.selectionMode = ListSelectionModel.SINGLE_SELECTION
        list.emptyText.text = ""
        list.cellRenderer = object : ColoredListCellRenderer<StyleEntry>() {
            override fun customizeCellRenderer(list: JList<out StyleEntry>, value: StyleEntry, index: Int, selected: Boolean, hasFocus: Boolean) {
                append(value.title)
                append("   " + where(value), SimpleTextAttributes.GRAYED_ATTRIBUTES)
                toolTipText = value.path
            }
        }
        list.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                val index = list.locationToIndex(e.point)
                if (index >= 0 && list.getCellBounds(index, index).contains(e.point)) activate(index)
            }
        })
        list.registerKeyboardAction({ activate(list.selectedIndex) }, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), WHEN_FOCUSED)
        add(header, BorderLayout.NORTH)
        add(JBScrollPane(list), BorderLayout.CENTER)
    }

    fun show(element: String, entries: List<StyleEntry>) {
        header.text = if (entries.isEmpty()) "No CSS rules apply to $element" else "CSS rules of $element (strongest first)"
        model.clear()
        entries.forEach(model::addElement)
    }

    fun clear() {
        header.text = EMPTY
        model.clear()
    }

    val headerText: String get() = header.text

    fun activate(index: Int) {
        if (index in 0 until model.size && model[index].path != null) open(model[index])
    }

    companion object {
        const val EMPTY = "Click an element in the preview to see its CSS rules here"

        fun where(entry: StyleEntry): String = when {
            entry.path == null -> "no file in this project"
            entry.line == null -> "${entry.path} (line not found)"
            else -> "${entry.path}:${entry.line}"
        }
    }
}
