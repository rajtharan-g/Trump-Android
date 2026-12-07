package com.r2vstudios.trump.data.local

import android.content.Context
import android.content.SharedPreferences
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.UserProfile
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class AppPreferences(
    val avatarIcon: String = "🦁",
    val useCustomAvatar: Boolean = false,
    val countryCode: String = "",
    val showCountryInOnline: Boolean = false,
    val tableTheme: String = "SATIN_OAK",
    val cardBackStyle: String = "CLASSIC",
    val appearanceMode: String = "LIGHT",
    val appearanceChosenByUser: Boolean = false,
    val musicEnabled: Boolean = false,
    val soundEnabled: Boolean = true,
    val vibrateEnabled: Boolean = true
)

class LocalStorage(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("trump_local_store", Context.MODE_PRIVATE)

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getCurrentProfile(): UserProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return runCatching { json.decodeFromString<UserProfile>(raw) }.getOrNull()
    }

    fun saveCurrentProfile(profile: UserProfile?) {
        prefs.edit().apply {
            if (profile == null) {
                remove(KEY_PROFILE)
            } else {
                putString(KEY_PROFILE, json.encodeToString(profile))
            }
        }.apply()
    }

    fun getPlayerStats(uid: String): PlayerStats? {
        val raw = prefs.getString("$KEY_STATS_PREFIX$uid", null) ?: return null
        return runCatching { json.decodeFromString<PlayerStats>(raw) }.getOrNull()
    }

    fun savePlayerStats(stats: PlayerStats) {
        prefs.edit()
            .putString("$KEY_STATS_PREFIX${stats.uid}", json.encodeToString(stats))
            .apply()
    }

    fun clearPlayerStats(uid: String) {
        prefs.edit().remove("$KEY_STATS_PREFIX$uid").apply()
    }

    fun clearMatchHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    fun getAllLocalStats(): List<PlayerStats> {
        return prefs.all.entries
            .filter { it.key.startsWith(KEY_STATS_PREFIX) }
            .mapNotNull { (_, value) ->
                (value as? String)?.let { raw ->
                    runCatching { json.decodeFromString<PlayerStats>(raw) }.getOrNull()
                }
            }
    }

    fun getMatchHistory(): List<MatchHistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<MatchHistoryEntry>>(raw) }
            .getOrDefault(emptyList())
    }

    fun saveMatchHistory(entries: List<MatchHistoryEntry>) {
        prefs.edit()
            .putString(KEY_HISTORY, json.encodeToString(entries.take(50)))
            .apply()
    }

    fun getAppPreferences(): AppPreferences {
        val raw = prefs.getString(KEY_APP_PREFS, null) ?: return AppPreferences()
        val decoded = runCatching { json.decodeFromString<AppPreferences>(raw) }.getOrDefault(AppPreferences())
        // Migrate old implicit SYSTEM default (from before LIGHT was default) once to LIGHT
        return if (!decoded.appearanceChosenByUser && decoded.appearanceMode == "SYSTEM") {
            decoded.copy(appearanceMode = "LIGHT")
        } else {
            decoded
        }
    }

    fun saveAppPreferences(appPrefs: AppPreferences) {
        prefs.edit()
            .putString(KEY_APP_PREFS, json.encodeToString(appPrefs))
            .apply()
    }

    fun getPendingLocalMatch(): MatchState? {
        val raw = prefs.getString(KEY_ACTIVE_LOCAL_MATCH, null) ?: return null
        return runCatching { json.decodeFromString<MatchState>(raw) }.getOrNull()
    }

    fun savePendingLocalMatch(state: MatchState?) {
        prefs.edit().apply {
            if (state == null) {
                remove(KEY_ACTIVE_LOCAL_MATCH)
            } else {
                putString(KEY_ACTIVE_LOCAL_MATCH, json.encodeToString(state))
            }
        }.apply()
    }

    private companion object {
        const val KEY_PROFILE = "current_profile"
        const val KEY_STATS_PREFIX = "stats_"
        const val KEY_HISTORY = "match_history"
        const val KEY_APP_PREFS = "app_preferences"
        const val KEY_ACTIVE_LOCAL_MATCH = "active_local_match"
    }
}
