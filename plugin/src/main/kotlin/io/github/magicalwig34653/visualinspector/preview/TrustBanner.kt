package io.github.magicalwig34653.visualinspector.preview

import javax.swing.JComponent
import javax.swing.JPanel

/** Stub for the failing test. */
class TrustBanner(onTrust: () -> Unit) {
    val component: JComponent = JPanel()
    fun show(untrustedOrigin: String?) = Unit
}
