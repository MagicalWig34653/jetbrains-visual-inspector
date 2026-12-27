package io.github.magicalwig34653.visualinspector.preview

import com.google.gson.GsonBuilder
import com.intellij.openapi.Disposable
import com.intellij.openapi.components.service
import com.intellij.openapi.project.guessProjectDir
import com.intellij.openapi.application.ApplicationManager
import com.intellij.openapi.application.ModalityState
import com.intellij.openapi.project.Project
import com.intellij.openapi.application.runReadActionBlocking
import com.intellij.openapi.fileEditor.FileDocumentManager
import com.intellij.openapi.fileEditor.FileEditorManager
import io.github.magicalwig34653.visualinspector.related.RelatedFiles
import io.github.magicalwig34653.visualinspector.related.RelatedFilesBar
import io.github.magicalwig34653.visualinspector.related.RelatedReport
import com.intellij.openapi.editor.Document
import io.github.magicalwig34653.visualinspector.bridge.PathResolution
import io.github.magicalwig34653.visualinspector.bridge.ProjectPathResolver
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.ui.OnePixelSplitter
import io.github.magicalwig34653.visualinspector.css.PreviewSync
import io.github.magicalwig34653.visualinspector.css.StyleListPanel
import io.github.magicalwig34653.visualinspector.css.StyleResolver
import io.github.magicalwig34653.visualinspector.css.StylesReport
import io.github.magicalwig34653.visualinspector.media.MediaSupport
import java.nio.file.Path
import com.intellij.openapi.ui.ComponentValidator
import com.intellij.openapi.ui.Messages
import com.intellij.openapi.ui.ValidationInfo
import com.intellij.ui.DocumentAdapter
import com.intellij.ui.JBColor
import com.intellij.ui.SimpleTextAttributes
import javax.swing.event.DocumentEvent
import com.intellij.openapi.util.Disposer
import com.intellij.openapi.util.io.FileUtil
import com.intellij.ui.components.JBLabel
import com.intellij.ui.components.JBTextField
import com.intellij.util.ui.JBFont
import com.intellij.util.ui.JBUI
import java.awt.GridBagConstraints
import java.awt.GridBagLayout
import javax.swing.JTextPane
import javax.swing.text.SimpleAttributeSet
import javax.swing.text.StyleConstants
import java.awt.CardLayout
import org.cef.handler.CefDisplayHandlerAdapter
import org.cef.handler.CefLoadHandler
import com.intellij.ui.jcef.JBCefBrowser
import com.intellij.ui.jcef.JBCefBrowserBase
import com.intellij.ui.jcef.JBCefJSQuery
import com.intellij.util.Urls
import io.github.magicalwig34653.visualinspector.action.PreviewHost
import io.github.magicalwig34653.visualinspector.action.PreviewSurface
import io.github.magicalwig34653.visualinspector.bridge.BridgeMessage
import io.github.magicalwig34653.visualinspector.bridge.BridgeMessageValidator
import io.github.magicalwig34653.visualinspector.bridge.PageMessageHandler
import io.github.magicalwig34653.visualinspector.server.InspectorBundle
import io.github.magicalwig34653.visualinspector.server.PreviewGate
import io.github.magicalwig34653.visualinspector.bridge.ValidationResult
import org.cef.browser.CefBrowser
import org.cef.browser.CefFrame
import org.cef.handler.CefLifeSpanHandlerAdapter
import org.cef.handler.CefLoadHandlerAdapter
import org.cef.handler.CefRequestHandlerAdapter
import org.cef.network.CefRequest
import org.jetbrains.ide.BuiltInServerManager
import java.net.URI
import java.awt.BorderLayout
import java.awt.FlowLayout
import javax.swing.JButton
import javax.swing.SwingUtilities
import javax.swing.JComponent
import javax.swing.JPanel

/**
 * Minimal JCEF preview: address field, navigation veto, JS bridge round trip.
 * Must only be created when `JBCefApp.isSupported()` is true. Everything is disposed with [parent].
 */
