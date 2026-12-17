package com.mutanda.nexus3x.core

/**
 * Contrat injectable pour isoler l'orchestration de session des appels JNI.
 * Toutes les opérations potentiellement bloquantes doivent être appelées hors du thread UI.
 */
interface LibretroBackend {
    fun loadCore(absolutePath: String): Int
    fun initialize(): Boolean
    fun loadGame(absolutePath: String): Boolean
    fun runFrame(): Boolean
    fun unloadGame(): Boolean
    fun close(): Boolean
}

object JniLibretroBackend : LibretroBackend {
    override fun loadCore(absolutePath: String) =
        LibretroNativeBridge.nativeLoadCore(absolutePath)

    override fun initialize() = LibretroNativeBridge.nativeInitialize()
    override fun loadGame(absolutePath: String) =
        LibretroNativeBridge.nativeLoadGame(absolutePath)

    override fun runFrame() = LibretroNativeBridge.nativeRunFrame()
    override fun unloadGame() = LibretroNativeBridge.nativeUnloadGame()
    override fun close() = LibretroNativeBridge.nativeClose()
}

enum class LibretroSessionState {
    CLOSED,
    CORE_LOADED,
    INITIALIZED,
    GAME_LOADED
}

/**
 * Gère l'ordre de vie d'un cœur Libretro.
 *
 * Cette classe ne crée pas de thread : son appelant doit exécuter start(), runFrame()
 * et stop() sur un exécuteur de travail. Elle ne choisit ni ne télécharge aucun cœur.
 */
class LibretroSessionController(
    private val backend: LibretroBackend
) {
    var state: LibretroSessionState = LibretroSessionState.CLOSED
        private set

    @Synchronized
    fun start(corePath: String, gamePath: String): Boolean {
        if (state != LibretroSessionState.CLOSED) return false
        require(corePath.isNotBlank()) { "Le chemin du cœur est obligatoire." }
        require(gamePath.isNotBlank()) { "Le chemin du jeu est obligatoire." }

        return try {
            if (backend.loadCore(corePath) <= 0) return false
            state = LibretroSessionState.CORE_LOADED

            if (!backend.initialize()) {
                closeAfterFailedStart()
                return false
            }
            state = LibretroSessionState.INITIALIZED

            if (!backend.loadGame(gamePath)) {
                closeAfterFailedStart()
                return false
            }
            state = LibretroSessionState.GAME_LOADED
            true
        } catch (error: Exception) {
            closeAfterFailedStart()
            throw error
        }
    }

    @Synchronized
    fun runFrame(): Boolean {
        if (state != LibretroSessionState.GAME_LOADED) return false
        return backend.runFrame()
    }

    @Synchronized
    fun stop(): Boolean {
        if (state == LibretroSessionState.CLOSED) return true
        var success = true
        if (state == LibretroSessionState.GAME_LOADED) {
            success = backend.unloadGame() && success
        }
        success = backend.close() && success
        state = LibretroSessionState.CLOSED
        return success
    }

    private fun closeAfterFailedStart() {
        try {
            backend.close()
        } finally {
            state = LibretroSessionState.CLOSED
        }
    }
}
