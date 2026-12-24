package io.github.magicalwig34653.visualinspector.preview

import org.junit.Assert.assertEquals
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
}
