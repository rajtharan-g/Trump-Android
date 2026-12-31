package com.r2vstudios.trump.data.firebase

import android.content.Context
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.r2vstudios.trump.BuildConfig
import com.r2vstudios.trump.domain.model.MATCH_HISTORY_LIMIT
import com.r2vstudios.trump.domain.model.DailyQuestConfig
import com.r2vstudios.trump.domain.model.DailyQuestGoal
import com.r2vstudios.trump.domain.model.DailyQuestLoadState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

sealed interface AppUpdateStatus {
    data object None : AppUpdateStatus

    data class OptionalUpdate(
        val latestVersionCode: Long,
        val latestVersionName: String,
        val title: String,
        val message: String,
        val storeUrl: String
    ) : AppUpdateStatus

    data class ForceUpdate(
        val minVersionCode: Long,
        val latestVersionName: String,
        val title: String,
        val message: String,
        val storeUrl: String
    ) : AppUpdateStatus
}

object RemoteConfigKeys {
    const val MATCH_HISTORY_DISPLAY_LIMIT = "match_history_display_limit"
    const val LEADERBOARD_QUERY_LIMIT = "leaderboard_query_limit"
    const val LEADERBOARD_CACHE_SECONDS = "leaderboard_cache_seconds"
    const val QUICK_MATCH_WAIT_MIN_MS = "quick_match_wait_min_ms"
    const val QUICK_MATCH_WAIT_MAX_MS = "quick_match_wait_max_ms"
    const val BOT_BID_DELAY_MIN_MS = "bot_bid_delay_min_ms"
    const val BOT_BID_DELAY_MAX_MS = "bot_bid_delay_max_ms"
    const val BOT_PLAY_DELAY_MIN_MS = "bot_play_delay_min_ms"
    const val BOT_PLAY_DELAY_MAX_MS = "bot_play_delay_max_ms"
    const val ONLINE_TABLE_LOAD_TIMEOUT_MS = "online_table_load_timeout_ms"
    const val ONLINE_MATCH_START_TIMEOUT_MS = "online_match_start_timeout_ms"
    const val BACKGROUND_REMINDERS_ENABLED = "background_reminders_enabled"
    const val PENDING_MATCH_REMINDER_HOURS = "pending_match_reminder_hours"
    const val DAILY_STREAK_REMINDER_HOURS = "daily_streak_reminder_hours"
    const val REMINDER_COOLDOWN_HOURS = "reminder_cooldown_hours"
    const val GOOGLE_SIGN_IN_ENABLED = "google_sign_in_enabled"
    const val PLAY_GAMES_SIGN_IN_ENABLED = "play_games_sign_in_enabled"
    const val FIRST_ROUND_SPOTLIGHT_ENABLED = "first_round_spotlight_enabled"
    const val MIN_SUPPORTED_VERSION_CODE = "min_supported_version_code"
    const val LATEST_VERSION_CODE = "latest_version_code"
    const val LATEST_VERSION_NAME = "latest_version_name"
    const val UPDATE_TITLE = "update_title"
    const val FORCE_UPDATE_MESSAGE = "force_update_message"
    const val OPTIONAL_UPDATE_MESSAGE = "optional_update_message"
    const val UPDATE_STORE_URL = "update_store_url"
    const val DAILY_QUEST_CONFIG = "daily_quest_config"
}

/**
 * Dynamic Firebase Remote Config manager handling force/optional app updates
 * and general feature flags for future use.
 */
class RemoteConfigManager(private val context: Context) {

    private val defaultDailyQuest = DailyQuestConfig(
        id = "daily_exact_bid",
        title = "Land an exact bid",
        description = "Make an exact bid in a completed match",
        rewardCoins = 10,
        goal = DailyQuestGoal.EXACT_BID
    )

