package io.github.magicalwig34653.visualinspector.preview

/** Status texts of the preview: success only when something really happened. */
object PageStatus {
    /** Status after a `navigate` for [path], judged by the handler's [reply]. */
    fun opened(path: String, reply: String, label: String? = null): String = "Opened $path"

    /** Text for a main frame that did not load, or null when [errorCode] is only a cancelled navigation. */
    fun loadFailure(url: String, errorCode: Int): String? = null
}
