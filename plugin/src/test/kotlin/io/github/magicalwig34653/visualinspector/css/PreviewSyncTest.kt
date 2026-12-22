package io.github.magicalwig34653.visualinspector.css

import com.intellij.openapi.application.runWriteActionAndWait
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.HeavyPlatformTestCase
import java.nio.file.Files

/** What the preview is told when project files are edited and saved, and what the style list does. */
class PreviewSyncTest : HeavyPlatformTestCase() {
    private val scripts = mutableListOf<String>()
    private var reloads = 0
    private val shown = mutableSetOf("index.php")

    private fun file(name: String, text: String): VirtualFile {
        val root = Files.createDirectories(java.nio.file.Path.of(project.basePath!!))
        val path = root.resolve(name)
        Files.createDirectories(path.parent)
        Files.writeString(path, text)
        return VfsUtil.findFile(path, true)!!
    }

    private fun sync(): PreviewSync {
        val parent = Disposer.newDisposable(testRootDisposable, "sync")
        return PreviewSync(project, parent, scripts::add, { reloads++ }, shown::contains, delayMillis = 0)
    }

    fun testUnsavedCssReachesThePageWhileTyping() {
        val css = file("css/site.css", ".a { color: red; }")
        val sync = sync()
        val document = FileDocumentManager.getInstance().getDocument(css)!!
        WriteCommandAction.runWriteCommandAction(project) { document.setText(".a { color: \"blue\"; }") }
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue()

        assertEquals(1, scripts.size)
        assertTrue(scripts[0], scripts[0].contains("""__viReceive.css("css/site.css",".a { color: \"blue\"; }")"""))
        assertEquals("the file on disk is untouched", ".a { color: red; }", Files.readString(css.toNioPath()))

        // A page loaded again shows the unsaved text again.
        scripts.clear()
        sync.pageLoaded()
        assertEquals(1, scripts.size)
    }

    fun testSavingReloadsStylesOrThePage() {
        val css = file("css/site.css", ".a {}")
        val page = file("index.php", "<p>1</p>")
        val other = file("other.php", "<p>1</p>")
        sync()

        runWriteActionAndWait { VfsUtil.saveText(css, ".a { color: red; }") }
        assertTrue(scripts.toString(), scripts.any { it.contains("""__viReceive.saved("css/site.css")""") })
        assertEquals(0, reloads)

        runWriteActionAndWait { VfsUtil.saveText(other, "<p>2</p>") }
        assertEquals("a file the page does not show", 0, reloads)
        runWriteActionAndWait { VfsUtil.saveText(page, "<p>2</p>") }
        assertEquals(1, reloads)
    }

    fun testTheStyleListOpensTheClickedRuleAndSaysWhenThereIsNone() {
        val opened = mutableListOf<String>()
        val list = StyleListPanel { opened += "${it.path}:${it.line}" }
        assertEquals(StyleListPanel.EMPTY, list.headerText)

        list.show("p.lead", listOf(StyleEntry(".lead", "css/site.css", 3, 2), StyleEntry(".gone", null, 0, null)))
        list.activate(0)
        list.activate(1)
        assertEquals(listOf("css/site.css:2"), opened)
        assertEquals("no file in this project", StyleListPanel.where(StyleEntry(".gone", null, 0, null)))

        list.show("p", emptyList())
        assertEquals("No CSS rules apply to p", list.headerText)
    }
}
