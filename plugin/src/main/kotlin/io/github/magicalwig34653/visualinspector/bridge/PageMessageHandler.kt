package io.github.magicalwig34653.visualinspector.bridge

import java.nio.file.Path

/** Opens [file] at [offset] in the editor (asynchronously on the EDT in the real implementation). */
fun interface EditorOpener { fun open(file: Path, offset: Int) }

/** Shows the non-modal notice for an element without a location. */
fun interface UnmappableNotifier { fun notify(tag: String, label: String?, ancestor: Ancestor?) }

/** What happened with a message, for the status line. */
sealed interface PageOutcome {
    data class Opened(val path: String, val label: String?) : PageOutcome
    data class NotOpened(val path: String, val reason: ErrorCode) : PageOutcome
    /** The inspector in the page reported that it is running. */
    data object Ready : PageOutcome
    data class NoSource(val element: String) : PageOutcome
    /** The message itself was not accepted: untrusted page or not valid. */
    data class Refused(val reason: ErrorCode) : PageOutcome
}

/** The [reply] for the page and what happened; [message] is set when the message was accepted. */
data class Handled(val reply: String, val outcome: PageOutcome, val message: BridgeMessage? = null)

/**
 * Handles validated page messages. `navigate` is resolved against the project, then opened; every failure is
 * an `error` reply and nothing is opened. Returns the serialized reply.
 */
class PageMessageHandler(
    private val projectBaseDir: () -> Path?,
    private val opener: EditorOpener,
    private val notifier: UnmappableNotifier,
    /** Evaluated at handling time. `JBCefJSQuery` gives no origin, so the host checks the browser's current URL (ADR 0005, 0010). */
    private val originTrusted: () -> Boolean,
) {
    fun handle(raw: String?): Handled {
        if (!originTrusted()) return refused(ErrorCode.DENIED)
        return when (val r = BridgeMessageValidator.validate(raw)) {
            is ValidationResult.Rejected -> refused(r.code)
            is ValidationResult.Valid -> when (val m = r.message) {
                is BridgeMessage.Navigate -> navigate(m.path, m.offset, m.id, m.label).copy(message = m)
                is BridgeMessage.Unmappable -> {
                    notifier.notify(m.tag, m.label, m.ancestor)
                    Handled(BridgeMessageValidator.ackFor(m), PageOutcome.NoSource(m.label ?: "<${m.tag}>"), m)
                }
                // Hello is the only other message a page can send.
                else -> Handled(BridgeMessageValidator.ackFor(m), PageOutcome.Ready, m)
            }
        }
    }

    /** Also used for the explicit "go to ancestor" notification action. */
    fun navigate(path: String, offset: Int, id: String?, label: String? = null): Handled {
        fun failed(code: ErrorCode) = Handled(err(code, id), PageOutcome.NotOpened(path, code))
        val base = projectBaseDir() ?: return failed(ErrorCode.NOT_FOUND)
        return when (val res = ProjectPathResolver.resolve(path, base)) {
            is PathResolution.Failed -> failed(res.code)
            is PathResolution.Resolved -> {
                opener.open(res.file, offset)
                Handled(BridgeMessageValidator.serialize(BridgeMessage.Ack(id)), PageOutcome.Opened(path, label))
            }
        }
    }

    private fun refused(code: ErrorCode) = Handled(BridgeMessageValidator.errorReply(code), PageOutcome.Refused(code))

    private fun err(code: ErrorCode, id: String?) = BridgeMessageValidator.serialize(BridgeMessage.Error(code, id))
}
