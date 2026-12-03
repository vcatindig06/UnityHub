package com.unityhub.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CommunityEventsSnapshot(
    val events: List<ChurchEventDto> = emptyList(),
    val savedAtMillis: Long
)

internal object CommunityEventsCacheRules {
    const val MAX_AGE_MILLIS = 7L * 24L * 60L * 60L * 1000L
    private const val MAX_FUTURE_SKEW_MILLIS = 5L * 60L * 1000L

    fun isUsable(
        userId: String,
        savedUserId: String?,
        organizationId: String,
        savedOrganizationId: String?,
        savedAtMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (userId.isBlank() || organizationId.isBlank()) return false
        if (savedUserId != userId || savedOrganizationId != organizationId) return false
        if (savedAtMillis <= 0L || savedAtMillis > nowMillis + MAX_FUTURE_SKEW_MILLIS) return false
        return nowMillis - savedAtMillis <= MAX_AGE_MILLIS
    }

    /** Cache only organization-wide published events; never retain drafts or restricted events. */
    fun cacheableEvents(events: List<ChurchEventDto>, organizationId: String): List<ChurchEventDto> =
        events.filter { it.organizationId == organizationId && it.status == "published" && it.audience == "organization" }
}

/**
 * Read-only event snapshots for the signed-in user and organization.
 * Drafts, cancelled/archived events, leader-only events, and RSVP records are never cached.
 */
class CommunityEventsCache(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "unityhub_community_events_cache", Context.MODE_PRIVATE
    )
    private val json = Json { ignoreUnknownKeys = true }

    fun load(
        userId: String,
        organizationId: String,
        nowMillis: Long = System.currentTimeMillis()
    ): CommunityEventsSnapshot? {
        val key = key(userId, organizationId)
        val savedAt = preferences.getLong("${key}_saved_at", 0L)
        if (!CommunityEventsCacheRules.isUsable(
                userId,
                preferences.getString("${key}_user", null),
                organizationId,
                preferences.getString("${key}_organization", null),
                savedAt,
                nowMillis
            )
        ) return null

        val raw = preferences.getString("${key}_snapshot", null) ?: return null
        return runCatching { json.decodeFromString<CommunityEventsSnapshot>(raw) }
            .getOrNull()
            ?.takeIf { it.savedAtMillis == savedAt }
    }

    fun saveScoped(userId: String, organizationId: String, snapshot: CommunityEventsSnapshot) {
        if (userId.isBlank() || organizationId.isBlank()) return
        val key = key(userId, organizationId)
        val safeSnapshot = snapshot.copy(
            events = CommunityEventsCacheRules.cacheableEvents(snapshot.events, organizationId)
        )
        preferences.edit()
            .putString("${key}_snapshot", json.encodeToString(safeSnapshot))
            .putLong("${key}_saved_at", safeSnapshot.savedAtMillis)
            .putString("${key}_user", userId)
            .putString("${key}_organization", organizationId)
            .apply()
    }

    /** Remove all saved event snapshots for an organization, across signed-in users. */
    fun invalidateOrganization(organizationId: String) {
        val matchingKeys = preferences.all.keys.filter {
            CommunitySnapshotCacheKeyRules.belongsToOrganization(it, organizationId)
        }
        if (matchingKeys.isNotEmpty()) {
            preferences.edit().apply {
                matchingKeys.forEach { remove(it) }
            }.apply()
        }
    }

    /** Remove all locally retained event snapshots when the signed-in account/workspace is cleared. */
    fun clearAll() {
        preferences.edit().clear().apply()
    }

    private fun key(userId: String, organizationId: String) = "$userId:$organizationId"
}


/** Pure lifecycle rule shared by event and personal-availability cache cleanup. */
internal object CommunityCacheLifecycleRules {
    fun shouldClearForWorkspaceChange(previousOrganizationId: String?, activeOrganizationId: String?): Boolean =
        previousOrganizationId != null && previousOrganizationId != activeOrganizationId

    fun shouldClearForAccountOrWorkspaceChange(
        previousUserId: String?,
        activeUserId: String,
        previousOrganizationId: String?,
        activeOrganizationId: String?
    ): Boolean {
        val accountChanged = !previousUserId.isNullOrBlank() && previousUserId != activeUserId
        return accountChanged ||
            shouldClearForWorkspaceChange(previousOrganizationId, activeOrganizationId)
    }
}
