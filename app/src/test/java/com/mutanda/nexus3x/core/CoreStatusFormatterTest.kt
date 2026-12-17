package com.mutanda.nexus3x.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreStatusFormatterTest {
    private class FakeCore(override val capabilities: CoreCapabilities) : EmulatorCore {
        override val id = "fake"
        override val displayName = "Moteur test"
        override fun createSession(): CoreSession = error("Not used")
    }

    @Test
    fun reportsWhenNoCoreIsIntegrated() {
        val text = CoreStatusFormatter.format(
            GamePlatform.NINTENDO_3DS,
            emptyList(),
            DeviceProfile(29, listOf("armeabi-v7a"))
        )
        assertTrue(text.contains("aucun moteur intégré"))
    }

    @Test
    fun reportsMatchingDeclaredRequirementsWithoutPromisingPerformance() {
        val core = FakeCore(CoreCapabilities(
            supportsNintendoDS = true,
            supportedAbis = setOf("armeabi-v7a"),
            minimumAndroidApi = 23
        ))
        val text = CoreStatusFormatter.format(
            GamePlatform.NINTENDO_DS,
            listOf(core),
            DeviceProfile(29, listOf("armeabi-v7a"))
        )
        assertTrue(text.contains("1 moteur"))
        assertTrue(text.contains("performances restent à tester"))
    }

    @Test
    fun reportsReasonsWhenNoCoreMatches() {
        val core = FakeCore(CoreCapabilities(
            supportsNintendo3DS = true,
            supportedAbis = setOf("arm64-v8a")
        ))
        val text = CoreStatusFormatter.format(
            GamePlatform.NINTENDO_3DS,
            listOf(core),
            DeviceProfile(29, listOf("armeabi-v7a"))
        )
        assertTrue(text.contains("aucun moteur compatible"))
        assertTrue(text.contains("architecture"))
    }

    @Test
    fun rejectsUnknownPlatform() {
        assertEquals(
            "console inconnue : format non reconnu.",
            CoreStatusFormatter.format(
                GamePlatform.UNKNOWN,
                emptyList(),
                DeviceProfile(29, emptyList())
            )
        )
    }
}
