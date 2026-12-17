package com.mutanda.nexus3x.core

import org.junit.Assert.assertEquals
import org.junit.Test

class GamePreflightValidatorTest {
    @Test
    fun acceptsRecognizedReadableFileWhenSizeIsKnown() {
        assertEquals(
            GamePreflightStatus.READY,
            GamePreflightValidator.validate(GamePlatform.NINTENDO_3DS, true, 1024L)
        )
    }

    @Test
    fun acceptsReadableFileWhenProviderDoesNotReportSize() {
        assertEquals(
            GamePreflightStatus.READY,
            GamePreflightValidator.validate(GamePlatform.NINTENDO_DS, true, null)
        )
    }

    @Test
    fun rejectsUnknownFormat() {
        assertEquals(
            GamePreflightStatus.UNKNOWN_FORMAT,
            GamePreflightValidator.validate(GamePlatform.UNKNOWN, true, 100L)
        )
    }

    @Test
    fun rejectsUnavailableDocument() {
        assertEquals(
            GamePreflightStatus.FILE_UNAVAILABLE,
            GamePreflightValidator.validate(GamePlatform.NINTENDO_DS, false, 100L)
        )
    }

    @Test
    fun rejectsEmptyFile() {
        assertEquals(
            GamePreflightStatus.EMPTY_FILE,
            GamePreflightValidator.validate(GamePlatform.NINTENDO_DS, true, 0L)
        )
    }
}
