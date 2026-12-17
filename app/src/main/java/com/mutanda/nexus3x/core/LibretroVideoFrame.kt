package com.mutanda.nexus3x.core

/**
 * Image reçue du pont JNI : [largeur, hauteur, pixels XRGB8888...].
 * Le tableau est rejeté si ses dimensions ou sa longueur sont incohérentes.
 * Le canal X inutilisé est converti en alpha opaque pour Android ARGB_8888.
 */
data class LibretroVideoFrame(
    val width: Int,
    val height: Int,
    val pixels: IntArray
) {
    companion object {
        const val MAX_WIDTH = 1920
        const val MAX_HEIGHT = 1080
        private const val HEADER_SIZE = 2
        private const val OPAQUE_ALPHA = -0x1000000

        fun fromNativeArray(raw: IntArray?): LibretroVideoFrame? {
            if (raw == null || raw.size < HEADER_SIZE) return null
            val width = raw[0]
            val height = raw[1]
            if (width !in 1..MAX_WIDTH || height !in 1..MAX_HEIGHT) return null

            val pixelCount = width.toLong() * height.toLong()
            if (pixelCount > MAX_WIDTH.toLong() * MAX_HEIGHT.toLong()) return null
            if (raw.size.toLong() != pixelCount + HEADER_SIZE) return null

            val pixels = raw.copyOfRange(HEADER_SIZE, raw.size)
            for (index in pixels.indices) {
                pixels[index] = pixels[index] or OPAQUE_ALPHA
            }
            return LibretroVideoFrame(width, height, pixels)
        }
    }
}
