package io.github.magicalwig34653.visualinspector.action

import com.intellij.notification.Notification
import com.intellij.notification.Notifications
import com.intellij.openapi.actionSystem.ActionUiKind
import com.intellij.openapi.actionSystem.AnActionEvent
import com.intellij.openapi.actionSystem.CommonDataKeys
import com.intellij.openapi.actionSystem.Presentation
import com.intellij.openapi.actionSystem.impl.SimpleDataContext
import com.intellij.openapi.components.service
import com.intellij.testFramework.fixtures.BasePlatformTestCase
import io.github.magicalwig34653.visualinspector.bridge.BridgeMessage

class HighlightStatusTest : BasePlatformTestCase() {
    private class FakePreview(override var pageProblem: String?) : PreviewSurface {
        val sent = mutableListOf<String>()
        override val loadedRelativePath: String? = null
        override fun showsFile(relativePath: String) = false
        override fun highlightSelector(selector: String) { sent.add(selector) }
        override fun highlight(message: BridgeMessage.Highlight, label: String) { sent.add(label) }
        override fun openFile(relativePath: String) {}
        override fun focusAddressBar() {}
    }

    private val warnings = mutableListOf<Notification>()

    private var subscribed = false

    private fun highlightCssRule(preview: FakePreview) {
        if (!subscribed) project.messageBus.connect(testRootDisposable).subscribe(Notifications.TOPIC, object : Notifications {
            override fun notify(notification: Notification) { warnings.add(notification) }
        })
        subscribed = true
        project.service<PreviewHost>().panel = preview
        myFixture.configureByText("style.css", ".na<caret>me { color: red; }")
        val context = SimpleDataContext.builder()
            .add(CommonDataKeys.PROJECT, project)
            .add(CommonDataKeys.VIRTUAL_FILE, myFixture.file.virtualFile)
            .add(CommonDataKeys.EDITOR, myFixture.editor)
            .build()
        HighlightInPreviewAction().actionPerformed(
            AnActionEvent.createEvent(context, Presentation(), "test", ActionUiKind.NONE, null),
        )
    }

    override fun tearDown() {
        try { project.service<PreviewHost>().panel = null } finally { super.tearDown() }
    }

    fun testNoSuccessAndNothingSentWhileThePageCannotBeReached() {
        val preview = FakePreview(HighlightMessages.untrusted())
        highlightCssRule(preview)
        assertEquals(emptyList<String>(), preview.sent)
        assertEquals(1, warnings.size)
        assertTrue(warnings.single().content, warnings.single().content.contains("is not trusted yet"))
    }

    fun testAReachablePageGetsTheHighlight() {
        val preview = FakePreview(null)
        highlightCssRule(preview)
        assertEquals(listOf(".name"), preview.sent)
        assertEquals(0, warnings.size)
    }

    fun testTheNextHighlightTakesTheOldWarningAway() {
        val preview = FakePreview(HighlightMessages.untrusted())
        highlightCssRule(preview)
        preview.pageProblem = null
        highlightCssRule(preview)
        assertTrue(warnings.first().isExpired)
    }
}
