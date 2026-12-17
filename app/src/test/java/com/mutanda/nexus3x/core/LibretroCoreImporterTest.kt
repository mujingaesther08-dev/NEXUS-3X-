package com.mutanda.nexus3x.core

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files

class LibretroCoreImporterTest {
    private val bytes = byteArrayOf(1, 2, 3)
    private val sha256 = "039058c6f2c0cb492c533b0a4d14ef77cc0f78abccced5287d84a1a2011cfb81"

    @Test
    fun copiesCoreWhenChecksumMatches() {
        val dir = Files.createTempDirectory("nexus-cores").toFile()
        val result = LibretroCoreImporter.copyVerifiedCore(
            ByteArrayInputStream(bytes), dir, "azahar.so", sha256
        )
        assertTrue(result.isFile)
        assertArrayEquals(bytes, result.readBytes())
        dir.deleteRecursively()
    }

    @Test
    fun rejectsWrongChecksumAndRemovesTemporaryFile() {
        val dir = Files.createTempDirectory("nexus-cores").toFile()
        try {
            LibretroCoreImporter.copyVerifiedCore(
                ByteArrayInputStream(bytes), dir, "azahar.so", "0".repeat(64)
            )
            fail("Une empreinte incorrecte doit être rejetée.")
        } catch (_: java.io.IOException) {
            assertTrue(dir.listFiles().orEmpty().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun rejectsNonSharedLibraryExtension() {
        val dir = Files.createTempDirectory("nexus-cores").toFile()
        try {
            LibretroCoreImporter.copyVerifiedCore(
                ByteArrayInputStream(bytes), dir, "game.3ds", sha256
            )
            fail("Une extension non native doit être rejetée.")
        } catch (_: IllegalArgumentException) {
            assertTrue(dir.listFiles().orEmpty().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun enforcesMaximumSize() {
        val dir = Files.createTempDirectory("nexus-cores").toFile()
        try {
            LibretroCoreImporter.copyVerifiedCore(
                ByteArrayInputStream(bytes), dir, "azahar.so", sha256, maxBytes = 2L
            )
            fail("La limite de taille doit être appliquée.")
        } catch (_: java.io.IOException) {
            assertTrue(dir.listFiles().orEmpty().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }
}
