package com.gadgeski.ethereal.renderer

import org.junit.Assert.*
import org.junit.Test

class RippleFieldTest {
    private val field = RippleField()
    private fun sample(time: Long) = field.sample(time, 1000, 2000, 1f)

    @Test fun tapTravelsAfterReleaseAndFades() {
        field.touch(0, 500f, 500f, 0, true, 1000)
        field.end(0)
        assertEquals(1, sample(0))
        assertEquals(.475f, field.uniforms[0], .0001f)
        assertEquals(.25f, field.uniforms[1], .0001f)
        val radius = field.uniforms[2]
        assertEquals(1, sample(650))
        assertTrue(field.uniforms[2] > radius)
        assertTrue(field.uniforms[3] in 0f..0.8f)
        assertEquals(0, sample(1350))
    }

    @Test fun dragFiltersJitterAndLeavesShorterWaves() {
        field.touch(0, 0f, 0f, 0, true, 1000)
        field.touch(0, 100f, 0f, 80, false, 1000)
        field.touch(0, 10f, 0f, 120, false, 1000)
        assertEquals(1, sample(120))
        field.touch(0, 100f, 0f, 150, false, 1000)
        assertEquals(2, sample(150))
        assertEquals(1, sample(560))
    }

    @Test fun concurrentTouchesStayBoundedAndReset() {
        for (id in 0L..5L) field.touch(id, 100f * id, 0f, id, true, 1000)
        assertEquals(4, sample(10))
        field.clear()
        assertEquals(0, sample(10))
    }
}
