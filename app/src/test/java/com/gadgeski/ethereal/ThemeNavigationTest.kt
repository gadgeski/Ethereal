package com.gadgeski.ethereal

import com.gadgeski.ethereal.settings.WallpaperTheme
import org.junit.Test
import org.junit.Assert.*

class ThemeNavigationTest {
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