class PreviewPanel(private val project: Project, parent: Disposable) : Disposable, PreviewSurface {
    private val browser: JBCefBrowser = JBCefBrowser.createBuilder().setUrl(PreviewUrlPolicy.BLANK).build()
    private val query: JBCefJSQuery = JBCefJSQuery.create(browser as JBCefBrowserBase)
    private val modeQuery: JBCefJSQuery = JBCefJSQuery.create(browser as JBCefBrowserBase)
    private val pathsQuery: JBCefJSQuery = JBCefJSQuery.create(browser as JBCefBrowserBase)
    private val stylesQuery: JBCefJSQuery = JBCefJSQuery.create(browser as JBCefBrowserBase)
    private val highlightedQuery: JBCefJSQuery = JBCefJSQuery.create(browser as JBCefBrowserBase)
    private val relatedQuery: JBCefJSQuery = JBCefJSQuery.create(browser as JBCefBrowserBase)
    private val relatedBar = RelatedFilesBar(::openRelated)
    /** Last file report of the loaded page. */
    @Volatile private var relatedReport: RelatedReport? = null
    /** What the running highlight is called in its result. */
    @Volatile private var highlightLabel: String? = null
    private val loader = PageLoader(browser::loadURL) { browser.cefBrowser.loadURL(it) }
    private val media = MediaSupport(project, this, browser, ::isMainFrameTrusted, ::textOf) { openStyle(it.path, it.offset) }
    private val styleList = StyleListPanel(this, ::documentOf) { entry -> openStyle(entry.path!!, entry.offset) }
    private val status = JBLabel("Waiting for a preview page")
    private val trustButton = JButton("Trust this origin").apply { isVisible = false; addActionListener { onTrustButton() } }
    private val trustedOrigins = project.service<TrustedOriginsService>()
    /** Normalized origin of the main frame after the last load (null: none or not allowed). */
    @Volatile private var currentOrigin: String? = null
    /** Why the last main frame load failed, until the user loads again or a page answers. */
    @Volatile private var loadFailure: String? = null
    /** True once the inspector script is in the loaded page. */
    @Volatile private var pageReady = false
    /** Takes the preview's place when the page did not load; a text pane, so that the lines wrap when narrow. */
    private val failureText = JTextPane().apply {
        isEditable = false
        isOpaque = false
        font = JBFont.label()
        border = JBUI.Borders.empty(16)
    }
    private val failurePane = JPanel(GridBagLayout()).apply {
        add(failureText, GridBagConstraints().apply { weightx = 1.0; fill = GridBagConstraints.HORIZONTAL })
    }
    private val pageCards = JPanel(CardLayout())
    /** Files that have elements in the loaded page, from their `data-vi-src` attributes (not from the URL). */
    @Volatile private var pagePaths: Set<String> = emptySet()
    private val inspectToggle = inspectToggleButton()
    /** The button's state for the load handler's thread; every new page starts with it. */
    @Volatile private var inspectWanted = inspectToggle.isSelected
    /** Project-relative path of the HTML file currently shown (null when not an IDE-served project page). */
    @Volatile override var loadedRelativePath: String? = null
        private set
    private val address = JBTextField().apply {
        val color = JBColor(PreviewAddress.PLACEHOLDER_LIGHT, PreviewAddress.PLACEHOLDER_DARK)
        emptyText.appendText(PreviewUrlPolicy.EXAMPLE, SimpleTextAttributes(SimpleTextAttributes.STYLE_PLAIN, color))
    }
    private val addressError = ComponentValidator(this)
    private val follower = AddressFollower(address)
    /** The full URL behind the short address of the last page the plugin opened itself. */
    private var generatedUrl: String? = null
    private val token = PreviewGate.newToken()
    private val host = project.service<PreviewHost>()
    private val messageHandler: PageMessageHandler = PageMessageHandler(
        { project.guessProjectDir()?.toNioPath() },
        IdeEditorOpener(project),
        IdeUnmappableNotifier(project) { path, offset -> messageHandler.navigate(path, offset, null) },
        { isMainFrameTrusted() },
    )
    /** Origin of the last token-bearing URL; later same-origin pages carry the token cookie instead. */
    @Volatile private var previewOrigin: String? = null
    @Volatile private var disposed = false
    val component: JComponent = JPanel(BorderLayout())
    private val sync = PreviewSync(project, this, ::runInPage, { browser.cefBrowser.reloadIgnoreCache() }, ::changesPage)

