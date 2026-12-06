package com.rajtharangopal.trump.data.firebase

import android.content.Context
import com.google.firebase.remoteconfig.FirebaseRemoteConfig
import com.google.firebase.remoteconfig.remoteConfigSettings
import com.rajtharangopal.trump.BuildConfig
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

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
    const val MIN_SUPPORTED_VERSION_CODE = "min_supported_version_code"
    const val LATEST_VERSION_CODE = "latest_version_code"
    const val LATEST_VERSION_NAME = "latest_version_name"
    const val UPDATE_TITLE = "update_title"
    const val FORCE_UPDATE_MESSAGE = "force_update_message"
    const val OPTIONAL_UPDATE_MESSAGE = "optional_update_message"
    const val UPDATE_STORE_URL = "update_store_url"
}

/**
 * Dynamic Firebase Remote Config manager handling force/optional app updates
 * and general feature flags for future use.
 */
class RemoteConfigManager(private val context: Context) {

    private val defaults: Map<String, Any> = mapOf(
        RemoteConfigKeys.MIN_SUPPORTED_VERSION_CODE to 1L,
        RemoteConfigKeys.LATEST_VERSION_CODE to 1L,
        RemoteConfigKeys.LATEST_VERSION_NAME to BuildConfig.VERSION_NAME,
        RemoteConfigKeys.UPDATE_TITLE to "Update Available",
        RemoteConfigKeys.FORCE_UPDATE_MESSAGE to "A required update is available to continue playing Trump online.",
        RemoteConfigKeys.OPTIONAL_UPDATE_MESSAGE to "A newer version of Trump is available with new improvements.",
        RemoteConfigKeys.UPDATE_STORE_URL to DEFAULT_STORE_URL
    )

    private val _updateStatus = MutableStateFlow<AppUpdateStatus>(AppUpdateStatus.None)
    val updateStatus: StateFlow<AppUpdateStatus> = _updateStatus.asStateFlow()

    private val _configVersionTick = MutableStateFlow(0L)
    val configVersionTick: StateFlow<Long> = _configVersionTick.asStateFlow()

    private var dismissedOptionalVersionCode: Long? = null

    private fun remoteConfigOrNull(): FirebaseRemoteConfig? {
        if (!FirebaseAvailability.isConfigured(context)) return null
        return runCatching { FirebaseRemoteConfig.getInstance() }.getOrNull()
    }

    suspend fun initializeAndFetch() {
        val rc = remoteConfigOrNull() ?: return
        runCatching {
            val settings = remoteConfigSettings {
                minimumFetchIntervalInSeconds = if (BuildConfig.DEBUG) 60L else 3600L
            }
            rc.setConfigSettingsAsync(settings).await()
            rc.setDefaultsAsync(defaults).await()
            rc.fetchAndActivate().await()
        }
        _configVersionTick.value = System.currentTimeMillis()
        recomputeUpdateStatus()
    }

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
        return runCatching { rc.getBoolean(key) }.getOrNull()
            ?: (defaults[key] as? Boolean)
            ?: fallback
    }

    fun getDouble(key: String, fallback: Double = 0.0): Double {
        val rc = remoteConfigOrNull() ?: return (defaults[key] as? Double) ?: fallback
        return runCatching { rc.getDouble(key) }.getOrNull()
            ?: (defaults[key] as? Double)
            ?: fallback
    }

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
        const val DEFAULT_STORE_URL = "https://play.google.com/store/apps/details?id=com.rajtharangopal.trump"
    }
}
