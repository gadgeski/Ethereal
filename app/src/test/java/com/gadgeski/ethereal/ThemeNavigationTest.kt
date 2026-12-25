package com.gadgeski.ethereal

import com.gadgeski.ethereal.settings.WallpaperTheme
import org.junit.Test
import org.junit.Assert.*

class ThemeNavigationTest {
    @Test fun searchMatchesNamesAndDescriptionsWithoutDuplicates() {
        val results = WallpaperTheme.search("  RaIn  ")
        assertTrue(WallpaperTheme.RAINY_WINDOW in results)
        assertTrue(WallpaperTheme.WET_LANE in results)
        assertEquals(results.distinct(), results)
        assertTrue(WallpaperTheme.HALFTONE_CURVE in WallpaperTheme.search("halfTone"))
        assertTrue(WallpaperTheme.INDIGO_GRAIN in WallpaperTheme.search("  STEAM  "))
    }

    @Test fun searchHandlesEmptyAndUnmatchedQueries() {
        assertEquals(WallpaperTheme.entries, WallpaperTheme.search("   "))
        assertTrue(WallpaperTheme.search("no-such-wallpaper").isEmpty())
    }

    @Test fun cycle() {
        val all = WallpaperTheme.entries
        val start = WallpaperTheme.SIGNAL_DUSK
        val visited = mutableSetOf<WallpaperTheme>()
        var current = start
        repeat(all.size) {
            assertTrue(visited.add(current))
            val next = adjacentTheme(current, 1)
            assertEquals(current, adjacentTheme(next, -1))
            assertNotEquals(current, WallpaperTheme.randomExcluding(current))
            current = next
        }
        assertEquals(start, current)
        assertEquals(all.toSet(), visited)
    }
}
