package io.github.magicalwig34653.visualinspector.css

import com.google.gson.GsonBuilder
import com.intellij.openapi.Disposable
import com.intellij.openapi.editor.Document
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.guessProjectDir
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.vfs.VirtualFileManager
import com.intellij.openapi.vfs.newvfs.BulkFileListener
import com.intellij.openapi.vfs.newvfs.events.VFileContentChangeEvent
import com.intellij.openapi.vfs.newvfs.events.VFileEvent
import com.intellij.util.Alarm
import io.github.magicalwig34653.visualinspector.related.RelatedFiles
import io.github.magicalwig34653.visualinspector.related.RelatedReport

/**
 * Keeps the preview in step with the project's files: stylesheet text shows while it is typed, a saved file
 * shows without pressing reload. Nothing is ever written to the project.
 *
 * [run] executes a script in the page, [reload] loads the page again, [showsFile] says whether the page has
 * elements from a file. The host decides whether the page may be spoken to at all.
 */
class PreviewSync(
    private val project: Project,
    parent: Disposable,
    private val run: (String) -> Unit,
    private val reload: () -> Unit,
    private val showsFile: (String) -> Boolean,
    private val delayMillis: Int = 200,
) {
    private val alarm = Alarm(Alarm.ThreadToUse.SWING_THREAD, parent)
    private val gson = GsonBuilder().create()
    @Volatile private var scripts: Set<String> = emptySet()

    init {
        EditorFactory.getInstance().eventMulticaster.addDocumentListener(object : DocumentListener {
            override fun documentChanged(event: DocumentEvent) = typed(event.document)
        }, parent)
        project.messageBus.connect(parent).subscribe(VirtualFileManager.VFS_CHANGES, object : BulkFileListener {
            override fun after(events: List<VFileEvent>) = saved(events.filterIsInstance<VFileContentChangeEvent>().map { it.file })
        })
    }

    /** The page's scripts among its project [files]. A page served by Vite replaces its modules itself. */
    fun pageFiles(files: List<String>, report: RelatedReport?) {
        val reloadsItself = report?.scripts?.any { it.endsWith("/@vite/client") } == true
        scripts = if (reloadsItself) emptySet() else files.filter(RelatedFiles::isScript).toSet()
    }

    private fun relativePath(file: VirtualFile): String? =
        project.guessProjectDir()?.let { VfsUtilCore.getRelativePath(file, it) }

    private fun VirtualFile.isCss() = extension?.lowercase() == "css"

    private fun typed(document: Document) {
        val file = FileDocumentManager.getInstance().getFile(document) ?: return
        if (!file.isCss() || document.textLength > MAX_CSS) return
        val path = relativePath(file) ?: return
        alarm.cancelAllRequests()
        alarm.addRequest({ apply(path, document.text) }, delayMillis)
    }

    private fun apply(path: String, text: String) =
        run("if(window.__viReceive&&window.__viReceive.css)window.__viReceive.css(${gson.toJson(path)},${gson.toJson(text)});")

    private fun saved(files: List<VirtualFile>) {
        for (file in files) {
            val path = relativePath(file) ?: continue
            when {
                file.isCss() -> run("if(window.__viReceive&&window.__viReceive.saved)window.__viReceive.saved(${gson.toJson(path)});")
                path in scripts || file.extension?.lowercase() in PAGE_EXTENSIONS && showsFile(path) -> reload()
            }
        }
    }

    /** After a page load: stylesheets with unsaved changes show those again. */
    fun pageLoaded() {
        val documents = FileDocumentManager.getInstance()
        for (document in documents.unsavedDocuments) {
            val file = documents.getFile(document) ?: continue
            if (file.isCss() && document.textLength <= MAX_CSS) relativePath(file)?.let { apply(it, document.text) }
        }
    }

    private companion object {
        const val MAX_CSS = 1_000_000
        val PAGE_EXTENSIONS = setOf("php", "html", "htm")
    }
}
