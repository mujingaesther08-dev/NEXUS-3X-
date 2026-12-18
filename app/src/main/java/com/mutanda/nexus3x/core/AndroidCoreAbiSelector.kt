package com.mutanda.nexus3x.core

/**
 * Sélectionne l'ABI native du processus Android, pas seulement celle du matériel.
 * Un appareil ARM64 peut exécuter une application 32 bits.
 */
object AndroidCoreAbiSelector {
    fun select(is64BitProcess: Boolean, supportedAbis: List<String>): AndroidCoreAbi? {
        val required = if (is64BitProcess) {
            "arm64-v8a" to AndroidCoreAbi.ARM64_V8A
        } else {
            "armeabi-v7a" to AndroidCoreAbi.ARMEABI_V7A
        }
        return if (supportedAbis.any { it.equals(required.first, ignoreCase = true) }) {
            required.second
        } else {
            null
        }
    }
}
