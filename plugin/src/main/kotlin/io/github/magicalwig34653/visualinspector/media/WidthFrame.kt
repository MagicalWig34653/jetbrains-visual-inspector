package io.github.magicalwig34653.visualinspector.media

import java.awt.Dimension
import javax.swing.JComponent
import javax.swing.JPanel
import kotlin.math.ln

/**
 * Shows [content] at the [target] width in CSS pixels. A window narrower than that keeps the page at the
 * target width by zooming out; [zoom] receives the browser's zoom level (factor 1.2 per step).
 */
class WidthFrame(private val content: JComponent, private val zoom: (Double) -> Unit) : JPanel(null) {
    var target: Int? = null
        set(value) {
            field = value
            revalidate()
            repaint()
        }

    /** Width the page sees. */
    val pageWidth: Int get() = target ?: width

    init {
        add(content)
    }

    override fun doLayout() {
        val wanted = target ?: width
        val shown = minOf(wanted, width)
        content.setBounds((width - shown) / 2, 0, shown, height)
        zoom(if (shown in 1 until wanted) ln(shown.toDouble() / wanted) / ln(1.2) else 0.0)
    }

    override fun getPreferredSize(): Dimension = content.preferredSize
}