    private val defaults: Map<String, Any> = mapOf(
        RemoteConfigKeys.MATCH_HISTORY_DISPLAY_LIMIT to MATCH_HISTORY_LIMIT.toLong(),
        RemoteConfigKeys.LEADERBOARD_QUERY_LIMIT to 100L,
        RemoteConfigKeys.LEADERBOARD_CACHE_SECONDS to 60L,
        RemoteConfigKeys.QUICK_MATCH_WAIT_MIN_MS to 8000L,
        RemoteConfigKeys.QUICK_MATCH_WAIT_MAX_MS to 12000L,
        RemoteConfigKeys.BOT_BID_DELAY_MIN_MS to 800L,
        RemoteConfigKeys.BOT_BID_DELAY_MAX_MS to 1_700L,
        RemoteConfigKeys.BOT_PLAY_DELAY_MIN_MS to 600L,
        RemoteConfigKeys.BOT_PLAY_DELAY_MAX_MS to 2_000L,
        RemoteConfigKeys.ONLINE_TABLE_LOAD_TIMEOUT_MS to 15_000L,
        RemoteConfigKeys.ONLINE_MATCH_START_TIMEOUT_MS to 10_000L,
        RemoteConfigKeys.BACKGROUND_REMINDERS_ENABLED to true,
        RemoteConfigKeys.PENDING_MATCH_REMINDER_HOURS to 6L,
        RemoteConfigKeys.DAILY_STREAK_REMINDER_HOURS to 22L,
        RemoteConfigKeys.REMINDER_COOLDOWN_HOURS to 48L,
        RemoteConfigKeys.GOOGLE_SIGN_IN_ENABLED to true,
        RemoteConfigKeys.PLAY_GAMES_SIGN_IN_ENABLED to false,
        RemoteConfigKeys.FIRST_ROUND_SPOTLIGHT_ENABLED to true,
        RemoteConfigKeys.MIN_SUPPORTED_VERSION_CODE to 1L,
        RemoteConfigKeys.LATEST_VERSION_CODE to 1L,
        RemoteConfigKeys.LATEST_VERSION_NAME to BuildConfig.VERSION_NAME,
        RemoteConfigKeys.UPDATE_TITLE to "Update Available",
        RemoteConfigKeys.FORCE_UPDATE_MESSAGE to "A required update is available to continue playing Trump online.",
        RemoteConfigKeys.OPTIONAL_UPDATE_MESSAGE to "A newer version of Trump is available with new improvements.",
        RemoteConfigKeys.UPDATE_STORE_URL to DEFAULT_STORE_URL,
        RemoteConfigKeys.DAILY_QUEST_CONFIG to """{"enabled":true,"id":"daily_exact_bid","goal":"EXACT_BID","title":"Land an exact bid","description":"Make an exact bid in a completed match","rewardCoins":10}"""
    )

