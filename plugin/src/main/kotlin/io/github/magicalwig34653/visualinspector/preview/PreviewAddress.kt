package io.github.magicalwig34653.visualinspector.preview

/** The address field shows the pages the plugin opens without their query, which only the IDE needs. */
object PreviewAddress {
    val PLACEHOLDER_LIGHT = java.awt.Color(0xFFFFFF)
    val PLACEHOLDER_DARK = java.awt.Color(0)

    fun shown(url: String): String = url.substringBefore('?')

    /** What "Go" loads: the generated URL while its short form is unchanged, else what was typed. */
    fun target(typed: String, generated: String?): String =
        if (generated != null && typed.trim() == shown(generated)) generated else PreviewUrlPolicy.completed(typed)
}
