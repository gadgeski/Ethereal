package com.gadgeski.ethereal

import android.content.Context
import android.graphics.PixelFormat
import android.os.SystemClock
import android.util.Log
import android.view.SurfaceHolder
import android.view.SurfaceView
import com.gadgeski.ethereal.opengl.EglHelper
import com.gadgeski.ethereal.renderer.EtherealGLRenderer
import com.gadgeski.ethereal.settings.WallpaperTheme

/** One EGL session per surface. Only the render thread touches GL resources. */
internal class LivePreview(context: Context, initial: WallpaperTheme, val ready: (Boolean) -> Unit) :
    SurfaceView(context), SurfaceHolder.Callback {

    @Volatile var theme = initial
    @Volatile private var size = 0 to 0
    @Volatile private var worker: Thread? = null
    private val renderer = EtherealGLRenderer(context.applicationContext)
    val ripples get() = renderer.ripples

    init {
        holder.setFormat(PixelFormat.RGBA_8888)
        holder.addCallback(this)
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        ready(false)
        size = holder.surfaceFrame.let { it.width() to it.height() }
        worker = Thread({ drawLoop(holder) }, "Ethereal preview")
        worker?.start()
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        size = width to height
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        val previous = worker
        worker = null
        previous?.join()
        ready(false)
    }

    private fun drawLoop(holder: SurfaceHolder) {
        val thread = Thread.currentThread()
        val egl = EglHelper()
        var loaded: WallpaperTheme? = null
        var dimensions = 0 to 0
        var first = true
        try {
            if (!egl.init(holder)) return
            renderer.onSurfaceCreated(null, null)
            while (worker === thread) {
                val start = SystemClock.uptimeMillis()
                val target = theme
                if (target != loaded) {
                    renderer.setTheme(target)
                    loaded = target
                }
                val frame = size
                if (dimensions != frame) {
                    renderer.onSurfaceChanged(null, frame.first, frame.second)
                    dimensions = frame
                }
                renderer.onDrawFrame(null)
                if (!egl.swapBuffers()) break
                if (first) {
                    first = false
                    post { if (worker === thread) ready(true) }
                }
                SystemClock.sleep((33L - (SystemClock.uptimeMillis() - start)).coerceAtLeast(1L))
            }
        } catch (e: Exception) {
            Log.e("LivePreview", "Falling back to still preview", e)
        } finally {
            if (egl.isReady) renderer.release()
            egl.release()
            post { if (worker === thread) ready(false) }
        }
    }
}
