package com.r2vstudios.trump.data.local

import android.content.Context
import android.content.SharedPreferences
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.r2vstudios.trump.domain.model.MATCH_HISTORY_LIMIT
import com.r2vstudios.trump.domain.model.MatchHistoryEntry
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.domain.model.AvatarCatalog
import com.r2vstudios.trump.domain.model.BadgeDefinition
import com.r2vstudios.trump.domain.model.MatchState
import com.r2vstudios.trump.domain.model.PlayerStats
import com.r2vstudios.trump.domain.model.UserProfile
import com.r2vstudios.trump.notifications.AppNotification
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import java.io.IOException

private val Context.settingsDataStore by preferencesDataStore(name = "trump_settings")

@Serializable
enum class BackgroundMusicTrack {
    PIANO_AND_BASS,
    CLASSIC_LOUNGE
}

@Serializable
data class AppPreferences(
    val playerHandle: String = "Player",
    val playerHandleCustom: Boolean = false,
    val avatarIcon: String = "🦁",
    val useCustomAvatar: Boolean = false,
    val countryCode: String = "",
    val showCountryInOnline: Boolean = false,
    val tableTheme: String = "SATIN_OAK",
    val cardBackStyle: String = "EMERALD",
    val storeAppearanceUpdatedAtMs: Long = 0L,
    val appearanceMode: String = "LIGHT",
    val appearanceChosenByUser: Boolean = false,
    val musicEnabled: Boolean = false,
    val soundEnabled: Boolean = true,
    val commentaryEnabled: Boolean = false,
    val vibrateEnabled: Boolean = true,
    // Stored under its own key: an earlier build saved "oneTapPlay" as off without the player choosing it.
    @kotlinx.serialization.SerialName("playOnFirstTap")
    val oneTapPlay: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val friendInvitesEnabled: Boolean = true,
    val backgroundMusicTrack: BackgroundMusicTrack = BackgroundMusicTrack.PIANO_AND_BASS
)

@Serializable
data class AvatarSelection(val icon: String = "🦁", val useCustomAvatar: Boolean = false) {
    fun applyTo(preferences: AppPreferences): AppPreferences =
        preferences.copy(avatarIcon = icon, useCustomAvatar = useCustomAvatar)
}

class LocalStorage(context: Context) {

    val appContext: Context = context.applicationContext

    private val prefs: SharedPreferences =
        context.getSharedPreferences("trump_local_store", Context.MODE_PRIVATE)
    private val settingsDataStore: DataStore<Preferences> = context.settingsDataStore

    val json: Json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun getAvatarSelection(uid: String): AvatarSelection? =
        prefs.getString("avatar_selection_$uid", null)?.let {
            runCatching { json.decodeFromString<AvatarSelection>(it) }.getOrNull()
        }

    fun saveAvatarSelection(uid: String, selection: AvatarSelection) {
        prefs.edit().putString("avatar_selection_$uid", json.encodeToString(selection)).apply()
    }

    fun claimLegacyAvatarSelection(uid: String): AvatarSelection? {
        if (prefs.getBoolean("avatar_selection_migrated", false)) return null
        prefs.edit().putBoolean("avatar_selection_migrated", true).apply()
        val legacy = getAppPreferences()
        return AvatarSelection(legacy.avatarIcon, legacy.useCustomAvatar)
            .takeUnless { it == AvatarSelection() }
            ?.also { saveAvatarSelection(uid, it) }
    }

    fun clearAvatarSelection(uid: String) {
        prefs.edit().remove("avatar_selection_$uid").apply()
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
            .putString(KEY_HISTORY, json.encodeToString(entries.take(MATCH_HISTORY_LIMIT)))
            .apply()
    }

    fun getAvatarCatalog(): AvatarCatalog? =
        prefs.getString("avatar_catalog", null)?.let { raw ->
            runCatching { json.decodeFromString<AvatarCatalog>(raw) }.getOrNull()
        }

    fun saveAvatarCatalog(catalog: AvatarCatalog) {
        prefs.edit().putString("avatar_catalog", json.encodeToString(catalog)).apply()
    }

    fun getFetchedStoreItems(): List<CoinShopItem>? {
        val raw = prefs.getString(KEY_FETCHED_STORE_ITEMS, null) ?: return null
        return runCatching { json.decodeFromString<List<CoinShopItem>>(raw) }.getOrNull()
    }

