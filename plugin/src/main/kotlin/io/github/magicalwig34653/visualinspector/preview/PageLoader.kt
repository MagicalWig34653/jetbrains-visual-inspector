package io.github.magicalwig34653.visualinspector.preview

/** Sends an address to the browser. */
class PageLoader(private val load: (String) -> Unit, private val loadAgain: (String) -> Unit) {
    fun go(url: String) = load(url)
}
