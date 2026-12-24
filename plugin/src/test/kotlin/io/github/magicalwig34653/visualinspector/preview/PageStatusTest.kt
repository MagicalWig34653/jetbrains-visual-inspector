package io.github.magicalwig34653.visualinspector.preview

import io.github.magicalwig34653.visualinspector.bridge.PageMessageHandler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PageStatusTest {
    @get:Rule val project = TemporaryFolder()

    private fun navigate(path: String): String =
        PageMessageHandler({ project.root.toPath() }, { _, _ -> }, { _, _, _ -> }, { true }).navigate(path, 0, null)

    @Test fun openedIsOnlySaidWhenTheFileWasOpened() {
        project.newFile("index.html")
        assertEquals("Opened index.html", PageStatus.opened("index.html", navigate("index.html")))
        assertEquals("Opened index.html (h1)", PageStatus.opened("index.html", navigate("index.html"), "h1"))
        assertEquals(
            "Could not open gone.css: the file is not in this project. Reload the page and try again.",
            PageStatus.opened("gone.css", navigate("gone.css")),
        )
    }

    @Test fun aServerThatIsNotRunningIsNamedWithTheNextStep() {
        val text = PageStatus.loadFailure("http://localhost:8000/shop.php", -102) // ERR_CONNECTION_REFUSED
        assertEquals(
            "Nothing is answering at localhost:8000. Start your web server, then press Go. " +
                "For PHP: Tools > Copy PHP Server Command for Visual Inspector.",
            text,
        )
        val other = PageStatus.loadFailure("http://127.0.0.1:5173/", -324)!!
        assertTrue(other, other.startsWith("127.0.0.1:5173 did not load the page."))
        assertNull(PageStatus.loadFailure("http://localhost:8000/", -3)) // a cancelled navigation is no failure
    }
}
