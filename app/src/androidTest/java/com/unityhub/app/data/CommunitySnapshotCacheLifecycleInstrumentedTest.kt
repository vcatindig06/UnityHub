package com.unityhub.app.data

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CommunitySnapshotCacheLifecycleInstrumentedTest {
    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val eventsPreferences
        get() = context.getSharedPreferences("unityhub_community_events_cache", Context.MODE_PRIVATE)

    private val availabilityPreferences
        get() = context.getSharedPreferences("unityhub_community_availability_cache", Context.MODE_PRIVATE)

    private val churchPreferences
        get() = context.getSharedPreferences("unityhub_community_church_cache", Context.MODE_PRIVATE)

    @Before
    fun clearBeforeTest() {
        eventsPreferences.edit().clear().commit()
        availabilityPreferences.edit().clear().commit()
        churchPreferences.edit().clear().commit()
    }

    @After
    fun clearAfterTest() {
        eventsPreferences.edit().clear().commit()
        availabilityPreferences.edit().clear().commit()
        churchPreferences.edit().clear().commit()
    }

    @Test
    fun eventAndChurchInvalidationRemoveOnlyTheTargetOrganization() {
        val now = System.currentTimeMillis()
        val events = CommunityEventsCache(context)
        events.saveScoped("user-a", "org-1", CommunityEventsSnapshot(savedAtMillis = now))
        events.saveScoped("user-b", "org-1", CommunityEventsSnapshot(savedAtMillis = now))
        events.saveScoped("user-a", "org-2", CommunityEventsSnapshot(savedAtMillis = now))

        val church = CommunityChurchCache(context)
        church.saveScoped("user-a", "org-1", CommunityChurchSnapshot(savedAtMillis = now))
        church.saveScoped("user-b", "org-1", CommunityChurchSnapshot(savedAtMillis = now))
        church.saveScoped("user-a", "org-2", CommunityChurchSnapshot(savedAtMillis = now))

        events.invalidateOrganization("org-1")
        church.invalidateOrganization("org-1")

        assertFalse(eventsPreferences.all.keys.any { it.contains(":org-1") })
        assertTrue(eventsPreferences.contains("user-a:org-2_snapshot"))
        assertFalse(churchPreferences.all.keys.any { it.contains(":org-1") })
        assertTrue(churchPreferences.contains("user-a:org-2_snapshot"))
    }

    @Test
    fun availabilityInvalidationRemovesOnlyTheTargetMembersMonths() {
        val now = System.currentTimeMillis()
        val availability = CommunityAvailabilityCache(context)
        availability.saveScoped("user-a", "org-1", "2026-12", emptyList(), now)
        availability.saveScoped("user-a", "org-1", "2027-01", emptyList(), now)
        availability.saveScoped("user-b", "org-1", "2026-12", emptyList(), now)
        availability.saveScoped("user-a", "org-2", "2026-12", emptyList(), now)

        availability.invalidateUserOrganization("user-a", "org-1")

        assertFalse(availabilityPreferences.all.keys.any { it.startsWith("user-a:org-1:") })
        assertTrue(availabilityPreferences.contains("user-b:org-1:2026-12_snapshot"))
        assertTrue(availabilityPreferences.contains("user-a:org-2:2026-12_snapshot"))
    }

    @Test
    fun signOutCleanupPhysicallyRemovesAllCommunitySnapshotPreferences() {
        val now = System.currentTimeMillis()
        val events = CommunityEventsCache(context)
        val availability = CommunityAvailabilityCache(context)
        val church = CommunityChurchCache(context)
        events.saveScoped("user-a", "org-1", CommunityEventsSnapshot(savedAtMillis = now))
        availability.saveScoped("user-a", "org-1", "2026-12", emptyList(), now)
        church.saveScoped("user-a", "org-1", CommunityChurchSnapshot(savedAtMillis = now))

        CommunitySnapshotCacheLifecycle(events, availability, church).clearAll()

        assertTrue(eventsPreferences.all.isEmpty())
        assertTrue(availabilityPreferences.all.isEmpty())
        assertTrue(churchPreferences.all.isEmpty())
    }

    @Test
    fun accountAndWorkspaceSwitchCleanupPurgesAllPersistedCommunityStores() {
        val now = System.currentTimeMillis()
        val events = CommunityEventsCache(context)
        val availability = CommunityAvailabilityCache(context)
        val church = CommunityChurchCache(context)
        val lifecycle = CommunitySnapshotCacheLifecycle(events, availability, church)

        events.saveScoped("user-a", "org-1", CommunityEventsSnapshot(savedAtMillis = now))
        availability.saveScoped("user-a", "org-1", "2026-12", emptyList(), now)
        church.saveScoped("user-a", "org-1", CommunityChurchSnapshot(savedAtMillis = now))

        val cleared = lifecycle.clearIfScopeChanged(
            previousUserId = "user-a",
            activeUserId = "user-b",
            previousOrganizationId = "org-1",
            activeOrganizationId = "org-1"
        )

        assertTrue(cleared)
        assertTrue(eventsPreferences.all.isEmpty())
        assertTrue(availabilityPreferences.all.isEmpty())
        assertTrue(churchPreferences.all.isEmpty())
    }

    @Test
    fun organizationSwitchAndWorkspaceExitPhysicallyClearAllCommunityStores() {
        val now = System.currentTimeMillis()
        val events = CommunityEventsCache(context)
        val availability = CommunityAvailabilityCache(context)
        val church = CommunityChurchCache(context)
        val lifecycle = CommunitySnapshotCacheLifecycle(events, availability, church)

        fun seed() {
            events.saveScoped("user-a", "org-1", CommunityEventsSnapshot(savedAtMillis = now))
            availability.saveScoped("user-a", "org-1", "2026-12", emptyList(), now)
            church.saveScoped("user-a", "org-1", CommunityChurchSnapshot(savedAtMillis = now))
        }

        seed()
        assertTrue(
            lifecycle.clearIfScopeChanged(
                previousUserId = "user-a",
                activeUserId = "user-a",
                previousOrganizationId = "org-1",
                activeOrganizationId = "org-2"
            )
        )
        assertTrue(eventsPreferences.all.isEmpty())
        assertTrue(availabilityPreferences.all.isEmpty())
        assertTrue(churchPreferences.all.isEmpty())

        seed()
        assertTrue(
            lifecycle.clearIfScopeChanged(
                previousUserId = "user-a",
                activeUserId = "user-a",
                previousOrganizationId = "org-1",
                activeOrganizationId = null
            )
        )
        assertTrue(eventsPreferences.all.isEmpty())
        assertTrue(availabilityPreferences.all.isEmpty())
        assertTrue(churchPreferences.all.isEmpty())
    }

    @Test
    fun firstWorkspaceResolutionPreservesOfflineCommunitySnapshots() {
        val now = System.currentTimeMillis()
        val events = CommunityEventsCache(context)
        val availability = CommunityAvailabilityCache(context)
        val church = CommunityChurchCache(context)
        val lifecycle = CommunitySnapshotCacheLifecycle(events, availability, church)

        events.saveScoped("user-a", "org-1", CommunityEventsSnapshot(savedAtMillis = now))
        availability.saveScoped("user-a", "org-1", "2026-12", emptyList(), now)
        church.saveScoped("user-a", "org-1", CommunityChurchSnapshot(savedAtMillis = now))

        val cleared = lifecycle.clearIfScopeChanged(
            previousUserId = null,
            activeUserId = "user-a",
            previousOrganizationId = null,
            activeOrganizationId = "org-1"
        )

        assertFalse(cleared)
        assertTrue(eventsPreferences.all.isNotEmpty())
        assertTrue(availabilityPreferences.all.isNotEmpty())
        assertTrue(churchPreferences.all.isNotEmpty())
    }
}
