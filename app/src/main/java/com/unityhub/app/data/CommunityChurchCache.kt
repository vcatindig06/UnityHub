package com.unityhub.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CommunityChurchSnapshot(
    val profile: ChurchProfileDto? = null,
    val schedules: List<ChurchServiceScheduleDto> = emptyList(),
    val announcements: List<ChurchAnnouncementDto> = emptyList(),
    val savedAtMillis: Long
)

internal object CommunityChurchCacheRules {
    const val MAX_AGE_MILLIS = 7L * 24L * 60L * 60L * 1000L
    private const val MAX_FUTURE_SKEW_MILLIS = 5L * 60L * 1000L

    fun isUsable(userId: String, savedUserId: String?, organizationId: String,
                 savedOrganizationId: String?, savedAtMillis: Long, nowMillis: Long): Boolean {
        if (userId.isBlank() || organizationId.isBlank()) return false
        if (savedUserId != userId || savedOrganizationId != organizationId) return false
        if (savedAtMillis <= 0L || savedAtMillis > nowMillis + MAX_FUTURE_SKEW_MILLIS) return false
        return nowMillis - savedAtMillis <= MAX_AGE_MILLIS
    }
}

/**
 * Stores only church profile, active service schedules and published announcements.
 * Keys are scoped to both the authenticated user and organization. Leave requests,
 * member availability and RSVP notes are deliberately not included in this cache.
 */
class CommunityChurchCache(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "unityhub_community_church_cache", Context.MODE_PRIVATE
    )
    private val json = Json { ignoreUnknownKeys = true }

    private fun save(userId: String, organizationId: String, snapshot: CommunityChurchSnapshot) {
        if (userId.isBlank() || organizationId.isBlank()) return
        val key = key(userId, organizationId)
        preferences.edit()
            .putString("${key}_snapshot", json.encodeToString(snapshot))
            .putLong("${key}_saved_at", snapshot.savedAtMillis)
            .apply()
    }

    fun load(userId: String, organizationId: String, nowMillis: Long = System.currentTimeMillis()): CommunityChurchSnapshot? {
        val key = key(userId, organizationId)
        val savedAt = preferences.getLong("${key}_saved_at", 0L)
        if (!CommunityChurchCacheRules.isUsable(
                userId, preferences.getString("${key}_user", null),
                organizationId, preferences.getString("${key}_organization", null),
                savedAt, nowMillis
            )) return null
        val raw = preferences.getString("${key}_snapshot", null) ?: return null
        return runCatching { json.decodeFromString<CommunityChurchSnapshot>(raw) }
            .getOrNull()?.takeIf { it.savedAtMillis == savedAt }
    }

    private fun key(userId: String, organizationId: String) = "$userId:$organizationId"

    /** Remove saved church snapshots for an organization, across signed-in users. */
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

    /** Remove all locally retained church information on sign-out or workspace change. */
    fun clearAll() {
        preferences.edit().clear().apply()
    }

    fun saveScoped(userId: String, organizationId: String, snapshot: CommunityChurchSnapshot) {
        save(userId, organizationId, snapshot)
        val key = key(userId, organizationId)
        preferences.edit().putString("${key}_user", userId)
            .putString("${key}_organization", organizationId).apply()
    }
}
