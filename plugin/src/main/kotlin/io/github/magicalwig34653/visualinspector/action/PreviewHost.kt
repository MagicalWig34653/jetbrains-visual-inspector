package io.github.magicalwig34653.visualinspector.action

import com.intellij.notification.Notification
import com.intellij.notification.NotificationGroupManager
import com.intellij.notification.NotificationType
import com.intellij.openapi.components.Service
import com.intellij.openapi.project.Project
import com.intellij.openapi.util.text.StringUtil
import io.github.magicalwig34653.visualinspector.bridge.BridgeMessage

/** Per-project handle to the live preview panel plus the last selection, for the editor actions. */
@Service(Service.Level.PROJECT)
class PreviewHost(private val project: Project) {
    @Volatile var panel: PreviewSurface? = null
    @Volatile var lastNavigate: BridgeMessage.Navigate? = null
    @Volatile var lastHighlight: BridgeMessage.Highlight? = null
    private var warning: Notification? = null

    /** A non-modal warning; it replaces the previous one, so no outdated reason stays on screen. */
    fun warn(text: String) {
        clearWarning()
        warning = NotificationGroupManager.getInstance().getNotificationGroup("Visual Inspector")
            .createNotification("Visual Inspector", StringUtil.escapeXmlEntities(text), NotificationType.WARNING)
            .also { it.notify(project) }
    }

    fun clearWarning() {
        warning?.expire()
        warning = null
    }
}
