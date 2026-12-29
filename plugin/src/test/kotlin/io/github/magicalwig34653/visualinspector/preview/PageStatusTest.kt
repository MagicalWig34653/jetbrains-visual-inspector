package io.github.magicalwig34653.visualinspector.preview

import io.github.magicalwig34653.visualinspector.action.HighlightMessages
import io.github.magicalwig34653.visualinspector.bridge.ErrorCode
import io.github.magicalwig34653.visualinspector.bridge.PageMessageHandler
import io.github.magicalwig34653.visualinspector.bridge.PageOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class PageStatusTest {
    @Test fun anUntrustedServerIsNamedShortInTheStatusLine() {
        assertEquals("Inspector is off for localhost:8765.", PageStatus.inspectorOff("http://localhost:8765"))
    }

    @get:Rule val project = TemporaryFolder()

    private fun handler(trusted: Boolean = true) =
        PageMessageHandler({ project.root.toPath() }, { _, _ -> }, { _, _, _ -> }, { trusted })

    private fun status(json: String?, trusted: Boolean = true): String = PageStatus.of(handler(trusted).handle(json).outcome)

    private fun click(path: String, label: String? = null): String {
        val extra = label?.let { ""","label":"$it"""" }.orEmpty()
        return status("""{"v":1,"type":"navigate","path":"$path","offset":0$extra}""")
    }

    @Test fun openedIsOnlySaidWhenTheFileWasOpened() {
        project.newFile("index.html")
        assertEquals("Opened index.html", click("index.html"))
        assertEquals("Opened index.html (h1)", click("index.html", "h1"))
        assertEquals("Opened index.html", PageStatus.of(handler().navigate("index.html", 0, null).outcome))
    }

    @Test fun aMissingFileIsNamedWithTheNextStep() {
        assertEquals("Could not open gone.css: the file is not in this project. Reload the page and try again.", click("gone.css"))
    }

    @Test fun aLinkOutOfTheProjectIsNotOpened() {
        val outside = java.nio.file.Files.createTempFile("vi-outside", ".html")
        java.nio.file.Files.createSymbolicLink(project.root.toPath().resolve("leak.html"), outside)
        assertEquals("Could not open leak.html: it leads outside this project.", click("leak.html"))
    }

    @Test fun anAddressTheIdeCannotFollowOpensNothing() {
        assertEquals("Nothing opened: the page points to a file this project cannot open.", click("../x.html"))
    }

    @Test fun aLoadedPageSaysWhatToDoNow() {
        assertEquals("Ready. Click an element on the page to open its code.", status("""{"v":1,"type":"hello"}"""))
    }

    @Test fun withInspectOffTheReadyTextNamesTheButtonFirst() {
        assertEquals(
            "Ready. Turn Inspect on, then click an element on the page to open its code.",
            PageStatus.of(PageOutcome.Ready, inspect = false),
        )
    }

    @Test fun anElementWithoutSourceIsNamed() {
        // The element may well be in the user's files (a script or a PHP string writes it), so no claim about them.
        assertEquals(
            "Nothing opened: no source line is known for p.note. A script or PHP code may have built it.",
            status("""{"v":1,"type":"unmappable","tag":"p","label":"p.note"}"""),
        )
        assertEquals(
            "Nothing opened: no source line is known for <canvas>. A script or PHP code may have built it.",
            status("""{"v":1,"type":"unmappable","tag":"canvas"}"""),
        )
    }

    @Test fun theBalloonAgreesWithTheStatusLine() {
        assertEquals("No source line is known for p.note.", PageStatus.noSourceHint("p.note"))
    }

    @Test fun anUntrustedPageOpensNothing() {
        assertEquals(
            "Nothing opened: this page is not trusted. Use the \"Trust …\" link above the page.",
            status("""{"v":1,"type":"hello"}""", trusted = false),
        )
    }

    @Test fun anOutdatedPageIsReloaded() {
        val expected = "Nothing opened: the page and the plugin do not match. Reload the page."
        assertEquals(expected, status("""{"v":2,"type":"hello"}"""))
        assertEquals(expected, status("""{"v":1,"type":"eval"}"""))
        assertEquals(expected, status("""{"v":1,"type":"hello","more":1}"""))
    }

    @Test fun anUnreadableClickIsToldAsSuch() {
        val expected = "Nothing opened: the click could not be read. Reload the page and try again."
        assertEquals(expected, status(null))
        assertEquals(expected, status("x".repeat(5000)))
        assertEquals(expected, status("""{"v":1,"type":"navigate","path":"a.html","offset":-1}"""))
    }

    @Test fun noStatusShowsACodeOrAClassName() {
        val outcomes = ErrorCode.entries.flatMap { listOf(PageOutcome.Refused(it), PageOutcome.NotOpened("a.html", it)) }
        for (text in outcomes.map(PageStatus::of)) {
            for (word in ErrorCode.entries.map { it.wire }.filter { '_' in it } + listOf("Error", "Navigate", "Hello", "Unmappable")) {
                assertTrue("$word in: $text", !text.contains(word))
            }
        }
    }

    @Test fun aHighlightIsOnlySuccessfulWhenThePageFramedSomething() {
        assertEquals("Highlighted .name in 3 places", PageStatus.highlighted(".name", 3))
        assertEquals("Highlighted .name in 1 place", PageStatus.highlighted(".name", 1))
        assertEquals("Nothing visible on the page matches .name.", PageStatus.highlighted(".name", 0))
    }

    @Test fun thePreviewSaysWhyNothingCanReachThePage() {
        val url = "http://localhost:8000/"
        fun problem(failure: String? = null, at: String? = url, trusted: Boolean = true, ready: Boolean = true) =
            PageStatus.problem(failure, at, trusted, true, ready)
        assertEquals(PageStatus.NOTHING_LOADED, problem(at = "about:blank", trusted = false))
        assertEquals(HighlightMessages.untrusted(), problem(trusted = false))
        assertEquals(PageStatus.STILL_LOADING, problem(ready = false))
        assertEquals("gone", problem(failure = "gone", trusted = false))
        assertNull(problem())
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

    @org.junit.Test fun beforeTheFirstPageThePreviewSaysWhatToDo() {
        val text = PageStatus.NO_PAGE_STEPS
        for (step in listOf("Open Current HTML File in Visual Inspector", "press Go", "Copy PHP Server Command for Visual Inspector")) {
            org.junit.Assert.assertTrue(step, text.contains(step))
        }
        // The action hangs in the editor's context menu only, so "right-click the file" leads nowhere.
        org.junit.Assert.assertTrue(text, text.contains("right-click in its text"))
        // The command comes before the address it makes reachable.
        org.junit.Assert.assertTrue(text, text.indexOf("Copy PHP Server Command") < text.indexOf("press Go"))
        // Readable without a mouse, unlike a tooltip.
        org.junit.Assert.assertTrue(text, text.contains("Alt+arrow keys"))
    }

    @org.junit.Test fun thePageAnswerBecomesTheStatus() {
        org.junit.Assert.assertEquals("Highlight removed", PageStatus.answered(null, -1))
        org.junit.Assert.assertEquals("Highlighted a.html in 1 place", PageStatus.answered("a.html", 1))
        assertNull(PageStatus.answered(null, 1)) // nothing was asked for
        assertNull(PageStatus.answered("a.html", -7)) // page data: only known values count
    }
}
