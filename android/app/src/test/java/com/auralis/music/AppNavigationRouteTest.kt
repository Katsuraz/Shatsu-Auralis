package com.auralis.music

import com.auralis.music.ui.AppDestination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AppNavigationRouteTest {

    @Test
    fun `external entry route accepts only updater aliases`() {
        assertEquals(AppEntryRoute.UPDATER, AppEntryRoute.parse("updater"))
        assertEquals(AppEntryRoute.UPDATER, AppEntryRoute.parse("UPDATE"))
        assertEquals(AppEntryRoute.UPDATER, AppEntryRoute.parse(" app_update "))
        assertNull(AppEntryRoute.parse("listen"))
        assertNull(AppEntryRoute.parse("search"))
        assertNull(AppEntryRoute.parse("library"))
        assertNull(AppEntryRoute.parse("settings"))
        assertNull(AppEntryRoute.parse(null))
    }

    @Test
    fun `stored destination resolver supports legacy and Shatsu identifiers`() {
        assertEquals(AppDestination.HOME, AppDestination.fromStoredValue("listen"))
        assertEquals(AppDestination.HOME, AppDestination.fromStoredValue("home"))
        assertEquals(AppDestination.EXPLORE, AppDestination.fromStoredValue("search"))
        assertEquals(AppDestination.EXPLORE, AppDestination.fromStoredValue("Explore"))
        assertEquals(AppDestination.LIBRARY, AppDestination.fromStoredValue("library"))
        assertEquals(AppDestination.HOME, AppDestination.fromStoredValue("unknown"))
        assertEquals(AppDestination.HOME, AppDestination.fromStoredValue(null))
    }

    @Test
    fun `destination route identifiers remain stable`() {
        assertEquals("listen", AppDestination.HOME.routeId)
        assertEquals("search", AppDestination.EXPLORE.routeId)
        assertEquals("library", AppDestination.LIBRARY.routeId)
    }
}
