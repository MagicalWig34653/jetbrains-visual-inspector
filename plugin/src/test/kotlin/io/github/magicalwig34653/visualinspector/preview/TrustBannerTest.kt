package io.github.magicalwig34653.visualinspector.preview

import com.intellij.testFramework.fixtures.BasePlatformTestCase
import com.intellij.ui.components.ActionLink
import java.awt.Component
import java.awt.Container
import javax.swing.JLabel

/** A platform test: the notification panel needs the IDE application. */
class TrustBannerTest : BasePlatformTestCase() {
    private var clicks = 0
    private val banner by lazy { TrustBanner { clicks++ } }

    private fun all(of: Component = banner.component): List<Component> =
        listOf(of) + (of as? Container)?.components.orEmpty().flatMap(::all)

    /** An ActionLink is a button, so Tab reaches it and shows where the focus is; the platform's label link is skipped. */
    private fun link() = all().filterIsInstance<ActionLink>().single()

    fun testItIsHiddenWhileThereIsNothingToAllow() {
        assertFalse(banner.component.isVisible)
    }

    fun testAPageThatIsNotTrustedSaysSoAndOffersToTrustItsServer() {
        banner.show("http://localhost:8765")
        assertTrue(banner.component.isVisible)
        assertTrue(all().filterIsInstance<JLabel>().any { it.text == "Clicks are off." })
        assertEquals("Trust localhost:8765…", link().text)
        link().doClick()
        assertEquals(1, clicks)
    }

    fun testItGoesOnceTheServerIsTrustedAndNamesTheNextOne() {
        banner.show("http://localhost:8765")
        banner.show(null)
        assertFalse(banner.component.isVisible)
        banner.show("http://127.0.0.1:5173")
        assertTrue(banner.component.isVisible)
        assertEquals("Trust 127.0.0.1:5173…", link().text)
    }
}