    init {
        Disposer.register(parent, this)
        host.panel = this
        Disposer.register(this, browser)
        Disposer.register(this, query)
        Disposer.register(this, modeQuery)
        Disposer.register(this, pathsQuery)
        Disposer.register(this, stylesQuery)
        Disposer.register(this, highlightedQuery)
        Disposer.register(this, relatedQuery)

        relatedQuery.addHandler { raw ->
            if (isMainFrameTrusted()) {
                relatedReport = RelatedReport.parse(raw)
                showRelated()
            }
            JBCefJSQuery.Response("ok")
        }

        highlightedQuery.addHandler { raw ->
            // The count is page data: only a plain number is used.
            val count = raw?.toIntOrNull()
            val result = if (count != null && isMainFrameTrusted()) PageStatus.answered(highlightLabel, count) else null
            if (result != null) {
                highlightLabel = null
                setStatus(result)
                if (count == 0) ApplicationManager.getApplication().invokeLater({
                    if (!disposed) host.warn(result)
                }, ModalityState.any())
            }
            JBCefJSQuery.Response("ok")
        }

        stylesQuery.addHandler { raw ->
            if (isMainFrameTrusted()) StylesReport.parse(raw)?.let(::showStyles)
            JBCefJSQuery.Response("ok")
        }

        pathsQuery.addHandler { raw ->
            // Same origin check as the bridge: the query cannot tell which frame called it.
            if (isMainFrameTrusted()) {
                pagePaths = PagePaths.parse(raw)
                showRelated()
            }
            JBCefJSQuery.Response("ok")
        }

        modeQuery.addHandler { on ->
            if (!isMainFrameTrusted()) return@addHandler JBCefJSQuery.Response("ok")
            ApplicationManager.getApplication().invokeLater({
                if (!disposed) inspectToggle.isSelected = on == "1" // setSelected does not fire the ActionListener
            }, ModalityState.any())
            JBCefJSQuery.Response("ok")
        }

        query.addHandler { raw ->
            val reply = messageHandler.handle(raw)
            if (!isMainFrameTrusted()) {
                setStatus("Blocked a message from an origin that is not trusted")
                return@addHandler JBCefJSQuery.Response(reply)
            }
            BridgeMessageValidator.validate(raw).let { r ->
                if (r is ValidationResult.Valid) {
                    val m = r.message
                    if (m is BridgeMessage.Navigate) host.lastNavigate = m
                    val code = Regex("\"type\":\"error\".*?\"code\":\"([a-z_]+)\"|\"code\":\"([a-z_]+)\".*?\"type\":\"error\"")
                        .find(reply)?.groupValues?.drop(1)?.firstOrNull { it.isNotEmpty() }
                    setStatus(
                        when {
                            m is BridgeMessage.Navigate -> PageStatus.opened(m.path, reply, m.label)
                            code != null -> "Error: ${code} (${m::class.simpleName})"
                            m is BridgeMessage.Hello -> "Inspector ready"
                            m is BridgeMessage.Unmappable -> "Unmappable: <${m.tag}> has no source location"
                            else -> "Received ${m::class.simpleName}"
                        },
                    )
                } else if (r is ValidationResult.Rejected) setStatus("Dropped a message (${r.code.wire})")
            }
            JBCefJSQuery.Response(reply)
        }

        // The failure pane takes the place of the IDE's error page.
        browser.setErrorPage { _, _, _ -> null }

        val client = browser.jbCefClient
        // Links, redirects and history changes in the page move the address along.
        client.addDisplayHandler(object : CefDisplayHandlerAdapter() {
            override fun onAddressChange(b: CefBrowser?, frame: CefFrame?, url: String?) {
                if (frame?.isMain != true) return
                ApplicationManager.getApplication().invokeLater({ if (!disposed) followPage(url) }, ModalityState.any())
            }
        }, browser.cefBrowser)
        client.addRequestHandler(object : CefRequestHandlerAdapter() {
            override fun onBeforeBrowse(
                b: CefBrowser?, frame: CefFrame?, request: CefRequest?, userGesture: Boolean, isRedirect: Boolean,
            ): Boolean {
                val allowed = PreviewUrlPolicy.isAllowedNavigation(request?.url)
                // The failure stays: the browser also navigates to show its own error page for the same address.
                if (allowed && frame?.isMain == true) {
                    pageReady = false
                    media.leaving(request?.url)
                }
                return !allowed // true cancels
            }
        }, browser.cefBrowser)
        client.addLifeSpanHandler(object : CefLifeSpanHandlerAdapter() {
            override fun onBeforePopup(b: CefBrowser?, frame: CefFrame?, targetUrl: String?, targetFrameName: String?): Boolean =
                true // never open popups
        }, browser.cefBrowser)
        client.addLoadHandler(object : CefLoadHandlerAdapter() {
            override fun onLoadError(
                b: CefBrowser?, frame: CefFrame?, errorCode: CefLoadHandler.ErrorCode?, errorText: String?, failedUrl: String?,
            ) {
                if (frame?.isMain != true) return
                val failure = PageStatus.loadFailure(failedUrl.orEmpty(), errorCode?.code ?: 0) ?: return
                loadFailure = failure
                media.clear()
                pagePaths = emptySet()
                clearRelated()
                loadedRelativePath = null
                currentOrigin = null
                updateTrustUi()
                setStatus("Page not loaded")
                // One sentence per line.
                SwingUtilities.invokeLater {
                    if (!disposed) showMessage("The page did not load", failure.replace(Regex("(?<=[.]) "), "\n"))
                }
            }

            override fun onLoadEnd(b: CefBrowser?, frame: CefFrame?, httpStatusCode: Int) {
                if (frame?.isMain != true) return
                // Only a page that answered ends a failure; the browser's own error page has no HTTP status.
                if (loadFailure != null) {
                    if (httpStatusCode < 100) return
                    loadFailure = null
                    SwingUtilities.invokeLater { if (!disposed) showCard(BROWSER_CARD) }
                }
                pagePaths = emptySet()
                clearRelated()
                SwingUtilities.invokeLater { if (!disposed) styleList.clear() }
                val origin = TrustedOrigins.originOf(frame.url)
                currentOrigin = origin
                if (origin == null) { loadedRelativePath = null; updateTrustUi(); return }
                // Built-in server: only previews opened with our token. Any other origin: only after user confirmation.
                if (!isTrusted(origin)) {
                    loadedRelativePath = null
                    updateTrustUi()
                    setStatus("Inspector is off: $origin is not trusted. Use \"Trust this origin\" to enable it.")
                    return
                }
                loadedRelativePath = if (origin == previewOrigin) relativePathOf(frame.url) else null
                updateTrustUi()
                val bundle = InspectorBundle.source
                if (bundle == null) { setStatus(InspectorBundle.MISSING_MESSAGE); return }
                val send = query.inject(
                    "msg",
                    "function(r){}",
                    "function(c,m){}",
                )
                val modeSend = modeQuery.inject("on", "function(r){}", "function(c,m){}")
                val pathsSend = pathsQuery.inject("p", "function(r){}", "function(c,m){}")
                val stylesSend = stylesQuery.inject("s", "function(r){}", "function(c,m){}")
                val highlightedSend = highlightedQuery.inject("n", "function(r){}", "function(c,m){}")
                val relatedSend = relatedQuery.inject("f", "function(r){}", "function(c,m){}")
                b?.executeJavaScript(
                    "window.__viSend=function(msg){$send};window.__viSend.mode=function(on){$modeSend};" +
                        "window.__viSend.paths=function(p){$pathsSend};window.__viSend.styles=function(s){$stylesSend};" +
                        "window.__viSend.highlighted=function(n){$highlightedSend};" +
                        "window.__viSend.related=function(f){$relatedSend};" +
                        InspectorBundle.bootstrap(bundle, projectRoots(), inspectWanted),
                    frame.url, 0,
                )
                pageReady = true
                media.pageLoaded()
                SwingUtilities.invokeLater { if (!disposed) host.clearWarning() }
                SwingUtilities.invokeLater { if (!disposed) sync.pageLoaded() }
            }
        }, browser.cefBrowser)

        addressError.installOn(address)
        address.document.addDocumentListener(object : DocumentAdapter() {
            override fun textChanged(e: DocumentEvent) = addressError.updateInfo(null)
        })
        val go = JButton("Go").apply { addActionListener { loadTyped() } }
        address.addActionListener { loadTyped() }
        inspectToggle.addActionListener { setInspectMode(inspectToggle.isSelected) }
        // Also fires when Alt+click in the page moved the button (no ActionListener then).
        inspectToggle.addItemListener { inspectWanted = inspectToggle.isSelected }
        val builtIn = JButton("Built-in server").apply { addActionListener { openFromBuiltInServer(null) } }
        val south = JPanel(BorderLayout()).apply {
            add(status, BorderLayout.CENTER)
            add(trustButton, BorderLayout.EAST)
        }
        val bar = previewToolbar(
            address,
            JPanel(FlowLayout(FlowLayout.RIGHT, 2, 0)).apply { add(inspectToggle); add(go); add(builtIn) },
        )
        val north = JPanel(BorderLayout()).apply {
            add(bar, BorderLayout.NORTH)
            add(relatedBar, BorderLayout.CENTER)
        }
        component.add(north, BorderLayout.NORTH)
        val split = OnePixelSplitter(true, 0.65f).apply {
            firstComponent = pageCards.apply {
                add(media.component, BROWSER_CARD)
                add(failurePane, FAILURE_CARD)
            }
            showMessage(PageStatus.NO_PAGE_TITLE, PageStatus.NO_PAGE_STEPS)
            secondComponent = styleList
        }
        component.add(split, BorderLayout.CENTER)
        component.add(south, BorderLayout.SOUTH)
    }

