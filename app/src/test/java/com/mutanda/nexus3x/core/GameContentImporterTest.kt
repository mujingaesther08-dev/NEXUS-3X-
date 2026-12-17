package com.mutanda.nexus3x.core

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.File
import java.io.IOException
import java.nio.file.Files

class GameContentImporterTest {
    @Test
    fun importsBytesIntoPrivateDirectory() {
        val directory = Files.createTempDirectory("nexus-import-test").toFile()
        val bytes = byteArrayOf(1, 2, 3, 4)
        try {
            val result = GameContentImporter.copyToPrivateStorage(
                ByteArrayInputStream(bytes), directory, "pokemon.nds"
            )
            assertTrue(result.isFile)
            assertArrayEquals(bytes, result.readBytes())
            assertTrue(result.name.endsWith(".nds"))
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun avoidsOverwritingExistingFile() {
        val directory = Files.createTempDirectory("nexus-import-test").toFile()
        try {
            File(directory, "game.3ds").writeBytes(byteArrayOf(9))
            val result = GameContentImporter.copyToPrivateStorage(
                ByteArrayInputStream(byteArrayOf(1, 2)), directory, "game.3ds"
            )
            assertTrue(result.name == "game (2).3ds")
            assertArrayEquals(byteArrayOf(9), File(directory, "game.3ds").readBytes())
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun rejectsFilesAboveLimitAndCleansTemporaryFile() {
        val directory = Files.createTempDirectory("nexus-import-test").toFile()
        try {
            try {
                GameContentImporter.copyToPrivateStorage(
                    ByteArrayInputStream(byteArrayOf(1, 2, 3)), directory, "large.nds", 2
                )
                throw AssertionError("Expected IOException")
            } catch (_: IOException) {
                assertTrue(directory.listFiles().orEmpty().isEmpty())
            }
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun rejectsEmptyContent() {
        val directory = Files.createTempDirectory("nexus-import-test").toFile()
        try {
            try {
                GameContentImporter.copyToPrivateStorage(
                    ByteArrayInputStream(byteArrayOf()), directory, "empty.nds"
                )
                throw AssertionError("Expected IOException")
            } catch (_: IOException) {
                assertTrue(directory.listFiles().orEmpty().isEmpty())
            }
        } finally {
            directory.deleteRecursively()
        }
    }

    @Test
    fun sanitizesPathComponentsFromDisplayName() {
        val directory = Files.createTempDirectory("nexus-import-test").toFile()
        try {
            val result = GameContentImporter.copyToPrivateStorage(
                ByteArrayInputStream(byteArrayOf(7)), directory, "../../unsafe name.nds"
            )
            assertFalse(result.name.contains('/'))
            assertFalse(result.name.contains(' '))
        } finally {
            directory.deleteRecursively()
        }
    }
}
