package com.InfiniteStack.campusrunner.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class ThemeMode {
    SYSTEM, LIGHT, DARK;

    companion object {
        fun fromString(value: String?): ThemeMode =
            entries.firstOrNull { it.name == value } ?: SYSTEM
    }
}

open class TokenStore(context: Context? = null) {
    private val prefs: SharedPreferences? =
        context?.getSharedPreferences("campus_runner_prefs", Context.MODE_PRIVATE)

    private var memToken: String? = null
    private var memUserId: String? = null
    private var memUserName: String? = null
    private var memUserEmail: String? = null
    private var memUserPhone: String? = null
    private var memRunnerRunId: String? = null
    private var memSavedStores: Set<String> = emptySet()
    private var memNotificationsEnabled: Boolean = true

    private val _themeMode = MutableStateFlow(
        ThemeMode.fromString(prefs?.getString("theme_mode", ThemeMode.SYSTEM.name))
    )
    val themeMode: StateFlow<ThemeMode> = _themeMode.asStateFlow()

    open var token: String?
        get() = prefs?.getString("jwt_token", null) ?: memToken
        set(value) {
            prefs?.edit()?.putString("jwt_token", value)?.apply()
            memToken = value
        }

    open var userId: String?
        get() = prefs?.getString("user_id", null) ?: memUserId
        set(value) {
            prefs?.edit()?.putString("user_id", value)?.apply()
            memUserId = value
        }

    open var userName: String?
        get() = prefs?.getString("user_name", null) ?: memUserName
        set(value) {
            prefs?.edit()?.putString("user_name", value)?.apply()
            memUserName = value
        }

    open var userEmail: String?
        get() = prefs?.getString("user_email", null) ?: memUserEmail
        set(value) {
            prefs?.edit()?.putString("user_email", value)?.apply()
            memUserEmail = value
        }

    open var userPhone: String?
        get() = prefs?.getString("user_phone", null) ?: memUserPhone
        set(value) {
            prefs?.edit()?.putString("user_phone", value)?.apply()
            memUserPhone = value
        }

    open var runnerRunId: String?
        get() = prefs?.getString("runner_run_id", null) ?: memRunnerRunId
        set(value) {
            prefs?.edit()?.putString("runner_run_id", value)?.apply()
            memRunnerRunId = value
        }

    open var savedStoreNames: Set<String>
        get() = prefs?.getStringSet("saved_stores", null) ?: memSavedStores
        set(value) {
            prefs?.edit()?.putStringSet("saved_stores", value)?.apply()
            memSavedStores = value
        }

    open var notificationsEnabled: Boolean
        get() = prefs?.getBoolean("push_notifications_enabled", true) ?: memNotificationsEnabled
        set(value) {
            prefs?.edit()?.putBoolean("push_notifications_enabled", value)?.apply()
            memNotificationsEnabled = value
        }

    open fun toggleSavedStore(storeName: String): Set<String> {
        val updated = savedStoreNames.toMutableSet()
        if (!updated.add(storeName)) {
            updated.remove(storeName)
        }
        savedStoreNames = updated
        return updated
    }

    open fun setThemeMode(mode: ThemeMode) {
        prefs?.edit()?.putString("theme_mode", mode.name)?.apply()
        _themeMode.value = mode
    }

    open fun clearSession() {
        val currentTheme = _themeMode.value.name
        val currentSaved = savedStoreNames.toSet()
        val currentNotifs = notificationsEnabled
        prefs?.edit()?.clear()
            ?.putString("theme_mode", currentTheme)
            ?.putStringSet("saved_stores", currentSaved)
            ?.putBoolean("push_notifications_enabled", currentNotifs)
            ?.apply()
        memToken = null
        memUserId = null
        memUserName = null
        memUserEmail = null
        memUserPhone = null
        memRunnerRunId = null
    }
}
