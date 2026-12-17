package com.mutanda.nexus3x.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CoreCompatibilityEvaluatorTest {
    private class FakeCore(
        override val capabilities: CoreCapabilities
    ) : EmulatorCore {
        override val id = "test-core"
        override val displayName = "Test Core"
        override fun createSession(): CoreSession = error("Not used in compatibility tests")
    }

    @Test
    fun acceptsMatchingPlatformApiAnd32BitAbi() {
        val core = FakeCore(
            CoreCapabilities(
                supportsNintendo3DS = true,
                supportedAbis = setOf("armeabi-v7a"),
                minimumAndroidApi = 23
            )
        )
        val result = CoreCompatibilityEvaluator.evaluate(
            core,
            GamePlatform.NINTENDO_3DS,
            DeviceProfile(androidApi = 29, supportedAbis = listOf("armeabi-v7a"))
        )
        assertTrue(result.compatible)
        assertTrue(result.reasons.isEmpty())
    }

    @Test
    fun rejectsMissing32BitAbi() {
        val core = FakeCore(
            CoreCapabilities(
                supportsNintendo3DS = true,
                supportedAbis = setOf("arm64-v8a")
            )
        )
        val result = CoreCompatibilityEvaluator.evaluate(
            core,
            GamePlatform.NINTENDO_3DS,
            DeviceProfile(androidApi = 29, supportedAbis = listOf("armeabi-v7a"))
        )
        assertFalse(result.compatible)
    }

    @Test
    fun rejectsUnsupportedPlatform() {
        val core = FakeCore(
            CoreCapabilities(
                supportsNintendoDS = true,
                supportedAbis = setOf("armeabi-v7a")
            )
        )
        val result = CoreCompatibilityEvaluator.evaluate(
            core,
            GamePlatform.NINTENDO_3DS,
            DeviceProfile(androidApi = 29, supportedAbis = listOf("armeabi-v7a"))
        )
        assertFalse(result.compatible)
    }

    @Test
    fun rejectsAndroidVersionBelowMinimum() {
        val core = FakeCore(
            CoreCapabilities(
                supportsNintendo3DS = true,
                supportedAbis = setOf("armeabi-v7a"),
                minimumAndroidApi = 30
            )
        )
        val result = CoreCompatibilityEvaluator.evaluate(
            core,
            GamePlatform.NINTENDO_3DS,
            DeviceProfile(androidApi = 29, supportedAbis = listOf("armeabi-v7a"))
        )
        assertFalse(result.compatible)
    }
    @Test
    fun rejectsUnknownGameFormat() {
        val core = FakeCore(
            CoreCapabilities(
                supportsNintendo3DS = true,
                supportsNintendoDS = true,
                supportedAbis = setOf("armeabi-v7a")
            )
        )
        val result = CoreCompatibilityEvaluator.evaluate(
            core,
            GamePlatform.UNKNOWN,
            DeviceProfile(androidApi = 29, supportedAbis = listOf("armeabi-v7a"))
        )
        assertFalse(result.compatible)
        assertTrue(result.reasons.any { it.contains("format") })
    }

    @Test
    fun rejectsCoreWithNoDeclaredAbis() {
        val core = FakeCore(
            CoreCapabilities(
                supportsNintendo3DS = true,
                supportedAbis = emptySet()
            )
        )
        val result = CoreCompatibilityEvaluator.evaluate(
            core,
            GamePlatform.NINTENDO_3DS,
            DeviceProfile(androidApi = 29, supportedAbis = listOf("arm64-v8a"))
        )
        assertFalse(result.compatible)
        assertTrue(result.reasons.any { it.contains("architectures") })
    }

    @Test
    fun reportsAllMissingRequirementsTogether() {
        val core = FakeCore(
            CoreCapabilities(
                supportsNintendoDS = true,
                supportedAbis = emptySet(),
                minimumAndroidApi = 35
            )
        )
        val result = CoreCompatibilityEvaluator.evaluate(
            core,
            GamePlatform.NINTENDO_3DS,
            DeviceProfile(androidApi = 23, supportedAbis = listOf("armeabi-v7a"))
        )
        assertFalse(result.compatible)
        assertTrue(result.reasons.size >= 3)
    }

}
