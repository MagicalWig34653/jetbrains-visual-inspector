package io.github.magicalwig34653.visualinspector.preview

import java.awt.Color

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
