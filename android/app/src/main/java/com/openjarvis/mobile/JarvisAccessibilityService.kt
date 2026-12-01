package com.openjarvis.mobile

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent
import java.lang.ref.WeakReference

/**
 * Minimal, opt-in bridge for approved global navigation actions only.
 * It does not inspect window text, capture keystrokes, click arbitrary controls or read messages.
 */
class JarvisAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        super.onServiceConnected()
        activeService = WeakReference(this)
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    fun performApprovedAction(action: String): Boolean {
        val globalAction = when (action) {
            ACTION_BACK -> GLOBAL_ACTION_BACK
            ACTION_HOME -> GLOBAL_ACTION_HOME
            ACTION_RECENTS -> GLOBAL_ACTION_RECENTS
            ACTION_NOTIFICATIONS -> GLOBAL_ACTION_NOTIFICATIONS
            ACTION_QUICK_SETTINGS -> GLOBAL_ACTION_QUICK_SETTINGS
            else -> return false
        }
        return performGlobalAction(globalAction)
    }

    override fun onDestroy() {
        if (activeService?.get() === this) activeService = null
        super.onDestroy()
    }

    companion object {
        const val ACTION_BACK = "system_back"
        const val ACTION_HOME = "system_home"
        const val ACTION_RECENTS = "system_recents"
        const val ACTION_NOTIFICATIONS = "system_notifications"
        const val ACTION_QUICK_SETTINGS = "system_quick_settings"

        @Volatile
        private var activeService: WeakReference<JarvisAccessibilityService>? = null

        fun dispatch(action: String): Boolean =
            activeService?.get()?.performApprovedAction(action) ?: false
    }
}
