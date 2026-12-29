package io.github.magicalwig34653.visualinspector.preview

import com.intellij.icons.AllIcons
import com.intellij.ui.EditorNotificationPanel
import javax.swing.JComponent

/** Above the page while its server is not trusted: says that clicks are off and offers to allow them. */
class TrustBanner(onTrust: () -> Unit) {
    private val panel = EditorNotificationPanel(EditorNotificationPanel.Status.Warning).apply {
        text = "Clicks are off."
        icon(AllIcons.General.Warning)
        isVisible = false
    }
    private val link = panel.createActionLabel("Trust", Runnable { onTrust() })
    val component: JComponent = panel

    /** Shows the banner for [untrustedOrigin]; null takes it away. */
    fun show(untrustedOrigin: String?) {
        if (untrustedOrigin != null) link.setHyperlinkText("Trust ${untrustedOrigin.substringAfter("://")}…")
        panel.isVisible = untrustedOrigin != null
        panel.revalidate()
    }
}
