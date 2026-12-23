package com.gymlog2.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * User preferences that don't fit naturally into the relational schema:
 * defaults the user picks once and that drive UI behaviour (e.g. the REST
 * timer's default length).
 *
 * Backed by SharedPreferences. Defaults to 60s rest which is what most lifters
 * use between sets of compound movements.
 */
class AppPrefs(context: Context) {
    private val sp: SharedPreferences =
        context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    private val _restSeconds = MutableStateFlow(sp.getInt(KEY_REST_SECONDS, 60).coerceIn(5, 600))
    /** Default rest period used when the user taps the REST button on the workout screen. */
    val restSeconds: StateFlow<Int> = _restSeconds.asStateFlow()

    fun setRestSeconds(value: Int) {
        val clamped = value.coerceIn(5, 600)
        sp.edit().putInt(KEY_REST_SECONDS, clamped).apply()
        _restSeconds.value = clamped
    }

    private val _welcomeSeen = MutableStateFlow(sp.getBoolean(KEY_WELCOME_SEEN, false))
    /** True once the first-launch import offer has been answered (imported or skipped). */
    val welcomeSeen: StateFlow<Boolean> = _welcomeSeen.asStateFlow()

    /** Synchronous read for choosing the NavHost start destination on first composition. */
    fun isWelcomeSeen(): Boolean = sp.getBoolean(KEY_WELCOME_SEEN, false)

    fun markWelcomeSeen() {
        sp.edit().putBoolean(KEY_WELCOME_SEEN, true).apply()
        _welcomeSeen.value = true
    }

    companion object {
        private const val FILE = "gym_log2_prefs"
        private const val KEY_REST_SECONDS = "default_rest_seconds"
        private const val KEY_WELCOME_SEEN = "welcome_seen_v2"
    }
}