    private fun loadTyped() {
        val url = PreviewAddress.target(address.text.trim(), generatedUrl)
        if (url != generatedUrl) follower.show(url)
        load(url)
    }

    private fun openGenerated(url: String) {
        generatedUrl = url
        follower.show(PreviewAddress.shown(url))
        previewOrigin = TrustedOrigins.originOf(url)
        load(url)
    }

    private fun followPage(url: String?) {
        val builtIn = previewOrigin != null && TrustedOrigins.originOf(url) == previewOrigin
        val followed = follower.follow(url, builtIn) ?: return
        // "Go" on the short address of a built-in server page must reload that page, query included.
        generatedUrl = followed.takeIf { builtIn }
    }

    fun load(url: String) {
        if (!PreviewUrlPolicy.isAllowedTarget(url)) {
            // At the field, not in a dialog: the reason stays next to what has to change.
            address.requestFocusInWindow()
            addressError.updateInfo(ValidationInfo(PreviewUrlPolicy.rejection(url), address))
            return
        }
        addressError.updateInfo(null)
        follower.accept()
        loadFailure = null
        pageReady = false
        host.clearWarning() // it is about the page before this one
        showCard(BROWSER_CARD)
        setStatus("Loading the page…")
        loader.go(url)
    }

    private fun showCard(card: String) = (pageCards.layout as CardLayout).show(pageCards, card)

