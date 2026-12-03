package com.unityhub.app.data

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

class WorkspacePageMemoryCacheTest {
    private val now = 1_800_000_000_000L

    @After
    fun clearCache() {
        WorkspacePageMemoryCache.clearAll()
    }

    @Test
    fun readsFreshSnapshotOnlyForSameUserAndOrganization() {
        val snapshot = TestSnapshot("songs")
        WorkspacePageMemoryCache.write("user-a", "org-a", "songs", snapshot, now)

        assertSame(
            snapshot,
            WorkspacePageMemoryCache.read("user-a", "org-a", "songs", TestSnapshot::class.java, now)
        )
        assertNull(WorkspacePageMemoryCache.read("user-b", "org-a", "songs", TestSnapshot::class.java, now))
        assertNull(WorkspacePageMemoryCache.read("user-a", "org-b", "songs", TestSnapshot::class.java, now))
    }

    @Test
    fun rejectsExpiredAndFutureDatedSnapshots() {
        val oldSnapshot = TestSnapshot("old")
        WorkspacePageMemoryCache.write("user-a", "org-a", "songs", oldSnapshot, now - 10_000L)
        assertNull(
            WorkspacePageMemoryCache.read(
                "user-a", "org-a", "songs", TestSnapshot::class.java,
                now, maxAgeMillis = 1_000L
            )
        )

        WorkspacePageMemoryCache.write("user-a", "org-a", "songs", TestSnapshot("future"), now + 10 * 60_000L)
        assertNull(WorkspacePageMemoryCache.read("user-a", "org-a", "songs", TestSnapshot::class.java, now))
    }

    @Test
    fun rejectsBlankScopesAndInvalidAge() {
        assertFalse(WorkspacePageCacheRules.isUsable("", "org-a", "home", now, now))
        assertFalse(WorkspacePageCacheRules.isUsable("user-a", "", "home", now, now))
        assertFalse(WorkspacePageCacheRules.isUsable("user-a", "org-a", "", now, now))
        assertFalse(WorkspacePageCacheRules.isUsable("user-a", "org-a", "home", now, now, 0L))
        WorkspacePageMemoryCache.write("", "org-a", "home", TestSnapshot("ignored"), now)
        assertEquals(0, WorkspacePageMemoryCache.sizeForTests())
    }

    @Test
    fun removesEntryWhenTheRequestedSnapshotTypeDoesNotMatch() {
        WorkspacePageMemoryCache.write("user-a", "org-a", "home", TestSnapshot("home"), now)
        assertNull(WorkspacePageMemoryCache.read("user-a", "org-a", "home", String::class.java, now))
        assertEquals(0, WorkspacePageMemoryCache.sizeForTests())
    }

    @Test
    fun retainScopeClearsPriorAccountAndWorkspaceEntries() {
        WorkspacePageMemoryCache.write("user-a", "org-a", "home", TestSnapshot("home"), now)
        WorkspacePageMemoryCache.write("user-a", "org-b", "songs", TestSnapshot("songs"), now)
        WorkspacePageMemoryCache.write("user-b", "org-a", "services", TestSnapshot("services"), now)

        WorkspacePageMemoryCache.retainScope("user-a", "org-a")

        assertEquals(1, WorkspacePageMemoryCache.sizeForTests())
        assertTrue(
            WorkspacePageMemoryCache.read("user-a", "org-a", "home", TestSnapshot::class.java, now) != null
        )
        assertNull(WorkspacePageMemoryCache.read("user-a", "org-b", "songs", TestSnapshot::class.java, now))
        assertNull(WorkspacePageMemoryCache.read("user-b", "org-a", "services", TestSnapshot::class.java, now))
    }

    @Test
    fun invalidatesOnlySelectedPagesWithinAnOrganizationAcrossUsers() {
        WorkspacePageMemoryCache.write("user-a", "org-a", "home-services", TestSnapshot("home"), now)
        WorkspacePageMemoryCache.write("user-b", "org-a", "community-overview", TestSnapshot("community"), now)
        WorkspacePageMemoryCache.write("user-a", "org-a", "song-library", TestSnapshot("songs"), now)
        WorkspacePageMemoryCache.write("user-a", "org-b", "home-services", TestSnapshot("other-org"), now)

        WorkspacePageMemoryCache.invalidateOrganizationPages("org-a", "home-services", "community-overview")

        assertNull(WorkspacePageMemoryCache.read("user-a", "org-a", "home-services", TestSnapshot::class.java, now))
        assertNull(WorkspacePageMemoryCache.read("user-b", "org-a", "community-overview", TestSnapshot::class.java, now))
        assertTrue(WorkspacePageMemoryCache.read("user-a", "org-a", "song-library", TestSnapshot::class.java, now) != null)
        assertTrue(WorkspacePageMemoryCache.read("user-a", "org-b", "home-services", TestSnapshot::class.java, now) != null)
    }

    @Test
    fun evictsLeastRecentlyUsedEntriesWhenBoundIsExceeded() {
        repeat(WorkspacePageCacheRules.MAX_ENTRY_COUNT + 1) { index ->
            WorkspacePageMemoryCache.write("user-a", "org-a", "page-$index", TestSnapshot(index.toString()), now)
        }

        assertEquals(WorkspacePageCacheRules.MAX_ENTRY_COUNT, WorkspacePageMemoryCache.sizeForTests())
        assertNull(
            WorkspacePageMemoryCache.read("user-a", "org-a", "page-0", TestSnapshot::class.java, now)
        )
        assertTrue(
            WorkspacePageMemoryCache.read(
                "user-a", "org-a", "page-${WorkspacePageCacheRules.MAX_ENTRY_COUNT}",
                TestSnapshot::class.java, now
            ) != null
        )
    }

    private data class TestSnapshot(val label: String)
}
