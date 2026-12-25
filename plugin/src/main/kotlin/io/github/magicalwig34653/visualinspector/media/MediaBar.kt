package io.github.magicalwig34653.visualinspector.media

import com.intellij.icons.AllIcons
import com.intellij.ui.JBColor
import com.intellij.ui.components.ActionLink
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBScrollPane
import com.intellij.util.ui.JBUI
import com.intellij.util.ui.UIUtil
import com.intellij.util.ui.WrapLayout
import java.awt.BorderLayout
import java.awt.Color
import java.awt.Cursor
import java.awt.Dimension
import java.awt.FlowLayout
import java.awt.Font
import java.awt.Graphics
import java.awt.Graphics2D
import java.awt.RenderingHints
import javax.swing.BoxLayout
import javax.swing.ButtonGroup
import javax.swing.JButton
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.JPopupMenu
import javax.swing.JToggleButton
import javax.swing.ScrollPaneConstants

private val PRESETS = listOf("Phone 390" to 390, "Tablet 768" to 768, "Desktop 1280" to 1280, "Full width" to null)
private val MAX_COLOR = JBColor(Color(0x1A7F37), Color(0x57AB5A))
private val MIN_COLOR = JBColor(Color(0x8250DF), Color(0xB083F0))
// The IDE's help text color stays below 4.5:1 on the dark tool window.
internal val CAPTION_COLOR = JBColor(Color(0x6C707E), Color(0x9DA0A8))
private const val VISIBLE_ROWS = 4
private const val MAX_UNREAD = 3

/**
 * Window widths and one bar per media-query boundary of the page. A click on a bar sets the preview to that
 * width ([setWidth], null is the full width); the link beside it opens the rule ([open]).
 */
class MediaBar(private val setWidth: (Int?) -> Unit, private val open: (Place) -> Unit) : JPanel(BorderLayout()) {
    private val rows = JPanel().apply { layout = BoxLayout(this, BoxLayout.Y_AXIS) }
    private val scroll = object : JBScrollPane(rows) {
        // More rows than this scroll, so the page keeps its room.
        override fun getPreferredSize(): Dimension {
            val size = super.getPreferredSize()
            val row = rows.components.firstOrNull()?.preferredSize?.height ?: 0
            // Half a row more shows that the list goes on.
            val limit = row * VISIBLE_ROWS + row / 2 + insets.top + insets.bottom
            return Dimension(size.width, minOf(size.height, limit))
        }
    }.apply { border = JBUI.Borders.empty() }
    private val presets = mutableMapOf<Int?, JToggleButton>()
    private val group = ButtonGroup()
    private val current = JBLabel()
    private val hint = JBLabel().apply {
        foreground = CAPTION_COLOR
        border = JBUI.Borders.empty(0, 8, 2, 8)
    }
    val note = JBLabel("No @media width rules in the stylesheets of this page").apply {
        foreground = CAPTION_COLOR
        border = JBUI.Borders.empty(0, 8, 4, 8)
        isVisible = false
    }
    private val missing = JPanel().apply {
        layout = BoxLayout(this, BoxLayout.Y_AXIS)
        border = JBUI.Borders.empty(2, 8, 4, 8)
        isVisible = false
    }
    private var shown: Pair<List<Breakpoint>?, List<String>> = null to emptyList()

    /** Width the page currently sees; bars whose query applies at it are filled. */
    var pageWidth: Int = 0
        set(value) {
            if (field == value) return
            field = value
            current.text = if (value > 0) "Page width: $value px" else ""
            repaint()
        }

