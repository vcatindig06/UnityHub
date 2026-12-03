package com.unityhub.app.data

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class CommunityAvailabilitySnapshot(
    val monthKey: String,
    val blocks: List<MemberAvailabilityBlockDto>,
    val savedAtMillis: Long
)

internal object CommunityAvailabilityCacheRules {
    const val MAX_AGE_MILLIS = 7L * 24L * 60L * 60L * 1000L
    private const val MAX_FUTURE_SKEW_MILLIS = 5L * 60L * 1000L

    fun isUsable(
        userId: String,
        savedUserId: String?,
        organizationId: String,
        savedOrganizationId: String?,
        monthKey: String,
        savedMonthKey: String?,
        savedAtMillis: Long,
        nowMillis: Long
    ): Boolean {
        if (userId.isBlank() || organizationId.isBlank() || monthKey.isBlank()) return false
        if (savedUserId != userId || savedOrganizationId != organizationId || savedMonthKey != monthKey) return false
        if (savedAtMillis <= 0L || savedAtMillis > nowMillis + MAX_FUTURE_SKEW_MILLIS) return false
        return nowMillis - savedAtMillis <= MAX_AGE_MILLIS
    }

    /** Personal availability only; never persist another member's schedule or leave details. */
    fun personalBlocks(blocks: List<MemberAvailabilityBlockDto>, userId: String, organizationId: String): List<MemberAvailabilityBlockDto> =
        blocks.filter { it.userId == userId && it.organizationId == organizationId }
}

/**
 * Read-only monthly snapshot of the signed-in member's own availability.
 * Team availability, member names, leave requests, and private leave reasons are excluded.
 */
class CommunityAvailabilityCache(context: Context) {
    private val preferences = context.applicationContext.getSharedPreferences(
        "unityhub_community_availability_cache", Context.MODE_PRIVATE
    )
    private val json = Json { ignoreUnknownKeys = true }

    fun load(
        userId: String,
        organizationId: String,
        monthKey: String,
        nowMillis: Long = System.currentTimeMillis()
    ): CommunityAvailabilitySnapshot? {
        val key = key(userId, organizationId, monthKey)
        val savedAt = preferences.getLong("${key}_saved_at", 0L)
        if (!CommunityAvailabilityCacheRules.isUsable(
                userId, preferences.getString("${key}_user", null),
                organizationId, preferences.getString("${key}_organization", null),
                monthKey, preferences.getString("${key}_month", null), savedAt, nowMillis
            )
        ) return null

        val raw = preferences.getString("${key}_snapshot", null) ?: return null
        return runCatching { json.decodeFromString<CommunityAvailabilitySnapshot>(raw) }
            .getOrNull()
            ?.takeIf { it.savedAtMillis == savedAt && it.monthKey == monthKey }
    }

    fun saveScoped(
        userId: String,
        organizationId: String,
        monthKey: String,
        blocks: List<MemberAvailabilityBlockDto>,
        savedAtMillis: Long = System.currentTimeMillis()
    ) {
        if (userId.isBlank() || organizationId.isBlank() || monthKey.isBlank()) return
        val key = key(userId, organizationId, monthKey)
        val snapshot = CommunityAvailabilitySnapshot(
            monthKey = monthKey,
            blocks = CommunityAvailabilityCacheRules.personalBlocks(blocks, userId, organizationId),
            savedAtMillis = savedAtMillis
        )
        preferences.edit()
            .putString("${key}_snapshot", json.encodeToString(snapshot))
            .putLong("${key}_saved_at", savedAtMillis)
            .putString("${key}_user", userId)
            .putString("${key}_organization", organizationId)
            .putString("${key}_month", monthKey)
            .apply()
    }

    /** Remove every saved month for one member in one organization. */
    fun invalidateUserOrganization(userId: String, organizationId: String) {
        val matchingKeys = preferences.all.keys.filter {
            CommunitySnapshotCacheKeyRules.belongsToUserOrganization(it, userId, organizationId)
        }
        if (matchingKeys.isNotEmpty()) {
            preferences.edit().apply {
                matchingKeys.forEach { remove(it) }
            }.apply()
        }
    }

    /** Remove personal availability snapshots on sign-out or workspace switch. */
    fun clearAll() {
        preferences.edit().clear().apply()
    }

    private fun key(userId: String, organizationId: String, monthKey: String) =
        "$userId:$organizationId:$monthKey"
}
