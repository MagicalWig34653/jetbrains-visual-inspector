package io.github.magicalwig34653.visualinspector.media

import com.intellij.openapi.Disposable
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.editor.EditorFactory
import com.intellij.openapi.editor.event.DocumentEvent
import com.intellij.openapi.editor.event.DocumentListener
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.guessProjectDir
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.io.FileUtil
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.ui.jcef.JBCefBrowserBase
import com.intellij.ui.jcef.JBCefJSQuery
import com.intellij.util.Alarm
import java.awt.BorderLayout
import java.awt.event.ComponentAdapter
import java.awt.event.ComponentEvent
import java.nio.file.Path
import javax.swing.JComponent
import javax.swing.JPanel
import javax.swing.SwingUtilities

/** The same page address, so loading it again is a reload. */
internal fun samePage(url: String?, shown: String?): Boolean =
    url != null && url.substringBefore('#') == shown?.substringBefore('#')

/**
 * Connects the [MediaBar] and the [WidthFrame] with the preview browser. [trusted] is asked before page data is
 * used, [read] returns the text whose offsets the editor uses.
 */
class MediaSupport(
    private val project: Project,
    parent: Disposable,
    private val browser: JBCefBrowser,
    private val trusted: () -> Boolean,
    private val read: (Path) -> String,
    open: (Place) -> Unit,
) : Disposable {
    private val query = JBCefJSQuery.create(browser as JBCefBrowserBase)
    private val frame = WidthFrame(browser.component) { browser.cefBrowser.zoomLevel = it }
    private val bar: MediaBar = MediaBar({ frame.target = it; showWidth() }, open)
    private val refresh = Alarm(Alarm.ThreadToUse.SWING_THREAD, this)
    /** Last stylesheet report of the loaded page, and the files its bars came from. */
    @Volatile private var report: MediaReport? = null
    private var shownUrl: String? = null
    private var files: Set<String> = emptySet()
    @Volatile private var disposed = false

    /** The browser with the bar above it. */
    val component: JComponent = JPanel(BorderLayout()).apply {
        add(bar, BorderLayout.NORTH)
        add(frame, BorderLayout.CENTER)
    }

    init {
        Disposer.register(parent, this)
        Disposer.register(this, query)
        query.addHandler { raw ->
            if (trusted()) MediaReport.parse(raw)?.let { report = it; update() }
            JBCefJSQuery.Response("ok")
        }
        val resized = object : ComponentAdapter() {
            override fun componentResized(e: ComponentEvent) = showWidth()
        }
        frame.addComponentListener(resized)
        browser.component.addComponentListener(resized)
        EditorFactory.getInstance().eventMulticaster.addDocumentListener(object : DocumentListener {
            override fun documentChanged(event: DocumentEvent) {
                val file = FileDocumentManager.getInstance().getFile(event.document) ?: return
                val base = project.guessProjectDir()?.path ?: return
                if (FileUtil.getRelativePath(base, file.path, '/') !in files) return
                refresh.cancelAllRequests()
                refresh.addRequest(::update, 500)
            }
        }, this)
    }

    /** After the frame has been laid out; a new target may leave its size unchanged. */
    private fun showWidth() = SwingUtilities.invokeLater { if (!disposed) bar.pageWidth = frame.pageWidth }

    /** The inspector is in the loaded page: ask it for the stylesheets. */
    fun pageLoaded() {
        shownUrl = browser.cefBrowser.url
        val send = query.inject("m", "function(r){}", "function(c,m){}")
        browser.cefBrowser.executeJavaScript(
            "if(window.__viSend&&window.startInspector){window.__viSend.media=function(m){$send};" +
                "try{window.__viSend.media(JSON.stringify(window.startInspector.mediaSheets()));}catch(e){}}",
            browser.cefBrowser.url, 0,
        )
        // The zoom level is kept per host, so another host starts without it.
        SwingUtilities.invokeLater { if (!disposed) { frame.revalidate(); showWidth() } }
    }

    /** A navigation to [url] starts. A reload keeps the bars until the new report, so nothing jumps. */
    fun leaving(url: String?) {
        if (samePage(url, shownUrl)) report = null else clear()
    }

    /** Nothing is known about the page any more. The chosen width stays for the next one. */
    fun clear() {
        report = null
        shownUrl = null
        SwingUtilities.invokeLater {
            if (disposed) return@invokeLater
            files = emptySet()
            bar.show(null)
        }
    }

    private fun update() {
        val wanted = report ?: return
        ApplicationManager.getApplication().executeOnPooledThread {
            val base = project.guessProjectDir()?.toNioPath() ?: return@executeOnPooledThread
            val result = MediaBreakpoints(base, project.name, read).resolve(wanted)
            ApplicationManager.getApplication().invokeLater({
                // Not for a page that has been left meanwhile.
                if (disposed || report !== wanted) return@invokeLater
                files = result.files
                bar.show(result.breakpoints, result.unread)
                showWidth()
            }, ModalityState.any())
        }
    }

    override fun dispose() {
        disposed = true
        // The zoom level is kept beyond this browser.
        if (!browser.isDisposed) browser.cefBrowser.zoomLevel = 0.0
    }
}
