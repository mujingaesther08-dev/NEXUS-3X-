package com.mutanda.nexus3x.core

import org.junit.Assert.assertEquals
import org.junit.Test

class GameFileClassifierTest {
    @Test
    fun recognizesNintendo3dsExtensionsCaseInsensitively() {
        assertEquals(GamePlatform.NINTENDO_3DS, GameFileClassifier.classify("zelda.3DS").platform)
        assertEquals(GamePlatform.NINTENDO_3DS, GameFileClassifier.classify("backup.cia").platform)
        assertEquals(GamePlatform.NINTENDO_3DS, GameFileClassifier.classify("homebrew.3dsx").platform)
    }

    @Test
    fun recognizesNintendoDsFiles() {
        assertEquals(GamePlatform.NINTENDO_DS, GameFileClassifier.classify("pokemon.nds").platform)
    }

    @Test
    fun leavesUnknownExtensionsUnclassified() {
        assertEquals(GamePlatform.UNKNOWN, GameFileClassifier.classify("notes.zip").platform)
        assertEquals(GamePlatform.UNKNOWN, GameFileClassifier.classify("no-extension").platform)
    }

    @Test
    fun keepsOnlyTheFileNameFromAPath() {
        assertEquals("game.nds", GameFileClassifier.classify("folder/subfolder/game.nds").displayName)
    }
}