    fun saveFetchedStoreItems(items: List<CoinShopItem>) {
        prefs.edit()
            .putString(KEY_FETCHED_STORE_ITEMS, json.encodeToString(items))
            .putLong(KEY_FETCHED_STORE_ITEMS_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun getFetchedStoreItemsAtMs(): Long = prefs.getLong(KEY_FETCHED_STORE_ITEMS_AT_MS, 0L)

    fun getFetchedBadges(): List<BadgeDefinition>? {
        val raw = prefs.getString(KEY_FETCHED_BADGES, null) ?: return null
        return runCatching { json.decodeFromString<List<BadgeDefinition>>(raw) }.getOrNull()
    }

    fun saveFetchedBadges(badges: List<BadgeDefinition>) {
        prefs.edit()
            .putString(KEY_FETCHED_BADGES, json.encodeToString(badges))
            .putLong(KEY_FETCHED_BADGES_AT_MS, System.currentTimeMillis())
            .apply()
    }

    fun getFetchedBadgesAtMs(): Long = prefs.getLong(KEY_FETCHED_BADGES_AT_MS, 0L)

    fun getAppPreferences(): AppPreferences {
        val raw = prefs.getString(KEY_APP_PREFS, null) ?: return AppPreferences()
        val decoded = runCatching { decodeAppPreferences(raw) }.getOrDefault(AppPreferences())
        return decoded.withAppearanceDefault().withGenericHandleDefault()
    }

    fun observeAppPreferences(): Flow<AppPreferences> = settingsDataStore.data
        .catch { error ->
            if (error is IOException) emit(androidx.datastore.preferences.core.emptyPreferences()) else throw error
        }
        .map { values ->
            values[APP_PREFERENCES_KEY]?.let { raw ->
                runCatching { decodeAppPreferences(raw).withAppearanceDefault() }.getOrDefault(getAppPreferences())
            } ?: getAppPreferences()
        }

    suspend fun migrateAppPreferencesToDataStore() {
        val currentData = settingsDataStore.data.first()
        val storedRaw = currentData[APP_PREFERENCES_KEY]
        val storedPreferences = storedRaw?.let { raw ->
            runCatching { decodeAppPreferences(raw).withAppearanceDefault() }.getOrDefault(getAppPreferences())
        } ?: getAppPreferences()
        val normalizedPreferences = storedPreferences.withGenericHandleDefault()
        val normalizedRaw = json.encodeToString(normalizedPreferences)
        if (storedRaw != normalizedRaw) {
            settingsDataStore.edit { values ->
                values[APP_PREFERENCES_KEY] = normalizedRaw
            }
            prefs.edit().putString(KEY_APP_PREFS, normalizedRaw).apply()
        }
    }

    suspend fun saveAppPreferences(appPrefs: AppPreferences) {
        val encoded = json.encodeToString(appPrefs)
        settingsDataStore.edit { it[APP_PREFERENCES_KEY] = encoded }
        // Keep legacy readers used by notification receivers in sync during the migration.
        prefs.edit().putString(KEY_APP_PREFS, encoded).apply()
    }

    private fun AppPreferences.withAppearanceDefault(): AppPreferences = when {
        !appearanceChosenByUser -> copy(appearanceMode = "LIGHT")
        appearanceMode !in setOf("LIGHT", "DARK", "SYSTEM") -> copy(appearanceMode = "LIGHT")
        else -> this
    }

    suspend fun resetForSignOut() {
        prefs.edit().clear().putBoolean(KEY_STATS_ROOM_MIGRATED, true).apply()
        settingsDataStore.edit { it.clear() }
    }

    fun hasCompletedFirstPlayFlow(): Boolean = prefs.getBoolean(KEY_FIRST_PLAY_COMPLETED, false)

    fun markFirstPlayFlowCompleted() {
        prefs.edit().putBoolean(KEY_FIRST_PLAY_COMPLETED, true).apply()
    }

    fun hasMigratedStatsToRoom(): Boolean = prefs.getBoolean(KEY_STATS_ROOM_MIGRATED, false)

    fun markStatsMigratedToRoom() {
        prefs.edit().putBoolean(KEY_STATS_ROOM_MIGRATED, true).apply()
    }

    fun getActiveOnlineRoomCode(): String? = prefs.getString("active_online_room", null)

    fun saveActiveOnlineRoomCode(roomCode: String?) {
        prefs.edit().putString("active_online_room", roomCode).apply()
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

    fun getNotifications(): List<AppNotification> {
        val raw = prefs.getString(KEY_NOTIFICATIONS, null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<AppNotification>>(raw) }
            .getOrDefault(emptyList())
    }

    fun saveNotifications(items: List<AppNotification>) {
        prefs.edit()
            .putString(KEY_NOTIFICATIONS, json.encodeToString(items.take(50)))
            .apply()
    }

    fun hasSeededWelcomeNotification(): Boolean =
        prefs.getBoolean(KEY_NOTIFICATIONS_SEEDED, false)

    fun markWelcomeNotificationSeeded() {
        prefs.edit().putBoolean(KEY_NOTIFICATIONS_SEEDED, true).apply()
    }

    fun getLastInviteSeenMs(sender: String): Long = prefs.getLong("invite_seen_$sender", 0L)

    fun markInviteSeen(sender: String, untilMs: Long) {
        prefs.edit().putLong("invite_seen_$sender", untilMs).apply()
    }

    fun getLastReminderShownMs(): Long =
        prefs.getLong(KEY_LAST_REMINDER_SHOWN_MS, 0L)

    fun markReminderShownNow(nowMs: Long = System.currentTimeMillis()) {
        prefs.edit().putLong(KEY_LAST_REMINDER_SHOWN_MS, nowMs).apply()
    }

    fun hasPromptedNotificationPermission(): Boolean =
        prefs.getBoolean(KEY_PROMPTED_NOTIF_PERMISSION, false)

    fun markPromptedNotificationPermission() {
        prefs.edit().putBoolean(KEY_PROMPTED_NOTIF_PERMISSION, true).apply()
    }

    fun shouldShowGuestSavePrompt(completedMatches: Int): Boolean =
        completedMatches >= prefs.getInt(KEY_NEXT_GUEST_SAVE_PROMPT_MATCH, 1)

    fun deferGuestSavePrompt(completedMatches: Int) {
        prefs.edit()
            .putInt(KEY_NEXT_GUEST_SAVE_PROMPT_MATCH, completedMatches + GUEST_SAVE_PROMPT_MATCH_INTERVAL)
            .apply()
    }

    private fun decodeAppPreferences(raw: String): AppPreferences {
        val decoded = json.decodeFromString<AppPreferences>(raw)
        val hasCustomHandleFlag = raw.contains("\"playerHandleCustom\"")
        val migratedCustomFlag = if (!hasCustomHandleFlag && !decoded.playerHandle.equals("tharanit99", ignoreCase = true)) {
            decoded.copy(playerHandleCustom = true)
        } else {
            decoded
        }
        return migratedCustomFlag.withGenericHandleDefault()
    }

    private companion object {
        val APP_PREFERENCES_KEY = stringPreferencesKey("app_preferences")
        const val KEY_PROFILE = "current_profile"
        const val KEY_STATS_PREFIX = "stats_"
        const val KEY_HISTORY = "match_history"
        const val KEY_FETCHED_STORE_ITEMS = "fetched_store_items"
        const val KEY_FETCHED_STORE_ITEMS_AT_MS = "fetched_store_items_at_ms"
        const val KEY_FETCHED_BADGES = "fetched_badges"
        const val KEY_FETCHED_BADGES_AT_MS = "fetched_badges_at_ms"
        const val KEY_APP_PREFS = "app_preferences"
        const val KEY_FIRST_PLAY_COMPLETED = "first_play_flow_completed"
        const val KEY_STATS_ROOM_MIGRATED = "stats_room_migrated"
        const val KEY_ACTIVE_LOCAL_MATCH = "active_local_match"
        const val KEY_NOTIFICATIONS = "notifications_inbox"
        const val KEY_NOTIFICATIONS_SEEDED = "notifications_seeded"
        const val KEY_LAST_REMINDER_SHOWN_MS = "last_reminder_shown_ms"
        const val KEY_PROMPTED_NOTIF_PERMISSION = "prompted_notif_permission"
        const val KEY_NEXT_GUEST_SAVE_PROMPT_MATCH = "next_guest_save_prompt_match"
        const val GUEST_SAVE_PROMPT_MATCH_INTERVAL = 3
    }
}

internal fun AppPreferences.activePlayerHandle(user: UserProfile?): String =
    formatPlayerDisplayName(
        playerHandle.takeIf { playerHandleCustom && it.isNotBlank() && !it.equals("Player", ignoreCase = true) }
            ?: user?.takeIf { !it.isGuest }?.displayName?.takeIf { it.isNotBlank() && !it.equals("Player", ignoreCase = true) }
            ?: playerHandle.takeIf { it.isNotBlank() && !it.equals("Player", ignoreCase = true) }
            ?: user?.displayName?.takeIf { it.isNotBlank() && !it.equals("Player", ignoreCase = true) }
            ?: playerHandle.ifBlank { "Player" }
    )

internal fun formatPlayerDisplayName(name: String): String = name
    .trim()
    .replace(Regex("(?<=[a-z])(?=[A-Z])"), " ")
    .replace(Regex("\\s+"), " ")
    .trim()

private fun AppPreferences.withGenericHandleDefault(): AppPreferences =
    if (!playerHandleCustom && playerHandle.equals("tharanit99", ignoreCase = true)) {
        copy(playerHandle = "Player")
    } else {
        this
    }
