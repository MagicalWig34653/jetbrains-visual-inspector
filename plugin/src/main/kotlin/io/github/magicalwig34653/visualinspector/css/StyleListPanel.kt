package io.github.magicalwig34653.visualinspector.css

import com.intellij.openapi.Disposable
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.RangeMarker
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.ui.OnePixelSplitter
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

/**
 * The CSS rules of the clicked element, strongest first, and the properties of the chosen rule with the
 * overridden ones struck through; a click on either opens the line.
 */
class StyleListPanel(
    parent: Disposable,
    private val documentOf: (String) -> Document?,
    private val open: (StyleEntry) -> Unit,
) : JPanel(BorderLayout()) {
    private val header = JBLabel(EMPTY).apply { border = JBUI.Borders.empty(4, 8) }
    private val model = DefaultListModel<StyleEntry>()
    val list = JBList(model)
    private val propertiesHeader = JBLabel().apply { border = JBUI.Borders.empty(4, 8) }
    private val propertyModel = DefaultListModel<Declaration>()
    val properties = JBList(propertyModel)
    private val split = OnePixelSplitter(false, 0.5f)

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
        onActivate(list, ::activate)
        list.addListSelectionListener { showProperties() }
        properties.selectionMode = ListSelectionModel.SINGLE_SELECTION
        properties.emptyText.text = ""
        properties.cellRenderer = object : ColoredListCellRenderer<Declaration>() {
            override fun customizeCellRenderer(list: JList<out Declaration>, value: Declaration, index: Int, selected: Boolean, hasFocus: Boolean) {
                append(
                    "${value.name}: ${value.value}",
                    if (value.overridden) STRUCK else SimpleTextAttributes.REGULAR_ATTRIBUTES,
                )
                append(details(value))
                toolTipText = if (value.overridden) "Overridden by another declaration" else null
            }
        }
        onActivate(properties, ::activateProperty)
        split.firstComponent = column(header, list)
        split.secondComponent = column(propertiesHeader, properties)
        add(split, BorderLayout.CENTER)
    }

    /** Side by side halves each row of a narrow tool window, so there the properties go below the rules. */
    override fun doLayout() {
        split.orientation = width < JBUI.scale(NARROW)
        super.doLayout()
    }

    val stacked: Boolean get() = split.orientation

    private fun column(title: JBLabel, content: JList<*>) = JPanel(BorderLayout()).apply {
        add(title, BorderLayout.NORTH)
        add(JBScrollPane(content), BorderLayout.CENTER)
    }

    private fun onActivate(target: JList<*>, run: (Int) -> Unit) {
        target.addMouseListener(object : MouseAdapter() {
            override fun mouseClicked(e: MouseEvent) {
                val index = target.locationToIndex(e.point)
                if (index >= 0 && target.getCellBounds(index, index).contains(e.point)) run(index)
            }
        })
        target.registerKeyboardAction({ run(target.selectedIndex) }, KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), WHEN_FOCUSED)
    }

    private fun showProperties() {
        val entry = list.selectedIndex.takeIf { it in 0 until model.size }?.let(model::getElementAt)
        val shown = entry?.declarations.orEmpty()
        propertiesHeader.text = when {
            entry == null -> ""
            entry.line == null -> "Properties not available: the rule was not found in a project file"
            shown.isEmpty() -> "${entry.title} sets no properties"
            entry.cascade?.inactive == true -> "Properties of ${entry.title} (not applied right now)"
            shown.any { it.overridden } -> "Properties of ${entry.title} (struck through: overridden)"
            else -> "Properties of ${entry.title}"
        }
        // Keeps the chosen row while the file is edited.
        val selected = properties.selectedIndex
        propertyModel.clear()
        shown.forEach(propertyModel::addElement)
        if (selected in shown.indices) properties.selectedIndex = selected
    }

    fun show(element: String, entries: List<StyleEntry>) {
        header.text = if (entries.isEmpty()) "No CSS rules apply to $element" else "CSS rules of $element (strongest first)"
        forget()
        places = entries.map(::place)
        entries.forEach(model::addElement)
        if (entries.isNotEmpty()) list.selectedIndex = 0
        showProperties()
    }

    fun clear() {
        header.text = EMPTY
        forget()
        showProperties()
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
                reread(entry, document, marker.startOffset)
            } else {
                entry.copy(offset = 0, line = null, declarations = emptyList())
            }
            if (index == list.selectedIndex) showProperties()
        }
    }

    /** The rule at its new place, with its properties as they are written now. */
    private fun reread(entry: StyleEntry, document: Document, offset: Int): StyleEntry {
        val moved = entry.copy(offset = offset, line = 1 + document.getLineNumber(offset))
        val cascade = entry.cascade ?: return moved
        val text = document.text.let { if (entry.path?.endsWith(".css", ignoreCase = true) == true) it else PhpBlocks.blank(it) }
        val raw = if (entry.title.startsWith("style=")) CssRules.inlineDeclarations(text, offset)
            else CssRules.declarations(text, offset)
        // A changed property makes what the page computed at the click wrong.
        val same = raw.map { it.name to it.value } == entry.declarations.map { it.name to it.value }
        val current = if (same) cascade else cascade.copy(computed = emptyMap())
        return moved.copy(declarations = current.describe(raw) { 1 + document.getLineNumber(it) }, cascade = current)
    }

    val headerText: String get() = header.text

    val propertiesHeaderText: String get() = propertiesHeader.text

    fun activate(index: Int) {
        if (index in 0 until model.size && model[index].path != null) open(model[index])
    }

    /** Opens the line of one property of the chosen rule. */
    fun activateProperty(index: Int) {
        val rule = list.selectedIndex
        if (rule !in 0 until model.size || index !in 0 until propertyModel.size) return
        val declaration = propertyModel[index]
        open(model[rule].copy(offset = declaration.offset, line = declaration.line))
    }

    companion object {
        private const val NARROW = 700
        const val EMPTY = "Click an element in the preview to see its CSS rules here"

        private val STRUCK = SimpleTextAttributes(SimpleTextAttributes.STYLE_STRIKEOUT, null)

        private fun details(declaration: Declaration): String =
            "   line ${declaration.line}" + declaration.computed?.let { "   computed: $it" }.orEmpty()

        fun describe(declaration: Declaration): String =
            "${declaration.name}: ${declaration.value}" + details(declaration)

        fun where(entry: StyleEntry): String = when {
            entry.path == null -> "no file in this project"
            entry.line == null -> "${entry.path} (line not found)"
            else -> "${entry.path}:${entry.line}"
        }
    }
}
