package com.mutanda.nexus3x.core

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.nio.file.Files
import java.security.MessageDigest

class LibretroCoreImporterTest {
    private fun elf(abi: AndroidCoreAbi = AndroidCoreAbi.ARMEABI_V7A): ByteArray {
        val bytes = ByteArray(20)
        bytes[0] = 0x7f
        bytes[1] = 'E'.code.toByte()
        bytes[2] = 'L'.code.toByte()
        bytes[3] = 'F'.code.toByte()
        bytes[4] = abi.elfClass.toByte()
        bytes[5] = 1
        bytes[16] = 3
        bytes[17] = 0
        bytes[18] = (abi.machine and 0xff).toByte()
        bytes[19] = ((abi.machine shr 8) and 0xff).toByte()
        return bytes
    }

    private fun sha(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes)
            .joinToString("") { "%02x".format(it) }

    @Test
    fun copiesCoreWhenChecksumAndAbiMatch() {
        val bytes = elf()
        val dir = Files.createTempDirectory("nexus-cores").toFile()
        try {
            val result = LibretroCoreImporter.copyVerifiedCore(
                ByteArrayInputStream(bytes), dir, "azahar.so", sha(bytes),
                AndroidCoreAbi.ARMEABI_V7A
            )
            assertTrue(result.isFile)
            assertArrayEquals(bytes, result.readBytes())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun rejectsWrongChecksumAndRemovesTemporaryFile() {
        val bytes = elf()
        val dir = Files.createTempDirectory("nexus-cores").toFile()
        try {
            LibretroCoreImporter.copyVerifiedCore(
                ByteArrayInputStream(bytes), dir, "azahar.so", "0".repeat(64),
                AndroidCoreAbi.ARMEABI_V7A
            )
            fail("Une empreinte incorrecte doit être rejetée.")
        } catch (_: java.io.IOException) {
            assertTrue(dir.listFiles().orEmpty().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun rejectsWrongAbiAndRemovesTemporaryFile() {
        val bytes = elf(AndroidCoreAbi.ARM64_V8A)
        val dir = Files.createTempDirectory("nexus-cores").toFile()
        try {
            LibretroCoreImporter.copyVerifiedCore(
                ByteArrayInputStream(bytes), dir, "azahar.so", sha(bytes),
                AndroidCoreAbi.ARMEABI_V7A
            )
            fail("Une bibliothèque ARM64 ne doit pas être acceptée en ARM32.")
        } catch (_: java.io.IOException) {
            assertTrue(dir.listFiles().orEmpty().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun rejectsNonSharedLibraryExtension() {
        val bytes = elf()
        val dir = Files.createTempDirectory("nexus-cores").toFile()
        try {
            LibretroCoreImporter.copyVerifiedCore(
                ByteArrayInputStream(bytes), dir, "game.3ds", sha(bytes),
                AndroidCoreAbi.ARMEABI_V7A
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
        val bytes = elf()
        val dir = Files.createTempDirectory("nexus-cores").toFile()
        try {
            LibretroCoreImporter.copyVerifiedCore(
                ByteArrayInputStream(bytes), dir, "azahar.so", sha(bytes),
                AndroidCoreAbi.ARMEABI_V7A, maxBytes = 10L
            )
            fail("La limite de taille doit être appliquée.")
        } catch (_: java.io.IOException) {
            assertTrue(dir.listFiles().orEmpty().isEmpty())
        } finally {
            dir.deleteRecursively()
        }
    }
}
