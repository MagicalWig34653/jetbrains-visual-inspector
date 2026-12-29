package io.github.magicalwig34653.visualinspector.preview

import io.github.magicalwig34653.visualinspector.action.HighlightMessages
import io.github.magicalwig34653.visualinspector.bridge.ErrorCode
import io.github.magicalwig34653.visualinspector.bridge.PageOutcome
import io.github.magicalwig34653.visualinspector.server.InspectorBundle
import java.net.URI
import java.net.URISyntaxException

/** Status texts of the preview: success only when something really happened. */
object PageStatus {
    private const val ERR_ABORTED = -3
    private const val ERR_CONNECTION_REFUSED = -102

    const val NOTHING_LOADED = "The preview has not loaded a page yet. Enter its address and press Go."
    const val NO_PAGE_TITLE = "No page loaded yet"
    const val NO_PAGE_STEPS = "HTML: open the file, right-click in its text, then Visual Inspector > " +
        "Open Current HTML File in Visual Inspector.\n" +
        "PHP: Tools > Copy PHP Server Command for Visual Inspector and run it in a terminal. " +
        "Then type the page address above and press Go.\n" +
        "Dev server: type its address above and press Go.\n" +
        "Keyboard in the preview: Alt+arrow keys choose an element, Enter opens it."
    const val STILL_LOADING = "The page is still loading. Try again in a moment."

    /** Status while the page's server is not trusted; the way to allow it is above the page. */
    fun inspectorOff(origin: String): String = "Inspector is off for ${origin.substringAfter("://")}."

    /** Status after a message from the page or an open from the IDE: plain words, never a code. */
    fun of(outcome: PageOutcome, inspect: Boolean = true): String = when (outcome) {
        is PageOutcome.Opened -> "Opened ${outcome.path}" + (outcome.label?.let { " ($it)" } ?: "")
        is PageOutcome.NotOpened -> "Could not open ${outcome.path}: " +
            if (outcome.reason == ErrorCode.DENIED) "it leads outside this project."
            else "the file is not in this project. Reload the page and try again."
        PageOutcome.Ready ->
            if (inspect) "Ready. Click an element on the page to open its code."
            else "Ready. Turn Inspect on, then click an element on the page to open its code."
        is PageOutcome.NoSource ->
            "Nothing opened: ${noSourceHint(outcome.element).replaceFirstChar { it.lowercase() }} " +
                "A script or PHP code may have built it."
        is PageOutcome.Refused -> "Nothing opened: " + when (outcome.reason) {
            ErrorCode.DENIED -> "this page is not trusted. Use the \"Trust …\" link above the page."
            ErrorCode.BAD_PATH -> "the page points to a file this project cannot open."
            ErrorCode.BAD_VERSION, ErrorCode.UNKNOWN_TYPE, ErrorCode.UNKNOWN_FIELD ->
                "the page and the plugin do not match. Reload the page."
            ErrorCode.BAD_JSON, ErrorCode.TOO_LARGE, ErrorCode.BAD_FIELD, ErrorCode.NOT_FOUND ->
                "the click could not be read. Reload the page and try again."
        }
    }

    /** Balloon text for an element without a source line; the status line says the same. */
    fun noSourceHint(element: String) = "No source line is known for $element."

    /** Status after the page answered how many places it framed for [label]. */
    fun highlighted(label: String, count: Int): String = when (count) {
        0 -> "Nothing visible on the page matches $label."
        1 -> "Highlighted $label in 1 place"
        else -> "Highlighted $label in $count places"
    }

    /** Status for what the page reported about its frames; null when there is nothing to say. */
    fun answered(label: String?, count: Int): String? = when {
        count == REMOVED -> "Highlight removed"
        count >= 0 && label != null -> highlighted(label, count)
        else -> null
    }

    /** The page's answer after frames were taken off it (Escape or "Remove Highlight"). */
    private const val REMOVED = -1

    /** Why nothing can reach the page right now, in the user's words; null when it can. */
    fun problem(loadFailure: String?, url: String?, trusted: Boolean, hasInspector: Boolean, ready: Boolean): String? =
        loadFailure ?: when {
            TrustedOrigins.originOf(url) == null -> NOTHING_LOADED
            !trusted -> HighlightMessages.untrusted()
            !hasInspector -> InspectorBundle.MISSING_MESSAGE
            !ready -> STILL_LOADING
            else -> null
        }

    /** Text for a main frame that did not load, or null when [errorCode] is only a cancelled navigation. */
    fun loadFailure(url: String, errorCode: Int): String? {
        if (errorCode == ERR_ABORTED) return null
        val server = try { URI(url).rawAuthority } catch (e: URISyntaxException) { null } ?: url
        return if (errorCode == ERR_CONNECTION_REFUSED) {
            "Nothing is answering at $server. Start your web server, then press Go. " +
                "For PHP: Tools > Copy PHP Server Command for Visual Inspector."
        } else {
            "$server did not load the page. Check the server and the address. Then press Go."
        }
    }
}
