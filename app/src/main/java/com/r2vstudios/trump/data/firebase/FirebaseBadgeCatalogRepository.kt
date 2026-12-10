package com.r2vstudios.trump.data.firebase

import android.content.Context
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.domain.model.BadgeCatalogState
import com.r2vstudios.trump.domain.model.BadgeDefinition
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/** Firestore owns badge definitions; the device keeps only the last fetched catalog. */
class FirebaseBadgeCatalogRepository(
    private val context: Context,
    private val storage: LocalStorage
) {
    private val refreshMutex = Mutex()
    private val cachedBadges = storage.getFetchedBadges()?.filter {
        it.metric in METRICS && it.artworkKey in ARTWORK_KEYS && it.goal in 1..1_000_000
    }
    private val _state = MutableStateFlow(
        BadgeCatalogState(badges = cachedBadges.orEmpty(), hasSnapshot = cachedBadges != null)
    )
    val state: StateFlow<BadgeCatalogState> = _state.asStateFlow()

    suspend fun refresh(force: Boolean = false): Unit = refreshMutex.withLock {
        if (!force && _state.value.hasSnapshot &&
            _state.value.badges.all { it.detailDescription.isNotBlank() && it.tableTip.isNotBlank() && it.rewardAmount > 0 } &&
            System.currentTimeMillis() - storage.getFetchedBadgesAtMs() < CACHE_MS) return@withLock
        if (!FirebaseAvailability.isConfigured(context)) {
            _state.value = _state.value.copy(error = "Connect to load badges.", isLoading = false)
            return@withLock
        }
        _state.value = _state.value.copy(isLoading = true, error = null)
        runCatching {
            FirebaseFirestore.getInstance().collection("badges")
                .get(Source.SERVER).await().documents
                .mapNotNull { it.toBadgeDefinition() }
                .sortedWith(compareBy<BadgeDefinition> { it.sortOrder }.thenBy { it.id })
        }.onSuccess { badges ->
            storage.saveFetchedBadges(badges)
            _state.value = BadgeCatalogState(badges = badges, hasSnapshot = true)
        }.onFailure { error ->
            if (error is CancellationException) throw error
            AppErrorHandler.reportUnexpected(context, "load_badge_catalog", error)
            _state.value = _state.value.copy(
                isLoading = false,
                error = if (_state.value.hasSnapshot) {
                    "Showing saved badges. Connect to refresh."
                } else {
                    "Badges could not be loaded. Check your connection and try again."
                }
            )
        }
        Unit
    }

    private fun DocumentSnapshot.toBadgeDefinition(): BadgeDefinition? {
        if (!exists() || getBoolean("enabled") != true || getLong("schemaVersion") != 1L) return null
        if (!id.matches(Regex("[a-z][a-z0-9_]{1,39}"))) return null
        val metric = getString("metric")?.takeIf { it in METRICS } ?: return null
        val artworkKey = getString("artworkKey")?.takeIf { it in ARTWORK_KEYS } ?: return null
        val rarity = getString("rarity")?.takeIf { it in RARITIES } ?: return null
        val rewardType = getString("rewardType")?.takeIf { it in REWARD_TYPES } ?: return null
        val rewardAmount = getLong("rewardAmount")?.takeIf { it in 1L..1_000L }?.toInt() ?: return null
        val goal = getLong("goal")?.takeIf { it in 1L..1_000_000L }?.toInt() ?: return null
        fun field(name: String, maxLength: Int): String? =
            getString(name)?.trim()?.takeIf { it.length in 1..maxLength }
        return BadgeDefinition(
            id = id,
            label = field("label", 80) ?: return null,
            requirement = field("requirement", 240) ?: return null,
            actionLabel = field("actionLabel", 80) ?: return null,
            progressUnit = field("progressUnit", 40) ?: return null,
            earnedMessage = field("earnedMessage", 160) ?: return null,
            metric = metric,
            goal = goal,
            artworkKey = artworkKey,
            symbol = field("symbol", 8) ?: return null,
            sortOrder = getLong("sortOrder")?.toInt() ?: 0,
            rarity = rarity,
            rewardType = rewardType,
            rewardAmount = rewardAmount,
            detailDescription = field("detailDescription", 320) ?: return null,
            tableTip = field("tableTip", 320) ?: return null,
            rarityDescription = getString("rarityDescription")?.trim()?.take(180).orEmpty(),
            earnedDetailDescription = getString("earnedDetailDescription")?.trim()?.take(320).orEmpty()
        )
    }

    private companion object {
        const val CACHE_MS = 15 * 60_000L
        val METRICS = setOf("gamesPlayed", "gamesWon", "exactBidsHit", "bestWinStreak", "roundsPlayed")
        val ARTWORK_KEYS = setOf("FIRST_MATCH", "EXACT_BID", "WIN_STREAK")
        val RARITIES = setOf("COMMON", "RARE", "EPIC")
        val REWARD_TYPES = setOf("XP", "COINS")
    }
}