    private fun showMessage(title: String, body: String) {
        failureText.text = title + "\n\n" + body
        val centered = SimpleAttributeSet().also { StyleConstants.setAlignment(it, StyleConstants.ALIGN_CENTER) }
        failureText.styledDocument.setParagraphAttributes(0, failureText.document.length, centered, false)
        val bold = SimpleAttributeSet().also { StyleConstants.setBold(it, true) }
        failureText.styledDocument.setCharacterAttributes(0, title.length, bold, false)
        showCard(FAILURE_CARD)
    }

    /** Built-in server URL (with IDE auth token and preview token) of a project-relative file, or the project root. */
    private fun previewUrl(relativePath: String?): String {
        val manager = BuiltInServerManager.getInstance()
        val path = "/" + project.name + "/" + (relativePath ?: "")
        val base = "http://127.0.0.1:${manager.waitForStart().port}" + URI(null, null, path, null).rawPath
        // addAuthToken replaces any query, so the preview token is appended after it.
        val authed = Urls.parseEncoded(base)?.let { manager.addAuthToken(it).toExternalForm() } ?: base
        return authed + (if ('?' in authed) "&" else "?") + "${PreviewGate.PARAM}=$token"
    }

    override val pageProblem: String?
        get() = PageStatus.problem(
            loadFailure, browser.cefBrowser.url, isMainFrameTrusted(), InspectorBundle.source != null, pageReady,
        )

