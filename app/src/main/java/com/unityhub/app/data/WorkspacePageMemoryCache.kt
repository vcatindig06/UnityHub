package com.unityhub.app.data

/**
 * Bounded, process-local cache for read-only workspace page snapshots.
 *
 * Data is scoped to both the authenticated user and the organization. The cache
 * is intentionally memory-only: private content is never copied into a second
 * persistent store merely to speed up tab navigation.
 */
internal object WorkspacePageCacheRules {
    const val DEFAULT_MAX_AGE_MILLIS = 2L * 60L * 1000L
    const val MAX_ENTRY_COUNT = 24
    private const val MAX_FUTURE_SKEW_MILLIS = 5L * 60L * 1000L

    fun isUsable(
        userId: String,
        organizationId: String,
        pageKey: String,
        savedAtMillis: Long,
        nowMillis: Long,
        maxAgeMillis: Long = DEFAULT_MAX_AGE_MILLIS
    ): Boolean {
        if (userId.isBlank() || organizationId.isBlank() || pageKey.isBlank()) return false
        if (maxAgeMillis <= 0L) return false
        if (savedAtMillis <= 0L || savedAtMillis > nowMillis + MAX_FUTURE_SKEW_MILLIS) return false
        return nowMillis - savedAtMillis <= maxAgeMillis
    }
}

/**
 * Short-lived cache for core page data. Callers must use stable page keys and
 * immutable snapshot data classes. Mutations should refresh or invalidate the
 * relevant page entry; pull-to-refresh always bypasses the cache.
 */
object WorkspacePageMemoryCache {
    private data class Entry(
        val userId: String,
        val organizationId: String,
        val pageKey: String,
        val savedAtMillis: Long,
        val value: Any
    )

    private val entries = object : LinkedHashMap<String, Entry>(16, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Entry>?): Boolean =
            size > WorkspacePageCacheRules.MAX_ENTRY_COUNT
    }

    @Synchronized
    fun <T : Any> read(
        userId: String,
        organizationId: String,
        pageKey: String,
        type: Class<T>,
        nowMillis: Long = System.currentTimeMillis(),
        maxAgeMillis: Long = WorkspacePageCacheRules.DEFAULT_MAX_AGE_MILLIS
    ): T? {
        val cacheKey = key(userId, organizationId, pageKey)
        val entry = entries[cacheKey] ?: return null
        if (entry.userId != userId ||
            entry.organizationId != organizationId ||
            entry.pageKey != pageKey ||
            !WorkspacePageCacheRules.isUsable(
                userId, organizationId, pageKey, entry.savedAtMillis, nowMillis, maxAgeMillis
            ) ||
            !type.isInstance(entry.value)
        ) {
            entries.remove(cacheKey)
            return null
        }
        return type.cast(entry.value)
    }

    @Synchronized
    fun <T : Any> write(
        userId: String,
        organizationId: String,
        pageKey: String,
        value: T,
        savedAtMillis: Long = System.currentTimeMillis()
    ) {
        if (userId.isBlank() || organizationId.isBlank() || pageKey.isBlank() || savedAtMillis <= 0L) return
        val cacheKey = key(userId, organizationId, pageKey)
        entries[cacheKey] = Entry(userId, organizationId, pageKey, savedAtMillis, value)
    }

    @Synchronized
    fun invalidate(userId: String, organizationId: String, pageKey: String) {
        if (userId.isBlank() || organizationId.isBlank() || pageKey.isBlank()) return
        entries.remove(key(userId, organizationId, pageKey))
    }

    /** Keep only the active account/workspace scope after login or workspace changes. */
    @Synchronized
    fun retainScope(userId: String, organizationId: String) {
        if (userId.isBlank() || organizationId.isBlank()) {
            entries.clear()
            return
        }
        val iterator = entries.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next().value
            if (entry.userId != userId || entry.organizationId != organizationId) {
                iterator.remove()
            }
        }
    }

    /** Invalidate selected shared page snapshots for an organization across all cached users. */
    @Synchronized
    fun invalidateOrganizationPages(organizationId: String, vararg pageKeys: String) {
        if (organizationId.isBlank() || pageKeys.isEmpty()) return
        val keys = pageKeys.filter(String::isNotBlank).toSet()
        if (keys.isEmpty()) return
        val iterator = entries.entries.iterator()
        while (iterator.hasNext()) {
            val entry = iterator.next().value
            if (entry.organizationId == organizationId && entry.pageKey in keys) iterator.remove()
        }
    }

    @Synchronized
    fun clearUser(userId: String) {
        if (userId.isBlank()) return
        val iterator = entries.entries.iterator()
        while (iterator.hasNext()) {
            if (iterator.next().value.userId == userId) iterator.remove()
        }
    }

    @Synchronized
    fun clearAll() {
        entries.clear()
    }

    @Synchronized
    internal fun sizeForTests(): Int = entries.size

    private fun key(userId: String, organizationId: String, pageKey: String) =
        "$userId|$organizationId|$pageKey"
}
