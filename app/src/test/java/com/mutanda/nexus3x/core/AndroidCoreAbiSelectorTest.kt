package com.mutanda.nexus3x.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AndroidCoreAbiSelectorTest {
    @Test
    fun selectsArm32For32BitProcessEvenOnArm64CapableDevice() {
        assertEquals(
            AndroidCoreAbi.ARMEABI_V7A,
            AndroidCoreAbiSelector.select(
                is64BitProcess = false,
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a")
            )
        )
    }

    @Test
    fun selectsArm64For64BitProcess() {
        assertEquals(
            AndroidCoreAbi.ARM64_V8A,
            AndroidCoreAbiSelector.select(
                is64BitProcess = true,
                supportedAbis = listOf("arm64-v8a", "armeabi-v7a")
            )
        )
    }

    @Test
    fun rejectsUnsupportedProcessAbi() {
        assertNull(
            AndroidCoreAbiSelector.select(
                is64BitProcess = false,
                supportedAbis = listOf("arm64-v8a")
            )
        )
    }
}
