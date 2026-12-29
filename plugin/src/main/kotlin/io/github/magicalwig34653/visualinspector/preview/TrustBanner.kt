package io.github.magicalwig34653.visualinspector.preview

import com.intellij.icons.AllIcons
import com.intellij.ui.EditorNotificationPanel
import com.intellij.ui.components.ActionLink
import javax.swing.JComponent

/** Above the page while its server is not trusted: says that clicks are off and offers to allow them. */
class TrustBanner(onTrust: () -> Unit) {
    // Not createActionLabel: that label is skipped by Tab and shows no focus. An ActionLink is a button.
    private val link = ActionLink("Trust") { onTrust() }

    private val panel = object : EditorNotificationPanel(Status.Warning) {
        init {
            myLinksPanel.add(link)
        }
    }.apply {
        text = "Clicks are off."
        icon(AllIcons.General.Warning)
        isVisible = false
    }
    val component: JComponent = panel

    /** Shows the banner for [untrustedOrigin]; null takes it away. */
    fun show(untrustedOrigin: String?) {
        if (untrustedOrigin != null) link.text = "Trust ${untrustedOrigin.substringAfter("://")}…"
        panel.isVisible = untrustedOrigin != null
        panel.revalidate()
    }
}
