package io.github.magicalwig34653.visualinspector.css

import com.intellij.openapi.application.runWriteActionAndWait
import com.intellij.openapi.command.WriteCommandAction
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.vfs.VfsUtil
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.testFramework.PlatformTestUtil
import com.intellij.testFramework.HeavyPlatformTestCase
import io.github.magicalwig34653.visualinspector.related.RelatedReport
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
        // The alarm is a timer even with no delay; under load it may not be due at the next dispatch.
        PlatformTestUtil.waitWithEventsDispatching("the page was not told", { scripts.isNotEmpty() }, 10)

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

    fun testSavingAScriptOfThePageReloadsIt() {
        val shop = file("js/shop.js", "let a = 1")
        val foreign = file("js/other.js", "let b = 1")
        sync().pageFiles(listOf("index.php", "js/shop.js"), report("/js/shop.js"))

        runWriteActionAndWait { VfsUtil.saveText(foreign, "let b = 2") }
        assertEquals("a script the page does not load", 0, reloads)
        runWriteActionAndWait { VfsUtil.saveText(shop, "let a = 2") }
        assertEquals(1, reloads)
    }

    fun testAPageWithItsOwnReloadingIsNotReloadedForScripts() {
        val shop = file("src/shop.js", "let a = 1")
        sync().pageFiles(listOf("index.php", "src/shop.js"), report("/@vite/client", "/src/shop.js"))

        runWriteActionAndWait { VfsUtil.saveText(shop, "let a = 2") }
        assertEquals("Vite replaces the module itself", 0, reloads)
    }

    private fun report(vararg scripts: String) = RelatedReport("/index.php", null, emptyList(), emptyList(), scripts.toList())

    fun testCssInsideAPhpPageShowsOnSaveNotWhileTyping() {
        val page = file("index.php", "<style>.a { color: red; }</style><p class=\"a\">1</p>")
        sync()
        val documents = FileDocumentManager.getInstance()
        val document = documents.getDocument(page)!!
        WriteCommandAction.runWriteCommandAction(project) { document.setText(document.text.replace("red", "blue")) }
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
        assertEquals(emptyList<String>(), scripts)
        assertEquals(0, reloads)

        runWriteActionAndWait { documents.saveDocument(document) }
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
        assertEquals(1, reloads)
    }

    fun testTheStyleListFollowsItsRulesThroughTypingAndSaving() {
        val css = file("css/site.css", ".a { color: red; }\n\n.name {\n  color: blue;\n}\n")
        val documents = FileDocumentManager.getInstance()
        val document = documents.getDocument(css)!!
        val opened = mutableListOf<StyleEntry>()
        val list = StyleListPanel(testRootDisposable, { document }) { opened += it }
        list.show("p.name", listOf(StyleEntry(".name", "css/site.css", document.text.indexOf(".name"), 3)))

        fun assertLeadsToRule(line: Int) {
            list.activate(0)
            assertEquals(document.text.indexOf(".name"), opened.last().offset)
            assertEquals("css/site.css:$line", StyleListPanel.where(list.list.model.getElementAt(0)))
        }

        WriteCommandAction.runWriteCommandAction(project) { document.insertString(0, "/* one */\n/* two */\n/* three */\n") }
        assertLeadsToRule(6)
        WriteCommandAction.runWriteCommandAction(project) { document.insertString(document.text.indexOf(".name"), "\n") }
        assertLeadsToRule(7)

        runWriteActionAndWait { documents.saveDocument(document) }
        assertLeadsToRule(7)
        runWriteActionAndWait { VfsUtil.saveText(css, "/* saved elsewhere */\n" + document.text) }
        PlatformTestUtil.dispatchAllEventsInIdeEventQueue()
        assertTrue(document.text.startsWith("/* saved elsewhere */"))
        assertLeadsToRule(8)

        WriteCommandAction.runWriteCommandAction(project) {
            document.deleteString(document.text.indexOf(".name"), document.textLength)
        }
        assertEquals("css/site.css (line not found)", StyleListPanel.where(list.list.model.getElementAt(0)))
    }

    fun testTheStyleListOpensTheClickedRuleAndSaysWhenThereIsNone() {
        val opened = mutableListOf<String>()
        val list = StyleListPanel(testRootDisposable, { null }) { opened += "${it.path}:${it.line}" }
        assertEquals(StyleListPanel.EMPTY, list.headerText)

        list.show("p.lead", listOf(StyleEntry(".lead", "css/site.css", 3, 2), StyleEntry(".gone", null, 0, null)))
        list.activate(0)
        list.activate(1)
        assertEquals(listOf("css/site.css:2"), opened)
        assertEquals("no file in this project", StyleListPanel.where(StyleEntry(".gone", null, 0, null)))

        list.show("p", emptyList())
        assertEquals("No CSS rules apply to p", list.headerText)
    }

    fun testTheChosenRuleShowsItsPropertiesAndAClickOpensTheirLine() {
        val css = file("css/props.css", ".name {\n  font-weight: 600;\n}\n")
        val document = FileDocumentManager.getInstance().getDocument(css)!!
        val opened = mutableListOf<StyleEntry>()
        val list = StyleListPanel(testRootDisposable, { document }) { opened += it }
        val cascade = Cascade(setOf("font-weight"), emptySet(), false, emptyMap(), mapOf("font-weight" to "600"))
        val declarations = cascade.describe(CssRules.declarations(document.text, 0)) { 1 + document.getLineNumber(it) }
        list.show("span.name", listOf(
            StyleEntry(".name", "css/props.css", 0, 1, declarations, cascade),
            StyleEntry(".gone", null, 0, null),
        ))

        assertEquals("the strongest rule is chosen at once", "Properties of .name", list.propertiesHeaderText)
        assertEquals("font-weight: 600   line 2   computed: 600", StyleListPanel.describe(list.properties.model.getElementAt(0)))
        list.activateProperty(0)
        assertEquals(document.text.indexOf("font-weight"), opened.last().offset)

        WriteCommandAction.runWriteCommandAction(project) { document.insertString(0, "\n") }
        assertEquals("font-weight: 600   line 3   computed: 600", StyleListPanel.describe(list.properties.model.getElementAt(0)))

        // A changed value makes the computed one of the last click wrong, so it goes.
        WriteCommandAction.runWriteCommandAction(project) {
            val at = document.text.indexOf("600")
            document.replaceString(at, at + 3, "700")
        }
        assertEquals("font-weight: 700   line 3", StyleListPanel.describe(list.properties.model.getElementAt(0)))

        list.list.selectedIndex = 1
        assertEquals(0, list.properties.model.size)
    }

    fun testInANarrowToolWindowThePropertiesGoBelowTheRules() {
        val list = StyleListPanel(testRootDisposable, { null }) {}
        list.setSize(450, 300)
        list.doLayout()
        assertTrue("narrow: one below the other, so no row is cut in half", list.stacked)
        list.setSize(900, 300)
        list.doLayout()
        assertFalse("wide: side by side", list.stacked)
    }
}
