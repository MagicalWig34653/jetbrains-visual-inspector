package io.github.magicalwig34653.visualinspector.action

import io.github.magicalwig34653.visualinspector.bridge.BridgeMessage

/** What the editor actions need from the preview panel. */
interface PreviewSurface {
    /** Why nothing can reach the page right now, in the user's words; null when it can. */
    val pageProblem: String?
    val loadedRelativePath: String?
    fun showsFile(relativePath: String): Boolean
    /** Frames what the CSS selector applies to; the panel reports the result when the page answers. */
    fun highlightSelector(selector: String)
    /** Same for a source location; [label] names it in that result. */
    fun highlight(message: BridgeMessage.Highlight, label: String)
    fun openFile(relativePath: String)
    fun focusAddressBar()
    fun clearHighlight()
}
