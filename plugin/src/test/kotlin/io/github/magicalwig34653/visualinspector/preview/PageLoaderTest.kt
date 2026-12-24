package io.github.magicalwig34653.visualinspector.preview

import org.junit.Assert.assertEquals
import org.junit.Test

class PageLoaderTest {
    @Test fun goLoadsTheSameAddressAgain() {
        val calls = mutableListOf<String>()
        val loader = PageLoader({ calls.add("load $it") }, { calls.add("again $it") })
        loader.go("http://localhost:8000/")
        loader.go("http://localhost:8000/")
        loader.go("http://localhost:8000/shop.php")
        // JBCefBrowser.loadURL silently drops the address it was last given.
        assertEquals(
            listOf("load http://localhost:8000/", "again http://localhost:8000/", "load http://localhost:8000/shop.php"),
            calls,
        )
    }
}
