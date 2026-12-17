package com.mutanda.nexus3x.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotSame
import org.junit.Test

class LibretroVideoFrameTest {
    @Test
    fun parsesValidFrameAndCopiesPixelsWithOpaqueAlpha() {
        val raw = intArrayOf(2, 2, 0x00112233, 0x00445566, 0x00778899, 0x00AABBCC)
        val frame = LibretroVideoFrame.fromNativeArray(raw)

        assertEquals(2, frame?.width)
        assertEquals(2, frame?.height)
        assertArrayEquals(
            intArrayOf(0xFF112233.toInt(), 0xFF445566.toInt(), 0xFF778899.toInt(), 0xFFAABBCC.toInt()),
            frame?.pixels
        )
        assertNotSame(raw, frame?.pixels)
        assertEquals(0x00112233, raw[2])
    }

    @Test
    fun preservesExistingOpaqueAlpha() {
        val frame = LibretroVideoFrame.fromNativeArray(intArrayOf(1, 1, 0xFF123456.toInt()))
        assertArrayEquals(intArrayOf(0xFF123456.toInt()), frame?.pixels)
    }

    @Test
    fun rejectsNullAndShortArrays() {
        assertNull(LibretroVideoFrame.fromNativeArray(null))
        assertNull(LibretroVideoFrame.fromNativeArray(intArrayOf(2)))
    }

    @Test
    fun rejectsInvalidDimensions() {
        assertNull(LibretroVideoFrame.fromNativeArray(intArrayOf(0, 2)))
        assertNull(LibretroVideoFrame.fromNativeArray(intArrayOf(-1, 2)))
        assertNull(LibretroVideoFrame.fromNativeArray(intArrayOf(1921, 1)))
        assertNull(LibretroVideoFrame.fromNativeArray(intArrayOf(1, 1081)))
    }

    @Test
    fun rejectsTruncatedOrOversizedPixelData() {
        assertNull(LibretroVideoFrame.fromNativeArray(intArrayOf(2, 2, 1, 2, 3)))
        assertNull(LibretroVideoFrame.fromNativeArray(intArrayOf(1, 1, 1, 2)))
    }
}
