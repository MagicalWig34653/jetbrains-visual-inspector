package io.github.magicalwig34653.visualinspector.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewAddressTest {
    private val generated = "http://127.0.0.1:63342/shop/index.html?_ij_access=one&_vi=two"

    @Test fun theAddressFieldShowsAShortAddress() {
        assertEquals("http://127.0.0.1:63342/shop/index.html", PreviewAddress.shown(generated))
    }

    @Test fun goOnTheUnchangedAddressLoadsTheGeneratedUrl() {
        assertEquals(generated, PreviewAddress.target("http://127.0.0.1:63342/shop/index.html", generated))
    }

    @Test fun anythingTypedIsLoadedAsTyped() {
        assertEquals("http://localhost:8000/a.php?x=1", PreviewAddress.target("localhost:8000/a.php?x=1", generated))
        assertEquals("http://127.0.0.1:63342/shop/", PreviewAddress.target("http://127.0.0.1:63342/shop/", null))
    }

    private val field = javax.swing.JTextField()
    private var focused = false
    private val follower = AddressFollower(field) { focused }

    @Test fun theAddressFollowsThePage() {
        follower.show("http://localhost:8000/shop.php")
        follower.follow("http://localhost:8000/cart.php?item=3#top", builtIn = false)
        assertEquals("http://localhost:8000/cart.php?item=3#top", field.text)
    }

    @Test fun aFollowedPageOfTheBuiltInServerKeepsItsFullUrlForGo() {
        assertEquals(generated, follower.follow(generated, builtIn = true))
        assertEquals("http://127.0.0.1:63342/shop/index.html", field.text)
    }

    @Test fun errorAndBlankPagesLeaveTheAddressAlone() {
        follower.show("http://localhost:8765/")
        for (u in listOf(null, "about:blank", "chrome-error://chromewebdata/", "http://example.com/")) {
            follower.follow(u, builtIn = false)
            assertEquals("http://localhost:8765/", field.text)
        }
    }

    @Test fun aPageNeverOverwritesWhatTheUserIsTyping() {
        follower.show("http://localhost:8000/a.php")
        focused = true
        field.text = "localhost:9"
        follower.follow("http://localhost:8000/a.php#tab", builtIn = false)
        assertEquals("localhost:9", field.text)
        // Once it was loaded, the page may move on again although the cursor is still there.
        follower.accept()
        follower.follow("http://localhost:9000/", builtIn = false)
        assertEquals("http://localhost:9000/", field.text)
    }

    @Test fun thePlaceholderIsReadableInLightAndDark() {
        fun luminance(c: java.awt.Color) = listOf(c.red to 0.2126, c.green to 0.7152, c.blue to 0.0722).sumOf { (v, weight) ->
            val x = v / 255.0
            weight * if (x <= 0.04045) x / 12.92 else Math.pow((x + 0.055) / 1.055, 2.4)
        }
        fun contrast(a: java.awt.Color, b: java.awt.Color) =
            listOf(luminance(a), luminance(b)).sorted().let { (low, high) -> (high + 0.05) / (low + 0.05) }
        // The lightest dark and the plain light background of the text field.
        assertTrue(contrast(PreviewAddress.PLACEHOLDER_LIGHT, java.awt.Color.WHITE) >= 4.5)
        assertTrue(contrast(PreviewAddress.PLACEHOLDER_DARK, java.awt.Color(0x2B2D30)) >= 4.5)
    }
}
