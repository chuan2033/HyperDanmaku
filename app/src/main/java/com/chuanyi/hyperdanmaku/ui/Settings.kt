package com.chuanyi.hyperdanmaku.ui

import android.content.SharedPreferences
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import com.chuanyi.hyperdanmaku.config.Config
import com.chuanyi.hyperdanmaku.config.extraApps
import com.chuanyi.hyperdanmaku.config.fullText
import com.chuanyi.hyperdanmaku.config.limitLength
import com.chuanyi.hyperdanmaku.config.maxLandscape
import com.chuanyi.hyperdanmaku.config.maxPortrait
import com.chuanyi.hyperdanmaku.config.steadySpeed

/** Observable view of the module settings; [prefs] is null while the module is not active. */
@Stable
class Settings(private val prefs: SharedPreferences?) {
    val available get() = prefs != null

    var fullText by mutableStateOf(prefs?.fullText ?: true)
        private set
    var limitLength by mutableStateOf(prefs?.limitLength ?: false)
        private set
    var maxPortrait by mutableStateOf(prefs?.maxPortrait ?: Config.DEFAULT_MAX_PORTRAIT)
        private set
    var maxLandscape by mutableStateOf(prefs?.maxLandscape ?: Config.DEFAULT_MAX_LANDSCAPE)
        private set
    var steadySpeed by mutableStateOf(prefs?.steadySpeed ?: true)
        private set
    var extraApps by mutableStateOf(prefs?.extraApps.orEmpty())
        private set

    fun updateFullText(value: Boolean) {
        fullText = value
        prefs?.edit { putBoolean(Config.KEY_FULL_TEXT, value) }
    }

    fun updateLimitLength(value: Boolean) {
        limitLength = value
        prefs?.edit { putBoolean(Config.KEY_LIMIT_LENGTH, value) }
    }

    fun updateMaxPortrait(value: Int) {
        maxPortrait = value
        prefs?.edit { putInt(Config.KEY_MAX_PORTRAIT, value) }
    }

    fun updateMaxLandscape(value: Int) {
        maxLandscape = value
        prefs?.edit { putInt(Config.KEY_MAX_LANDSCAPE, value) }
    }

    fun updateSteadySpeed(value: Boolean) {
        steadySpeed = value
        prefs?.edit { putBoolean(Config.KEY_STEADY_SPEED, value) }
    }

    fun setExtraApp(packageName: String, enabled: Boolean) {
        extraApps = if (enabled) extraApps + packageName else extraApps - packageName
        prefs?.edit { putStringSet(Config.KEY_EXTRA_APPS, HashSet(extraApps)) }
    }
}
