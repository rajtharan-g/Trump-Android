package com.r2vstudios.trump.data.firebase

import android.content.Context
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.domain.model.AvatarCatalog
import com.r2vstudios.trump.domain.model.ProfileCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

class FirebaseAvatarCatalogRepository(
    private val context: Context,
    private val storage: LocalStorage
) {
    private val mutex = Mutex()
    private val _catalog = MutableStateFlow(storage.getAvatarCatalog() ?: ProfileCatalog.defaultAvatars)
    val catalog = _catalog.asStateFlow()

    suspend fun refresh() {
        runCatching { fetchCurrent() }.onFailure {
            if (it is kotlinx.coroutines.CancellationException) throw it
            AppErrorHandler.reportUnexpected(context, "load_avatar_catalog", it)
        }
    }

    suspend fun fetchCurrent(): AvatarCatalog? = mutex.withLock {
        if (!FirebaseAvailability.isConfigured(context)) {
            return@withLock null
        }
        val doc = FirebaseFirestore.getInstance().collection("avatarCatalog").document("current")
            .get(Source.SERVER).await()
        // Before rollout the bundled catalog keeps existing shop listings valid.
        if (!doc.exists()) {
            // Cached definitions remain available to the picker, but cannot authorize a purchase.
            return@withLock if (storage.getAvatarCatalog() == null) ProfileCatalog.defaultAvatars else null
        }
        check(doc.getLong("schemaVersion") == 1L) { "Unsupported avatar catalog schema" }
        val payload = requireNotNull(doc.getString("catalogJson"))
        check(payload.length <= 100_000) { "Avatar catalog is too large" }
        val parsed = Json.decodeFromString<AvatarCatalog>(payload)
        require(parsed.avatars.size in 1..100 && parsed.avatars.any { it.starter })
        require(parsed.avatars.distinctBy { it.icon }.size == parsed.avatars.size)
        require(parsed.avatars.all { avatar ->
            avatar.icon.isNotBlank() && avatar.icon.length <= 24 &&
                avatar.icon.none { it == '/' || it.isWhitespace() || it.isISOControl() } &&
                avatar.name.isNotBlank() && avatar.name.length <= 60 &&
                avatar.rarity.isNotBlank() && avatar.rarity.length <= 30 &&
                (avatar.minimumLevel == null || avatar.minimumLevel in 2..10_000) &&
                (avatar.minimumWinStreak == null || avatar.minimumWinStreak in 2..1000) &&
                listOf(avatar.starter, avatar.minimumLevel != null, avatar.minimumWinStreak != null, avatar.googleReward)
                    .count { it } <= 1
        })
        storage.saveAvatarCatalog(parsed)
        _catalog.value = parsed
        parsed
    }
}
