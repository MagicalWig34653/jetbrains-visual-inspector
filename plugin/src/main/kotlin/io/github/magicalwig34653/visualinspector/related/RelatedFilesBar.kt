package io.github.magicalwig34653.visualinspector.related

import com.intellij.ui.components.ActionLink
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.WrapLayout
import io.github.magicalwig34653.visualinspector.media.CAPTION_COLOR
import java.awt.BorderLayout
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Rectangle
import javax.swing.JPanel
import javax.swing.ScrollPaneConstants
import javax.swing.Scrollable

/** One link per file behind the previewed page; hidden while there is none. */
class RelatedFilesBar(private val open: (String) -> Unit) : JPanel(BorderLayout()) {
    /** Wraps the links to the width of the bar; a long list scrolls instead of pushing the preview away. */
    private val list = object : JPanel(WrapLayout(FlowLayout.LEFT, JBUI.scale(8), JBUI.scale(GAP))), Scrollable {
        /** Whole rows only: a half row looks like a broken list. */
        private fun rowHeight() = (components.maxOfOrNull { it.preferredSize.height } ?: 0) + JBUI.scale(GAP)
        override fun getPreferredScrollableViewportSize(): Dimension =
            preferredSize.let { Dimension(it.width, minOf(it.height, MAX_ROWS * rowHeight() + JBUI.scale(GAP))) }
        override fun getScrollableUnitIncrement(visible: Rectangle, orientation: Int, direction: Int) = rowHeight()
        override fun getScrollableBlockIncrement(visible: Rectangle, orientation: Int, direction: Int) = visible.height
        override fun getScrollableTracksViewportWidth() = true
        override fun getScrollableTracksViewportHeight() = false
    }

    private var shown: List<String> = emptyList()

    init {
        val scroll = JBScrollPane(
            list, ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED, ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER,
        )
        scroll.border = JBUI.Borders.empty()
        add(scroll, BorderLayout.CENTER)
        isVisible = false
    }

    /** [files] are project-relative paths. A name that occurs twice is shown with its folder. */
    fun show(files: List<String>) {
        if (files == shown) return
        shown = files
        val names = files.groupingBy { it.substringAfterLast('/') }.eachCount()
        list.removeAll()
        if (files.isNotEmpty()) {
            list.add(JBLabel("Files:").apply { foreground = CAPTION_COLOR })
        }
        for (file in files) {
            val name = file.substringAfterLast('/')
            val text = if (names.getValue(name) == 1 || '/' !in file) {
                name
            } else {
                file.substringBeforeLast('/').substringAfterLast('/') + "/" + name
            }
            list.add(FileLink(text) { open(file) }.apply { toolTipText = file })
        }
        isVisible = files.isNotEmpty()
        revalidate()
        repaint()
    }

    fun links(): List<ActionLink> = list.components.filterIsInstance<ActionLink>()

    /** A link's own size ignores borders, so the height is raised here. */
    private class FileLink(text: String, open: () -> Unit) : ActionLink(text, { open() }) {
        override fun getPreferredSize(): Dimension =
            super.getPreferredSize().apply { height = maxOf(height, JBUI.scale(MIN_TARGET)) }
    }

    private companion object {
        /** The smallest click target on a Mac, in points. */
        const val MIN_TARGET = 20
        const val MAX_ROWS = 3
        const val GAP = 2
    }
}