    init {
        // Wraps in a narrow tool window, so no button is cut off.
        val top = JPanel(WrapLayout(FlowLayout.LEFT, 4, 2))
        for ((name, width) in PRESETS) {
            val button = JToggleButton(name).apply {
                addActionListener { setWidth(width) }
                // The IDE theme draws a pressed toggle like any button; the check mark shows the choice.
                addItemListener { icon = if (isSelected) AllIcons.Actions.Checked else null }
                isSelected = width == null
            }
            presets[width] = button
            group.add(button)
            top.add(button)
        }
        top.add(current)
        add(top, BorderLayout.NORTH)
        add(JPanel(BorderLayout()).apply {
            add(hint, BorderLayout.NORTH)
            add(scroll, BorderLayout.CENTER)
        }, BorderLayout.CENTER)
        add(JPanel(BorderLayout()).apply {
            add(note, BorderLayout.NORTH)
            add(missing, BorderLayout.SOUTH)
        }, BorderLayout.SOUTH)
        scroll.isVisible = false
        hint.isVisible = false
    }

    /** null: nothing is known about the page yet. [unread] names stylesheets the page could not read. */
    fun show(breakpoints: List<Breakpoint>?, unread: List<String> = emptyList()) {
        // The same again (a reload) leaves the bar as it is.
        if (shown == breakpoints to unread) return
        shown = breakpoints to unread
        rows.removeAll()
        val scale = maxOf(1280, (breakpoints?.maxOfOrNull { it.boundary.px } ?: 0) * 8 / 7)
        for (breakpoint in breakpoints.orEmpty()) rows.add(row(breakpoint, scale))
        val count = breakpoints?.size ?: 0
        scroll.isVisible = count > 0
        scroll.verticalScrollBarPolicy = if (count > VISIBLE_ROWS) ScrollPaneConstants.VERTICAL_SCROLLBAR_ALWAYS
        else ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED
        hint.isVisible = count > 0
        hint.text = "Click a bar to set that width" + if (count > VISIBLE_ROWS) " ($count widths, scroll for more)" else ""
        note.isVisible = breakpoints?.isEmpty() == true && unread.isEmpty()
        showUnread(unread)
        revalidate()
        repaint()
    }

    private fun showUnread(unread: List<String>) {
        missing.removeAll()
        missing.isVisible = unread.isNotEmpty()
        if (unread.isEmpty()) return
        val names = unread.take(MAX_UNREAD) +
            listOfNotNull(if (unread.size > MAX_UNREAD) "and ${unread.size - MAX_UNREAD} more" else null)
        for (line in listOf("Not checked for @media, the page may not read:") + names) {
            missing.add(JBLabel().apply {
                // Names come from the page: never as HTML.
                putClientProperty("html.disable", true)
                text = line
                foreground = UIUtil.getLabelForeground()
                toolTipText = "These stylesheets come from another address that does not allow reading them"
            })
        }
    }

    private fun row(breakpoint: Breakpoint, scale: Int): JPanel {
        val bar = BoundaryBar(breakpoint, scale)
        bar.addActionListener {
            // A preset stays marked only when the width is exactly that preset.
            val preset = presets[breakpoint.boundary.px]
            if (preset != null) preset.isSelected = true else group.clearSelection()
            setWidth(breakpoint.boundary.px)
        }
        return JPanel(BorderLayout(JBUI.scale(8), 0)).apply {
            border = JBUI.Borders.empty(1, 8)
            add(bar, BorderLayout.CENTER)
            add(ruleLink(breakpoint.places), BorderLayout.EAST)
            maximumSize = Dimension(Int.MAX_VALUE, preferredSize.height)
        }
    }

    private fun ruleLink(places: List<Place>): JComponent {
        val first = places.firstOrNull() ?: return JBLabel("no project file").apply {
            foreground = CAPTION_COLOR
            toolTipText = "The rule is not in a file of this project, for example added by a script"
        }
        val more = places.size - 1
        val name = first.path.substringAfterLast('/') + ":" + first.line + if (more > 0) " +$more" else ""
        val link = ActionLink(name) {}
        link.addActionListener {
            if (more == 0) open(first)
            else JPopupMenu().apply {
                places.forEach { place -> add("${place.path}:${place.line}").addActionListener { open(place) } }
            }.show(link, 0, link.height)
        }
        link.toolTipText = "Open the @media rule"
        return link
    }

