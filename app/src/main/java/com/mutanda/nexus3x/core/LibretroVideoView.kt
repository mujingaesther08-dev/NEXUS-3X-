package com.mutanda.nexus3x.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

/**
 * Vue Android capable d'afficher une image XRGB8888 fournie par Libretro.
 *
 * Le composant ne lance pas le cœur et ne planifie pas retro_run().
 * L'appelant doit lui transmettre les images sur le fil UI ou via submitFrame().
 */
class LibretroVideoView(context: Context) : View(context) {
    private val imagePaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var frameBitmap: Bitmap? = null

    /**
     * Accepte le tableau JNI [width, height, pixels...].
     * Retourne false si le tableau est invalide ou si la vue ne peut recevoir la mise à jour.
     */
    fun submitFrame(nativeFrame: IntArray?): Boolean {
        val frame = LibretroVideoFrame.fromNativeArray(nativeFrame) ?: return false
        val bitmap = try {
            Bitmap.createBitmap(
                frame.pixels,
                frame.width,
                frame.height,
                Bitmap.Config.ARGB_8888
            )
        } catch (_: IllegalArgumentException) {
            return false
        }

        val accepted = post {
            val previous = frameBitmap
            frameBitmap = bitmap
            previous?.takeIf { !it.isRecycled }?.recycle()
            invalidate()
        }
        if (!accepted) bitmap.recycle()
        return accepted
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val bitmap = frameBitmap ?: return
        if (bitmap.isRecycled || width <= 0 || height <= 0) return

        val scale = minOf(
            width.toFloat() / bitmap.width,
            height.toFloat() / bitmap.height
        )
        val drawWidth = bitmap.width * scale
        val drawHeight = bitmap.height * scale
        val left = (width - drawWidth) / 2f
        val top = (height - drawHeight) / 2f

        canvas.drawBitmap(
            bitmap,
            null,
            android.graphics.RectF(left, top, left + drawWidth, top + drawHeight),
            imagePaint
        )
    }

    override fun onDetachedFromWindow() {
        val previous = frameBitmap
        frameBitmap = null
        previous?.takeIf { !it.isRecycled }?.recycle()
        super.onDetachedFromWindow()
    }
}
