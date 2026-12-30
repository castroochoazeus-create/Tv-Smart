package com.example.tvsmart.util

import android.content.Context

object UserAgentManager {
    private const val PREFS_NAME = "playback_prefs"
    private const val KEY_USER_AGENT = "user_agent"
    const val DEFAULT_USER_AGENT = "Ultramax-v7.0"

    val PRESET_USER_AGENTS = arrayOf(
        "Ultramax-v7.0",
        "SmartIPTV/2.0",
        "IPTVSmarters/3.0",
        "VLC/3.0.18",
        "ExoPlayer/2.19.1"
    )

    fun getUserAgent(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_USER_AGENT, DEFAULT_USER_AGENT) ?: DEFAULT_USER_AGENT
    }

    fun setUserAgent(context: Context, userAgent: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_USER_AGENT, userAgent)
            .apply()
    }
}
