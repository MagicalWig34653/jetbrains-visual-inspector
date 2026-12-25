package io.github.magicalwig34653.visualinspector.preview

import javax.swing.JToggleButton

/**
 * The IDE theme draws a selected toggle button like any other button, so the label says the state. An item
 * listener, because the page switches the mode with `isSelected`, which fires no action.
 */
fun inspectToggleButton(): JToggleButton = JToggleButton("Inspect: on", true).apply {
    toolTipText = "Inspect mode: hover frames elements, click opens the source (Alt+click in the page also toggles). " +
        "Keyboard: Alt+arrow keys in the page choose an element, Enter opens it."
    addItemListener { text = if (isSelected) "Inspect: on" else "Inspect: off" }
}
