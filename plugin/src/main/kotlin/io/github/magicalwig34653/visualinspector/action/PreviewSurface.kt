package io.github.magicalwig34653.visualinspector.action

import io.github.magicalwig34653.visualinspector.bridge.BridgeMessage

/** What the editor actions need from the preview panel. */
interface PreviewSurface {
    /** Why nothing can reach the page right now, in the user's words; null when it can. */
    val pageProblem: String?
    val loadedRelativePath: String?
    fun showsFile(relativePath: String): Boolean
    fun highlightSelector(selector: String)
    fun sendToPage(message: BridgeMessage)
    fun showStatus(text: String)
    fun openFile(relativePath: String)
    fun focusAddressBar()
}
