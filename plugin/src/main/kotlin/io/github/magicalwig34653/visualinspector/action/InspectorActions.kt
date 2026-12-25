package io.github.magicalwig34653.visualinspector.action

import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.actionSystem.ActionUpdateThread
import com.intellij.openapi.actionSystem.AnAction
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.application.PathManager
import com.intellij.openapi.components.service
import com.intellij.openapi.ide.CopyPasteManager
import com.intellij.openapi.project.DumbAware
import com.intellij.openapi.project.Project
import com.intellij.openapi.project.guessProjectDir
import com.intellij.openapi.vfs.VfsUtilCore
import com.intellij.openapi.vfs.VirtualFile
import com.intellij.openapi.wm.ToolWindowManager
import com.intellij.psi.PsiDocumentManager
import io.github.magicalwig34653.visualinspector.css.CssRules
import io.github.magicalwig34653.visualinspector.bridge.BridgeMessage
import io.github.magicalwig34653.visualinspector.php.PhpSupport
import io.github.magicalwig34653.visualinspector.product.ProductGuard
import java.awt.datatransfer.StringSelection
import java.nio.file.Path

private const val TOOL_WINDOW_ID = "Visual Inspector"

private fun VirtualFile.isHtml() = extension?.lowercase() in setOf("html", "htm")
private fun VirtualFile.isMarkup() = isHtml() || extension?.lowercase() in setOf("php", "vue")
private fun VirtualFile.isStylesheet() = extension?.lowercase() == "css"
private fun Project.relativePathOf(file: VirtualFile): String? =
    guessProjectDir()?.let { VfsUtilCore.getRelativePath(file, it) }

abstract class InspectorAction : AnAction(), DumbAware {
    protected open fun appliesTo(file: VirtualFile) = file.isHtml()
    override fun getActionUpdateThread() = ActionUpdateThread.BGT
    override fun update(e: AnActionEvent) {
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE)
        e.presentation.isEnabledAndVisible = ProductGuard.isSupportedIde() && e.project != null && file != null && appliesTo(file)
    }
}

/** Opens the current HTML file in the preview through the built-in server, with the preview token. */
class OpenInInspectorAction : InspectorAction() {
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val file = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
        val rel = project.relativePathOf(file) ?: return
        val tw = ToolWindowManager.getInstance(project).getToolWindow(TOOL_WINDOW_ID) ?: return
        tw.show { project.service<PreviewHost>().panel?.openFile(rel) }
    }
}

/** Focuses the preview's address bar so the user can type the URL of a PHP or dev server page. Starts no process. */
class OpenServerPageAction : AnAction(), DumbAware {
    override fun getActionUpdateThread() = ActionUpdateThread.BGT
    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = ProductGuard.isSupportedIde() && e.project != null
    }
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val tw = ToolWindowManager.getInstance(project).getToolWindow(TOOL_WINDOW_ID) ?: return
        tw.show { project.service<PreviewHost>().panel?.focusAddressBar() }
    }
}

/** Puts the `php -S` command with the bundled prepend script on the clipboard. Starts no process. */
class CopyPhpServerCommandAction : AnAction(), DumbAware {
    override fun getActionUpdateThread() = ActionUpdateThread.BGT
    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = ProductGuard.isSupportedIde() && e.project?.basePath != null
    }
    override fun actionPerformed(e: AnActionEvent) {
        val project = e.project ?: return
        val root = project.basePath ?: return
        val script = PhpSupport.install(Path.of(PathManager.getSystemPath(), "visual-inspector"))
        CopyPasteManager.getInstance().setContents(StringSelection(PhpSupport.command(script, root)))
        NotificationGroupManager.getInstance().getNotificationGroup("Visual Inspector")
            .createNotification(
                "Visual Inspector",
                "PHP server command copied. Run it in your web root (development only), then use " +
                    "\"Open Local Server Page in Visual Inspector\".",
                NotificationType.INFORMATION,
            ).notify(project)
    }
}

/** Sends `highlight` for the tag around the caret. Manual only; there is no automatic caret listener. */
class HighlightInPreviewAction : InspectorAction() {
    override fun appliesTo(file: VirtualFile) = file.isMarkup() || file.isStylesheet()
    override fun actionPerformed(e: AnActionEvent) = highlight(e, next = false)
}

/** Takes the frames of the last highlight off the page. Not tied to a file, so it is there in any editor. */
class RemoveHighlightAction : AnAction(), DumbAware {
    override fun getActionUpdateThread() = ActionUpdateThread.BGT
    override fun update(e: AnActionEvent) {
        e.presentation.isEnabledAndVisible = ProductGuard.isSupportedIde() && e.project != null
    }
    override fun actionPerformed(e: AnActionEvent) {
        e.project?.service<PreviewHost>()?.panel?.clearHighlight()
    }
}

/** Re-sends `highlight` for the same tag with the next instance emphasized. */
class NextInstanceAction : InspectorAction() {
    override fun appliesTo(file: VirtualFile) = file.isMarkup()
    override fun actionPerformed(e: AnActionEvent) = highlight(e, next = true)
}

private fun highlight(e: AnActionEvent, next: Boolean) {
    val project = e.project ?: return
    val file = e.getData(CommonDataKeys.VIRTUAL_FILE) ?: return
    val editor = e.getData(CommonDataKeys.EDITOR) ?: return
    val host = project.service<PreviewHost>()
    host.clearWarning()
    val panel = host.panel ?: return host.warn(HighlightMessages.NO_PREVIEW)
    val rel = project.relativePathOf(file) ?: return
    panel.pageProblem?.let { return host.warn(it) }
    // In a CSS rule (a .css file or a <style> block) the preview frames what the rule applies to.
    val text = editor.document.text
    val selector = if (file.isStylesheet()) CssRules.selectorAt(text, editor.caretModel.offset)
    else CssRules.selectorInPage(text, editor.caretModel.offset)
    if (selector != null) {
        return panel.highlightSelector(selector)
    }
    if (file.isStylesheet()) return host.warn(HighlightMessages.NO_RULE)
    if (!panel.showsFile(rel)) return host.warn(
        if (panel.loadedRelativePath == null) HighlightMessages.notInPage(rel) else HighlightMessages.notServed(rel, panel.loadedRelativePath),
    )
    val psi = PsiDocumentManager.getInstance(project).getPsiFile(editor.document)
    val offset = psi?.let { HighlightTarget.tagOffsetAt(it, editor.caretModel.offset) }
        ?: return host.warn(HighlightMessages.NO_TAG)
    val last = host.lastHighlight
    val same = last != null && last.path == rel && last.offset == offset
    val count = host.lastNavigate?.takeIf { it.path == rel && it.offset == offset }?.count
    val index = if (next) HighlightTarget.nextIndex(if (same) last?.index else null, count) else null
    val msg = BridgeMessage.Highlight(rel, offset, index, null)
    host.lastHighlight = msg
    // A Vue component is addressed as a whole file; its offset 0 would only be noise.
    val line = editor.document.getLineNumber(offset) + 1 // the offset itself would read like a line number
    val target = if (file.extension?.lowercase() == "vue") rel else "$rel, line $line"
    panel.highlight(msg, target + (index?.let { " (instance ${it + 1})" } ?: ""))
}
