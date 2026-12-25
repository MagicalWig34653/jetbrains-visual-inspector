package io.github.magicalwig34653.visualinspector.preview

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewUrlPolicyTest {
    @Test fun allowsLoopbackHttp() {
        for (u in listOf("http://localhost", "http://localhost:63342/proj/index.html?_ijt=abc", "http://127.0.0.1:5173/#x")) {
            assertTrue(u, PreviewUrlPolicy.isAllowedTarget(u))
        }
    }

    @Test fun rejectsEverythingElse() {
        val bad = listOf(
            null, "", "https://localhost/", "http://example.com/", "http://localhost.evil.com/", "http://127.0.0.2/",
            "http://user@localhost/", "http://localhost@evil.com/", "http://evil.com#@localhost/", "file:///etc/passwd",
            "javascript:alert(1)", "data:text/html,x", "about:blank", "http://localhost:99999/", "http://[::1]/",
            "http://localhost/ x", "http://localhost/\n", "localhost:8080",
        )
        for (u in bad) assertFalse("$u", PreviewUrlPolicy.isAllowedTarget(u))
    }

    @Test fun navigationAlsoAllowsInitialBlank() {
        assertTrue(PreviewUrlPolicy.isAllowedNavigation("about:blank"))
        assertFalse(PreviewUrlPolicy.isAllowedNavigation("about:srcdoc"))
        assertFalse(PreviewUrlPolicy.isAllowedNavigation("https://localhost/"))
    }

    @Test fun aTypedLoopbackAddressGetsItsScheme() {
        assertEquals("http://localhost:8000/shop.php", PreviewUrlPolicy.completed(" localhost:8000/shop.php "))
        assertEquals("http://127.0.0.1", PreviewUrlPolicy.completed("127.0.0.1"))
        for (u in listOf("http://localhost/", "https://localhost/", "example.com", "localhost.evil.com", "localhost@evil.com", "")) {
            assertEquals(u, PreviewUrlPolicy.completed(u))
        }
    }

    @Test fun aRejectedAddressNamesItsRealReason() {
        assertTrue(PreviewUrlPolicy.rejection("").startsWith("Type an address"))
        for (u in listOf("https://localhost:5173/", "https://127.0.0.1")) {
            assertTrue(u, PreviewUrlPolicy.rejection(u).contains("not https://"))
        }
        for (u in listOf("https://example.com", "http://example.com", "example.com")) {
            assertTrue(u, PreviewUrlPolicy.rejection(u).startsWith("Only http://localhost and http://127.0.0.1"))
        }
    }
}