    private val _updateStatus = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.None)
    val updateStatus: StateFlow<AppUpdateStatus> = _updateStatus.asStateFlow()

    private val _configVersionTick = MutableStateFlow(0L)
    val configVersionTick: StateFlow<Long> = _configVersionTick.asStateFlow()

    private val _dailyQuestState = MutableStateFlow<DailyQuestLoadState>(DailyQuestLoadState.Loading)
    val dailyQuestState: StateFlow<DailyQuestLoadState> = _dailyQuestState.asStateFlow()

    private var dismissedOptionalVersionCode: Long? = null

    private fun remoteConfigOrNull(): FirebaseRemoteConfig? {
        if (!FirebaseAvailability.isConfigured(context)) return null
        return runCatching { FirebaseRemoteConfig.getInstance() }.getOrNull()
    }

    suspend fun initializeAndFetch() {
        _dailyQuestState.value = DailyQuestLoadState.Loading
        val rc = remoteConfigOrNull()
        if (rc == null) {
            _dailyQuestState.value = DailyQuestLoadState.Available(defaultDailyQuest)
            _configVersionTick.value = System.currentTimeMillis()
            return
        }
        runCatching {
            val settings = remoteConfigSettings {
                minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 60L else 3600L
            }
            rc.setConfigSettingsAsync(settings).await()
            rc.setDefaultsAsync(defaults).await()
            rc.fetchAndActivate().await()
        }.onFailure { AppErrorHandler.reportUnexpected(context, "fetch_remote_config", it) }
        _dailyQuestState.value = readDailyQuestConfig(rc)
            ?.let { DailyQuestLoadState.Available(it) }
            ?: DailyQuestLoadState.Unavailable
        _configVersionTick.value = System.currentTimeMillis()
        recomputeUpdateStatus()
    }

    private fun readDailyQuestConfig(rc: FirebaseRemoteConfig): DailyQuestConfig? = runCatching {
        val value = rc.getValue(RemoteConfigKeys.DAILY_QUEST_CONFIG)
        // A Firebase-published value can replace the bundled starter quest.
        // The bundled quest remains available for first deploy and offline testing.
        if (value.source == FirebaseRemoteConfig.VALUE_SOURCE_STATIC) return defaultDailyQuest
        val json = JSONObject(value.asString())
        if (!json.optBoolean("enabled", false)) return null
        val id = json.optString("id").trim().takeIf { it.matches(Regex("[a-z0-9_]{3,64}")) } ?: return null
        val title = json.optString("title").trim().takeIf { it.length in 1..60 } ?: return null
        val description = json.optString("description").trim().takeIf { it.length in 1..160 } ?: return null
        val rewardCoins = json.optInt("rewardCoins", 0).takeIf { it in 1..100 } ?: return null
        val goal = runCatching { DailyQuestGoal.valueOf(json.optString("goal").trim().uppercase()) }.getOrNull()
            ?: return null
        DailyQuestConfig(id, title, description, rewardCoins, goal)
    }.getOrNull()

    fun dismissOptionalUpdate(versionCode: Long) {
        dismissedOptionalVersionCode = versionCode
        if (_updateStatus.value is AppUpdateStatus.OptionalUpdate) {
            _updateStatus.value = AppUpdateStatus.None
        }
    }

    fun getString(key: String, fallback: String = ""): String {
        val rc = remoteConfigOrNull() ?: return (defaults[key] as? String) ?: fallback
        return runCatching { rc.getString(key) }.getOrNull()
            ?.takeIf { it.isNotEmpty() }
            ?: (defaults[key] as? String)
            ?: fallback
    }

    fun getLong(key: String, fallback: Long = 0L): Long {
        val rc = remoteConfigOrNull() ?: return (defaults[key] as? Long) ?: fallback
        return runCatching { rc.getLong(key) }.getOrNull()
            ?: (defaults[key] as? Long)
            ?: fallback
    }

    fun getBoolean(key: String, fallback: Boolean = false): Boolean {
        val rc = remoteConfigOrNull() ?: return (defaults[key] as? Boolean) ?: fallback
        return runCatching {
            if (rc.getValue(key).source == FirebaseRemoteConfig.VALUE_SOURCE_STATIC) null
            else rc.getBoolean(key)
        }.getOrNull()
            ?: (defaults[key] as? Boolean)
            ?: fallback
    }

    fun getDouble(key: String, fallback: Double = 0.0): Double {
        val rc = remoteConfigOrNull() ?: return (defaults[key] as? Double) ?: fallback
        return runCatching { rc.getDouble(key) }.getOrNull()
            ?: (defaults[key] as? Double)
            ?: fallback
    }

    val matchHistoryDisplayLimit: Int
        get() = getLong(RemoteConfigKeys.MATCH_HISTORY_DISPLAY_LIMIT, MATCH_HISTORY_LIMIT.toLong())
            .takeIf { it > 0L }
            ?.coerceIn(10L, MATCH_HISTORY_LIMIT.toLong())
            ?.toInt() ?: MATCH_HISTORY_LIMIT

    val leaderboardQueryLimit: Int
        get() = getLong(RemoteConfigKeys.LEADERBOARD_QUERY_LIMIT, 100L)
            .takeIf { it > 0L }?.coerceIn(20L, 200L)?.toInt() ?: 100

    val leaderboardCacheMs: Long
        get() = (getLong(RemoteConfigKeys.LEADERBOARD_CACHE_SECONDS, 60L)
            .takeIf { it > 0L }?.coerceIn(15L, 600L) ?: 60L) * 1000L

    val quickMatchWaitRangeMs: LongRange
        get() {
            val min = getLong(RemoteConfigKeys.QUICK_MATCH_WAIT_MIN_MS, 8000L)
                .takeIf { it > 0L }?.coerceIn(8000L, 10_000L) ?: 8000L
            val max = getLong(RemoteConfigKeys.QUICK_MATCH_WAIT_MAX_MS, 12000L)
                .takeIf { it > 0L }?.coerceIn(min, 15_000L) ?: maxOf(min, 12000L)
            return min..max
        }

    val botBidDelayRangeMs: LongRange
        get() = botDelayRange(RemoteConfigKeys.BOT_BID_DELAY_MIN_MS, RemoteConfigKeys.BOT_BID_DELAY_MAX_MS)

    val botPlayDelayRangeMs: LongRange
        get() = botDelayRange(RemoteConfigKeys.BOT_PLAY_DELAY_MIN_MS, RemoteConfigKeys.BOT_PLAY_DELAY_MAX_MS)

    private fun botDelayRange(minKey: String, maxKey: String): LongRange {
        val min = positiveTimingMs(minKey).coerceIn(200L, 3_000L)
        val max = positiveTimingMs(maxKey).coerceIn(min, 5_000L)
        return min..max
    }

    val onlineTableLoadTimeoutMs: Long
        get() = positiveTimingMs(RemoteConfigKeys.ONLINE_TABLE_LOAD_TIMEOUT_MS).coerceIn(5_000L, 60_000L)

    val onlineMatchStartTimeoutMs: Long
        get() = positiveTimingMs(RemoteConfigKeys.ONLINE_MATCH_START_TIMEOUT_MS).coerceIn(5_000L, 60_000L)

    private fun positiveTimingMs(key: String): Long {
        val fallback = defaults.getValue(key) as Long
        return getLong(key, fallback).takeIf { it > 0L } ?: fallback
    }

    val backgroundRemindersEnabled: Boolean
        get() = getBoolean(RemoteConfigKeys.BACKGROUND_REMINDERS_ENABLED, true)

    val googleSignInEnabled: Boolean
        get() = getBoolean(RemoteConfigKeys.GOOGLE_SIGN_IN_ENABLED, true)

    val playGamesSignInEnabled: Boolean
        get() = getBoolean(RemoteConfigKeys.PLAY_GAMES_SIGN_IN_ENABLED, false)

    val firstRoundSpotlightEnabled: Boolean
        get() = getBoolean(RemoteConfigKeys.FIRST_ROUND_SPOTLIGHT_ENABLED, true)

    val pendingMatchReminderDelayMs: Long
        get() = reminderHours(RemoteConfigKeys.PENDING_MATCH_REMINDER_HOURS, 6L, 1L, 48L)

    val dailyStreakReminderDelayMs: Long
        get() = reminderHours(RemoteConfigKeys.DAILY_STREAK_REMINDER_HOURS, 22L, 1L, 72L)

    val reminderCooldownMs: Long
        get() = reminderHours(RemoteConfigKeys.REMINDER_COOLDOWN_HOURS, 48L, 12L, 168L)

    private fun reminderHours(key: String, defaultHours: Long, minHours: Long, maxHours: Long): Long =
        getLong(key, defaultHours).takeIf { it > 0L }
            ?.coerceIn(minHours, maxHours)
            ?.times(60L * 60L * 1000L)
            ?: defaultHours * 60L * 60L * 1000L

    private fun recomputeUpdateStatus() {
        val currentVersionCode = BuildConfig.VERSION_CODE.toLong()
        val minSupported = getLong(RemoteConfigKeys.MIN_SUPPORTED_VERSION_CODE, 1L)
        val latestCode = getLong(RemoteConfigKeys.LATEST_VERSION_CODE, currentVersionCode)
        val latestName = getString(RemoteConfigKeys.LATEST_VERSION_NAME, BuildConfig.VERSION_NAME)
        val title = getString(RemoteConfigKeys.UPDATE_TITLE, "Update Available")
        val storeUrl = getString(RemoteConfigKeys.UPDATE_STORE_URL, DEFAULT_STORE_URL)

        _updateStatus.value = when {
            currentVersionCode < minSupported -> AppUpdateStatus.ForceUpdate(
                minVersionCode = minSupported,
                latestVersionName = latestName,
                title = title,
                message = getString(
                    RemoteConfigKeys.FORCE_UPDATE_MESSAGE,
                    "A required update is available to continue playing Trump online."
                ),
                storeUrl = storeUrl
            )

            currentVersionCode < latestCode && dismissedOptionalVersionCode != latestCode -> AppUpdateStatus.OptionalUpdate(
                latestVersionCode = latestCode,
                latestVersionName = latestName,
                title = title,
                message = getString(
                    RemoteConfigKeys.OPTIONAL_UPDATE_MESSAGE,
                    "A newer version of Trump is available with new improvements."
                ),
                storeUrl = storeUrl
            )

            else -> AppUpdateStatus.None
        }
    }

    private companion object {
        const val DEFAULT_STORE_URL = "https://play.google.com/store/apps/details?id=com.r2vstudios.trump"
    }
}
