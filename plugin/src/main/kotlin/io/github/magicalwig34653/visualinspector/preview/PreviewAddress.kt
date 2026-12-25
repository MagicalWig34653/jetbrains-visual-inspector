package io.github.magicalwig34653.visualinspector.preview

import java.awt.Color
import javax.swing.JTextField

/** The address field shows the pages the plugin opens without their query, which only the IDE needs. */
object PreviewAddress {
    /** The example address is the field's only label, so it must be readable (WCAG 4.5:1). */
    val PLACEHOLDER_LIGHT = Color(0x5A5D6B)
    val PLACEHOLDER_DARK = Color(0xA8ADB8)

    fun shown(url: String): String = url.substringBefore('?')

    /** What "Go" loads: the generated URL while its short form is unchanged, else what was typed. */
    fun target(typed: String, generated: String?): String =
        if (generated != null && typed.trim() == shown(generated)) generated else PreviewUrlPolicy.completed(typed)
}

/** Keeps the address field in step with the page, without overwriting what the user is typing. */
class AddressFollower(private val field: JTextField, private val focused: () -> Boolean = field::isFocusOwner) {
    private var own = ""

    fun show(text: String) {
        field.text = text
        own = text
    }

    /** What is in the field was loaded, so the page may replace it again. */
    fun accept() {
        own = field.text
    }

    /**
     * The page is now at [url]. Returns the URL behind the field's text, or null if the field stays as it is
     * (blank or error page, or the user is typing). Pages of the built-in server are shown without their query.
     */
    fun follow(url: String?, builtIn: Boolean): String? {
        if (url == null || !PreviewUrlPolicy.isAllowedTarget(url) || focused() && field.text != own) return null
        show(if (builtIn) PreviewAddress.shown(url) else url)
        return url
    }
}
