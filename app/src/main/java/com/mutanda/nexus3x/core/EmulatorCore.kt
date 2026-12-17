package com.mutanda.nexus3x.core

import android.net.Uri

/**
 * Contrat commun pour les futurs moteurs d'émulation.
 * Une implémentation réelle devra être ajoutée et testée avant d'annoncer le support d'une console.
 */
interface EmulatorCore {
    val id: String
    val displayName: String
    val capabilities: CoreCapabilities

    fun createSession(): CoreSession
}

data class CoreCapabilities(
    val supportsNintendo3DS: Boolean = false,
    val supportsNintendoDS: Boolean = false,
    val supportedAbis: Set<String> = emptySet(),
    val minimumAndroidApi: Int = 23
)

interface CoreSession {
    fun loadGame(gameUri: Uri): Result<Unit>
    fun pause(): Result<Unit>
    fun resume(): Result<Unit>
    fun close()
}