    /** The range of widths the query covers, drawn on a ruler from 0 to [scale] pixels. */
    private inner class BoundaryBar(private val breakpoint: Breakpoint, private val scale: Int) : JButton() {
        private val boundary = breakpoint.boundary
        private val label = if (boundary.kind == Boundary.Kind.MAX) "up to ${boundary.px} px" else "from ${boundary.px} px"

        init {
            isContentAreaFilled = false
            isBorderPainted = false
            isRolloverEnabled = true
            cursor = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)
            toolTipText = "Set the preview to ${boundary.px} px"
            // The getter: the field of that name in Component is still empty here.
            getAccessibleContext().accessibleName = "Set width to ${boundary.px} px ($label)"
        }

        override fun getPreferredSize() = Dimension(JBUI.scale(160), JBUI.scale(22))

        override fun paintComponent(g: Graphics) {
            val g2 = g.create() as Graphics2D
            try {
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
                g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON)
                val max = boundary.kind == Boundary.Kind.MAX
                val edge = JBUI.scale(3)
                val at = (width.toLong() * boundary.px / scale).toInt()
                val x = if (max) 0 else at.coerceIn(0, width - edge)
                val span = if (max) at.coerceIn(edge, width) else width - x
                val applies = if (pageWidth > 0) breakpoint.appliesAt(pageWidth) else Applies.NO
                val color = if (max) MAX_COLOR else MIN_COLOR
                // A button frame over the whole row, filled while the pointer is on it or pressing it.
                val pressed = model.isArmed && model.isPressed
                if (pressed || model.isRollover) {
                    g2.color = Color(color.red, color.green, color.blue, if (pressed) 80 else 35)
                    g2.fillRoundRect(0, 0, width - 1, height - 1, JBUI.scale(6), JBUI.scale(6))
                }
                g2.color = if (model.isRollover || pressed) color else JBColor.border()
                g2.drawRoundRect(0, 0, width - 1, height - 1, JBUI.scale(6), JBUI.scale(6))
                val fill = when (applies) { Applies.YES -> 90; Applies.IF_OTHER -> 55; Applies.NO -> 30 }
                g2.color = Color(color.red, color.green, color.blue, fill)
                g2.fillRoundRect(x, 1, span, height - 2, JBUI.scale(6), JBUI.scale(6))
                g2.color = color
                if (hasFocus()) g2.drawRoundRect(0, 0, width - 1, height - 1, JBUI.scale(6), JBUI.scale(6))
                // The solid edge marks the boundary itself.
                g2.fillRect(if (max) x + span - edge else x, 1, edge, height - 2)
                g2.color = UIUtil.getLabelForeground()
                g2.font = if (applies == Applies.YES) font.deriveFont(Font.BOLD) else font
                val text = label + when (applies) {
                    Applies.YES -> " · applies"
                    Applies.IF_OTHER -> " · width fits"
                    Applies.NO -> ""
                }
                val room = width - g2.fontMetrics.stringWidth(text) - JBUI.scale(4)
                var textX = (x + JBUI.scale(8)).coerceAtMost(room).coerceAtLeast(0)
                // The label never crosses the boundary edge: it goes to the other side of it.
                val edgeAt = if (max) x + span - edge else x
                val textWidth = g2.fontMetrics.stringWidth(text)
                if (textX < edgeAt + edge && textX + textWidth > edgeAt) {
                    val after = edgeAt + edge + JBUI.scale(6)
                    val before = edgeAt - JBUI.scale(6) - textWidth
                    if (after <= room) textX = after else if (before >= 0) textX = before
                }
                g2.drawString(text, textX, (height + g2.fontMetrics.ascent - g2.fontMetrics.descent) / 2)
            } finally {
                g2.dispose()
            }
        }
    }
}
