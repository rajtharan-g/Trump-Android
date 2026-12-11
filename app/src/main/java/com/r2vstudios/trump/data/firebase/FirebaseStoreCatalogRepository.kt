package com.r2vstudios.trump.data.firebase

import android.content.Context
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.SetOptions
import com.r2vstudios.trump.data.local.LocalStorage
import com.r2vstudios.trump.data.local.AppPreferences
import com.r2vstudios.trump.domain.model.AvatarCatalog
import com.r2vstudios.trump.domain.model.CoinCosmeticKind
import com.r2vstudios.trump.domain.model.CoinShopItem
import com.r2vstudios.trump.domain.model.ProfileCatalog
import com.r2vstudios.trump.domain.model.StoreCatalogState
import com.r2vstudios.trump.domain.model.TableThemeOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await

/** Firestore owns the catalog; the device stores only a previously fetched snapshot. */
class FirebaseStoreCatalogRepository(
    private val context: Context,
    private val storage: LocalStorage,
    private val avatarCatalog: FirebaseAvatarCatalogRepository
) {
    private val refreshMutex = Mutex()
    private val cachedItems = storage.getFetchedStoreItems()
    private val _state = MutableStateFlow(
        StoreCatalogState(items = cachedItems.orEmpty(), hasSnapshot = cachedItems != null)
    )
    val state: StateFlow<StoreCatalogState> = _state.asStateFlow()

    data class EquippedAppearance(val cardBack: String, val tableTheme: String, val updatedAtMs: Long)

    suspend fun fetchEquippedAppearance(uid: String): EquippedAppearance? {
        if (!FirebaseAvailability.isConfigured(context) || FirebaseAuth.getInstance().currentUser?.uid != uid) return null
        val doc = FirebaseFirestore.getInstance().collection("users").document(uid)
            .collection("profile").document("main").get(Source.SERVER).await()
        val cardBack = doc.getString("equippedCardBack") ?: return null
        val tableTheme = doc.getString("equippedTableTheme") ?: return null
        if (ProfileCatalog.CARD_BACK_STYLES.none { it.first == cardBack } ||
            TableThemeOption.entries.none { it.name == tableTheme }) return null
        return EquippedAppearance(cardBack, tableTheme, doc.getLong("storeAppearanceUpdatedAtMs") ?: 0L)
    }

    suspend fun saveEquippedAppearance(uid: String, preferences: AppPreferences) {
        if (!FirebaseAvailability.isConfigured(context) || FirebaseAuth.getInstance().currentUser?.uid != uid) return
        FirebaseFirestore.getInstance().collection("users").document(uid)
            .collection("profile").document("main").set(mapOf(
                "equippedCardBack" to preferences.cardBackStyle,
                "equippedTableTheme" to preferences.tableTheme,
                "storeAppearanceUpdatedAtMs" to preferences.storeAppearanceUpdatedAtMs
            ), SetOptions.merge()).await()
    }

    suspend fun refresh(force: Boolean = false): Unit = refreshMutex.withLock {
        if (!force && _state.value.items.isNotEmpty() &&
            System.currentTimeMillis() - storage.getFetchedStoreItemsAtMs() < CATALOG_CACHE_MS) return@withLock
        if (!FirebaseAvailability.isConfigured(context)) {
            _state.value = _state.value.copy(error = "The store is unavailable in this build.", isLoading = false)
            return@withLock
        }
        _state.value = _state.value.copy(isLoading = true, error = null)
        runCatching {
            FirebaseFirestore.getInstance().collection(COLLECTION)
                .get(Source.SERVER).await().documents
                .mapNotNull { it.toStoreItem(avatarCatalog.catalog.value) }
                .sortedWith(compareBy<CoinShopItem> { it.sortOrder }.thenBy { it.name })
        }.onSuccess { items ->
            storage.saveFetchedStoreItems(items)
            _state.value = StoreCatalogState(items = items, hasSnapshot = true)
        }.onFailure { error ->
            AppErrorHandler.reportUnexpected(context, "load_store_catalog", error)
            _state.value = _state.value.copy(
                isLoading = false,
                error = if (_state.value.hasSnapshot) {
                    "Showing saved store items. Connect to refresh prices and purchase."
                } else {
                    "Store items could not be loaded. Check your connection and try again."
                }
            )
        }
        Unit
    }

    /** Purchases use the current server document, never a cached or caller-supplied price. */
    suspend fun currentItemForPurchase(displayedItem: CoinShopItem): CoinShopItem? {
        val shown = _state.value.items.firstOrNull { it.id == displayedItem.id } ?: return null
        if (!FirebaseAvailability.isConfigured(context)) return null
        val purchaseUid = FirebaseAuth.getInstance().currentUser?.uid
        val catalog = if (shown.kind == CoinCosmeticKind.AVATAR) {
            avatarCatalog.fetchCurrent() ?: return null
        } else avatarCatalog.catalog.value
        val live = FirebaseFirestore.getInstance().collection(COLLECTION).document(displayedItem.id)
            .get(Source.SERVER).await().toStoreItem(catalog)
        if (FirebaseAuth.getInstance().currentUser?.uid != purchaseUid) return null
        if (live == null || live.price != shown.price || live.price != displayedItem.price ||
            live.key != shown.key || live.kind != shown.kind ||
            displayedItem.key != shown.key || displayedItem.kind != shown.kind) {
            refresh(force = true)
            return null
        }
        return live
    }

    private fun DocumentSnapshot.toStoreItem(catalog: AvatarCatalog): CoinShopItem? {
        if (!exists() || getBoolean("enabled") != true || getLong("schemaVersion") != 1L) return null
        val kind = runCatching { CoinCosmeticKind.valueOf(getString("kind").orEmpty()) }.getOrNull() ?: return null
        val key = getString("key")?.takeIf { it.isNotBlank() } ?: return null
        val expectedId = when (kind) {
            CoinCosmeticKind.CARD_BACK -> "card_back:$key"
            CoinCosmeticKind.TABLE_THEME -> "table_theme:$key"
            CoinCosmeticKind.AVATAR -> "avatar:$key"
        }
        if (id != expectedId) return null
        val supported = when (kind) {
            CoinCosmeticKind.CARD_BACK -> ProfileCatalog.CARD_BACK_STYLES.any { it.first == key }
            CoinCosmeticKind.TABLE_THEME -> TableThemeOption.entries.any { it.name == key }
            CoinCosmeticKind.AVATAR -> catalog.avatars.any { it.icon == key && !it.starter }
        }
        if (!supported) return null
        val name = getString("name")?.trim()?.takeIf { it.length in 1..80 } ?: return null
        val description = getString("description")?.trim()?.takeIf { it.length <= 240 } ?: return null
        val price = getLong("price")?.takeIf { it in 0L..100_000L }?.toInt() ?: return null
        val rarity = getString("rarity")?.takeIf { it in RARITIES } ?: "CLUB_CLASSIC"
        val sortOrder = getLong("sortOrder")?.toInt() ?: 0
        return CoinShopItem(id, key, name, description, price, kind, rarity, sortOrder)
    }

    private companion object {
        const val COLLECTION = "storeItems"
        const val CATALOG_CACHE_MS = 15 * 60_000L
        val RARITIES = setOf("CLUB_CLASSIC", "ROYAL_EDITION", "GRANDMASTER")
    }
}
