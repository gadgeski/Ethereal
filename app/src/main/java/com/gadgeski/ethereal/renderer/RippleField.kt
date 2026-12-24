package com.gadgeski.ethereal.renderer

/** Positions are in surface pixels. Time uses the Android input uptime clock. */
internal class RippleField {
    private class Wave {
        var x = 0f
        var y = 0f
        var start = 0L
        var duration = 0L
        var trail = false
    }

    private val waves = Array(4) { Wave() }
    private val last = HashMap<Long, Wave>()

    // Reused by the GL thread only, packed as four vec4 values.
    val uniforms = FloatArray(16)

    @Synchronized
    fun clear() {
        waves.forEach { it.duration = 0 }
        last.clear()
    }

    @Synchronized
    fun end(id: Long) {
        last.remove(id) // The wave keeps travelling after release.
    }

    @Synchronized
    fun touch(id: Long, x: Float, y: Float, now: Long, down: Boolean, shortEdge: Int) {
        if (shortEdge <= 0) return
        val previous = last[id]
        if (!down && previous != null) {
            val dx = x - previous.x
            val dy = y - previous.y
            val spacing = shortEdge * 0.052f
            if (now - previous.start < 105 || dx * dx + dy * dy < spacing * spacing) return
        }
        // Prefer an expired slot, then the wave closest to fading out.
        val slot = waves.minBy { it.start + it.duration }
        if (!down && !slot.trail && now < slot.start + slot.duration) return
        last.values.remove(slot)
        slot.x = x
        slot.y = y
        slot.start = now
        slot.trail = !down
        slot.duration = if (down) 1350L else 410L
        last[id] = slot
    }

    @Synchronized
    fun sample(now: Long, width: Int, height: Int, offsetX: Float): Int {
        if (width <= 0 || height <= 0) return 0
        var count = 0
        for (wave in waves) {
            if (wave.duration == 0L || now >= wave.start + wave.duration) continue
            val t = (now - wave.start).coerceAtLeast(0L).toFloat() / wave.duration
            val remaining = 1f - t
            val i = count++ * 4
            // bg_vertex translates the quad in clip space, which spans two units.
            uniforms[i] = wave.x / width - offsetX * 0.025f
            uniforms[i + 1] = wave.y / height
            uniforms[i + 2] = 0.012f + (if (wave.trail) 0.18f else 0.55f) *
                t * (1.6f - 0.6f * t)
            uniforms[i + 3] = (if (wave.trail) 0.50f else 1f) *
                remaining * remaining * (1f + 1.2f * t)
        }
        return count
    }
}
