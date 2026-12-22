package io.github.magicalwig34653.visualinspector.css

import com.intellij.openapi.Disposable
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.RangeMarker
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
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
class StyleListPanel(
    parent: Disposable,
    private val documentOf: (String) -> Document?,
    private val open: (StyleEntry) -> Unit,
) : JPanel(BorderLayout()) {
    private val header = JBLabel(EMPTY).apply { border = JBUI.Borders.empty(4, 8) }
    private val model = DefaultListModel<StyleEntry>()
    val list = JBList(model)

    /** Where each row's rule is now: a marker moves with the text while the file is edited or reloaded. */
    private var places: List<Pair<Document, RangeMarker>?> = emptyList()

    init {
        EditorFactory.getInstance().eventMulticaster.addDocumentListener(object : DocumentListener {
            override fun documentChanged(event: DocumentEvent) = follow(event.document)
        }, parent)
        list.selectionMode = ListSelectionModel.SINGLE_SELECTION
        list.emptyText.text = ""
        list.cellRenderer = object : ColoredListCellRenderer<StyleEntry>() {
            override fun customizeCellRenderer(list: JList<out StyleEntry>, value: StyleEntry, index: Int, selected: Boolean, hasFocus: Boolean) {
                // Full text colour for both: the IDE's grey is below 4.5:1, and the file and line are what a click leads to.
                append(value.title, SimpleTextAttributes.REGULAR_BOLD_ATTRIBUTES)
                append("   " + where(value))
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
        forget()
        places = entries.map(::place)
        entries.forEach(model::addElement)
    }

    fun clear() {
        header.text = EMPTY
        forget()
    }

    private fun forget() {
        places.forEach { it?.second?.dispose() }
        places = emptyList()
        model.clear()
    }

    /** The marker covers the rule up to its `{`, so typing before or inside the selector keeps it. */
    private fun place(entry: StyleEntry): Pair<Document, RangeMarker>? {
        if (entry.path == null || entry.line == null) return null
        val document = documentOf(entry.path) ?: return null
        if (entry.offset >= document.textLength) return null
        // A `style` attribute has no brace of its own.
        val brace = if (entry.title.startsWith("style=")) -1 else document.immutableCharSequence.indexOf('{', entry.offset)
        val end = if (brace < 0) entry.offset + 1 else brace + 1
        return document to document.createRangeMarker(entry.offset, end)
    }

    private fun follow(changed: Document) {
        places.forEachIndexed { index, place ->
            val (document, marker) = place ?: return@forEachIndexed
            if (document !== changed) return@forEachIndexed
            val entry = model[index]
            model[index] = if (marker.isValid) {
                entry.copy(offset = marker.startOffset, line = 1 + document.getLineNumber(marker.startOffset))
            } else {
                entry.copy(offset = 0, line = null)
            }
        }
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