    /** Opens a project HTML file in the preview. Safe to call from the EDT. */
    override fun openFile(relativePath: String) = openFromBuiltInServer(relativePath)

    /** A project file, or the project root for null, served by the built-in server. */
    private fun openFromBuiltInServer(relativePath: String?) {
        ApplicationManager.getApplication().executeOnPooledThread {
            val url = previewUrl(relativePath)
            ApplicationManager.getApplication().invokeLater({
                if (!disposed) openGenerated(url)
            }, ModalityState.any())
        }
    }

    /** IDE to page message (already built by the validated serializer). */
    private fun sendToPage(message: BridgeMessage) {
        if (!isMainFrameTrusted()) return
        val json = BridgeMessageValidator.serialize(message)
        browser.cefBrowser.executeJavaScript(
            "if(window.__viReceive)window.__viReceive(${GsonBuilder().create().toJson(json)});", PreviewUrlPolicy.BLANK, 0)
    }

    override fun highlight(message: BridgeMessage.Highlight, label: String) {
        expectHighlight(label)
        sendToPage(message)
    }

    private fun expectHighlight(label: String) {
        highlightLabel = label
        setStatus("Highlighting $label…")
    }

    /** Takes the frames off the page; the status follows the page's answer. */
    override fun clearHighlight() {
        highlightLabel = null
        sendToPage(BridgeMessage.Clear(null))
    }

    /** Frames the elements a CSS selector applies to. */
    override fun highlightSelector(selector: String) {
        expectHighlight(selector)
        runInPage("if(window.__viReceive&&window.__viReceive.selector)window.__viReceive.selector(${GsonBuilder().create().toJson(selector)});")
    }

    private fun runInPage(script: String) {
        if (isMainFrameTrusted()) browser.cefBrowser.executeJavaScript(script, PreviewUrlPolicy.BLANK, 0)
    }

    private fun showStyles(report: StylesReport) {
        ApplicationManager.getApplication().executeOnPooledThread {
            val base = project.guessProjectDir()?.toNioPath() ?: return@executeOnPooledThread
            val entries = StyleResolver(base, project.name, ::textOf).resolve(report)
            ApplicationManager.getApplication().invokeLater({
                if (!disposed) styleList.show(report.label, entries)
            }, ModalityState.any())
        }
    }

    /** The text whose offsets the editor uses: the open document, else the file with "\n" line ends. */
    private fun textOf(file: Path): String {
        val virtual = LocalFileSystem.getInstance().refreshAndFindFileByNioFile(file) ?: return ""
        return runReadActionBlocking { FileDocumentManager.getInstance().getDocument(virtual)?.text.orEmpty() }
    }

    private fun documentOf(path: String): Document? {
        val base = project.guessProjectDir()?.toNioPath() ?: return null
        val file = (ProjectPathResolver.resolve(path, base) as? PathResolution.Resolved)?.file ?: return null
        val virtual = LocalFileSystem.getInstance().findFileByNioFile(file) ?: return null
        return runReadActionBlocking { FileDocumentManager.getInstance().getDocument(virtual) }
    }

    private fun openStyle(path: String, offset: Int) {
        setStatus(PageStatus.opened(path, messageHandler.navigate(path, offset, null)))
    }

    private fun showRelated() {
        val report = relatedReport ?: return
        val markup = pagePaths
        ApplicationManager.getApplication().executeOnPooledThread {
            val base = project.guessProjectDir()?.toNioPath() ?: return@executeOnPooledThread
            val files = RelatedFiles(base, project.name).resolve(report, markup)
            ApplicationManager.getApplication().invokeLater({
                // Not for a page that has been left meanwhile.
                if (!disposed && relatedReport === report) {
                    relatedBar.show(files)
                    sync.pageFiles(files, report)
                }
            }, ModalityState.any())
        }
    }

    private fun clearRelated() {
        relatedReport = null
        sync.pageFiles(emptyList(), null)
        SwingUtilities.invokeLater { if (!disposed) relatedBar.show(emptyList()) }
    }

    /** Opens a file of the bar; a file that is already open keeps its caret. */
    private fun openRelated(path: String) {
        val base = project.guessProjectDir()?.toNioPath() ?: return
        val file = (ProjectPathResolver.resolve(path, base) as? PathResolution.Resolved)?.file
        val virtual = file?.let { LocalFileSystem.getInstance().refreshAndFindFileByNioFile(it) }
        val opened = virtual != null && FileEditorManager.getInstance(project).openFile(virtual, true).isNotEmpty()
        setStatus(if (opened) "Opened $path" else "Could not open $path. Reload the page to update the file list.")
    }

