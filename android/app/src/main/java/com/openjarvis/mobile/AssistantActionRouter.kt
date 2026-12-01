package com.openjarvis.mobile

import android.content.Context
import android.content.Intent
import android.net.Uri
import org.json.JSONObject

/** Strict allowlist router. LLM output is treated as untrusted data, never as executable code. */
class AssistantActionRouter(private val context: Context) {
    data class Action(val type: String, val query: String = "", val packageName: String = "")

    fun parse(json: String): Action? = runCatching {
        val value = JSONObject(json)
        val type = value.optString("type")
        val query = value.optString("query").trim().take(160)
        val packageName = value.optString("package").trim()
        when (type) {
            "open_app" -> if (packageName in ALLOWED_PACKAGES.values) Action(type, packageName = packageName) else null
            "search_youtube", "search_spotify" -> if (query.isNotBlank()) Action(type, query) else null
            "system_back", "system_home", "system_recents",
            "system_notifications", "system_quick_settings" -> Action(type)
            else -> null
        }
    }.getOrNull()

    fun execute(action: Action): Boolean = when (action.type) {
        "open_app" -> AndroidSystemAccess.openApp(context, action.packageName)
        "search_youtube" -> openUri("https://www.youtube.com/results?search_query=${Uri.encode(action.query)}")
        "search_spotify" -> openUri("spotify:search:${Uri.encode(action.query)}")
        "system_back", "system_home", "system_recents",
        "system_notifications", "system_quick_settings" -> false // Requires the user-enabled Accessibility bridge.
        else -> false
    }

    private fun openUri(uri: String): Boolean = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(uri))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)

    companion object {
        val ALLOWED_PACKAGES = mapOf(
            "instagram" to "com.instagram.android",
            "spotify" to "com.spotify.music",
            "youtube" to "com.google.android.youtube",
        )
    }
}
