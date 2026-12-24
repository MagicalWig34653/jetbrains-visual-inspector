package io.github.magicalwig34653.visualinspector.preview

/** Sends an address to the browser. */
class PageLoader(private val load: (String) -> Unit, private val loadAgain: (String) -> Unit) {
    private var last: String? = null

    /** `JBCefBrowser.loadURL` silently drops the address it was last given, so "Go" needs [loadAgain] for it. */
    fun go(url: String) {
        if (url == last) loadAgain(url) else load(url)
        last = url
    }
}