    private fun setInspectMode(on: Boolean) {
        browser.cefBrowser.executeJavaScript(
            "if(window.__viReceive&&window.__viReceive.mode)window.__viReceive.mode($on);", PreviewUrlPolicy.BLANK, 0)
        setStatus(if (on) "Inspect mode on" else "Inspect mode off")
    }

    /** The project directory as opened and with symlinks resolved; a dev server may report either. */
    private fun projectRoots(): List<String> {
        val base = project.guessProjectDir()?.toNioPath() ?: return emptyList()
        val real = try { base.toRealPath() } catch (e: java.io.IOException) { base }
        return listOf(base, real).map { FileUtil.toSystemIndependentName(it.toString()) }.distinct()
    }

    /** `/projectName/rel/path.html` of the page URL to a project-relative path, or null. */
    private fun relativePathOf(url: String?): String? = try {
        val path = URI(url ?: return null).path ?: return null
        val prefix = "/" + project.name + "/"
        if (path.startsWith(prefix)) path.removePrefix(prefix) else null
    } catch (e: java.net.URISyntaxException) { null }

    /** True when the file has elements in the loaded page (matched by attribute paths, so PHP includes work). */
    override fun showsFile(relativePath: String): Boolean = loadedRelativePath == relativePath || relativePath in pagePaths

    /** A PHP file without markup of its own (settings, data) still shapes a PHP page. */
    private fun changesPage(relativePath: String): Boolean =
        showsFile(relativePath) || relativePath.endsWith(".php") && pagePaths.any { it.endsWith(".php") }

    /** Puts the cursor in the address field so the user can type the URL of a PHP page (the plugin starts no server). */
    override fun focusAddressBar() {
        address.selectAll()
        address.requestFocusInWindow()
    }

    private fun isTrusted(origin: String?): Boolean =
        TrustedOrigins.isTrusted(origin, previewOrigin, trustedOrigins.confirmed())

    /**
     * Checked at handling time against the browser's current URL: `JBCefJSQuery` gives no frame or origin, so a
     * script in a subframe or a navigated page cannot be told apart. Limit accepted in ADR 0005 and 0010.
     */
    private fun isMainFrameTrusted(): Boolean = !disposed && isTrusted(TrustedOrigins.originOf(browser.cefBrowser.url))

    private fun onTrustButton() {
        val origin = currentOrigin ?: return
        if (isTrusted(origin) && origin != previewOrigin) {
            trustedOrigins.revoke(origin)
            browser.cefBrowser.reload()
            return
        }
        if (isTrusted(origin)) return
        val ok = Messages.showDialog(
            project,
            "Allow the Visual Inspector overlay and bridge on $origin?\n\n" +
                "Scripts on that page can then ask the IDE to open files inside this project. Only trust servers you " +
                "started yourself, in development. You can revoke this with \"Revoke trust\".",
            "Trust $origin?", TrustPrompt.OPTIONS, TrustPrompt.DEFAULT, Messages.getWarningIcon(),
        ) == TrustPrompt.TRUST
        if (ok && trustedOrigins.trust(origin)) browser.cefBrowser.reload()
    }

    private fun updateTrustUi() {
        SwingUtilities.invokeLater {
            if (disposed) return@invokeLater
            val origin = currentOrigin
            val builtIn = origin != null && origin == previewOrigin
            trustButton.isVisible = origin != null && !builtIn
            trustButton.text = if (origin != null && isTrusted(origin)) "Revoke trust" else "Trust this origin"
            trustButton.toolTipText = origin
        }
    }

    private fun setStatus(text: String) {
        ApplicationManager.getApplication().invokeLater({ if (!disposed) status.text = text }, ModalityState.any())
    }

    private companion object {
        const val BROWSER_CARD = "browser"
        const val FAILURE_CARD = "failure"
    }

    override fun dispose() {
        disposed = true
        PreviewGate.revoke(token)
        if (host.panel === this) host.panel = null
    }
}
