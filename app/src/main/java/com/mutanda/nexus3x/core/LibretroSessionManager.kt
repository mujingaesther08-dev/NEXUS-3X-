package com.mutanda.nexus3x.core

import java.io.Closeable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean

/** API injectable pour tester le cycle de vie sans charger une bibliothèque JNI. */
interface LibretroCoreApi {
    fun loadCore(path: String): Int
    fun initialize(): Boolean
    fun loadGame(path: String): Boolean
    fun runFrame(): Boolean
    fun getVideoFrame(): IntArray
    fun unloadGame(): Boolean
    fun closeCore(): Boolean
}

enum class LibretroSessionState {
    IDLE, LOADING_CORE, CORE_READY, LOADING_GAME, GAME_READY, RUNNING, PAUSED, CLOSING, ERROR, CLOSED
}

/**
 * Orchestrateur de session Libretro expérimental.
 *
 * Toutes les opérations natives passent par un seul thread de travail. Le callback
 * vidéo est invoqué depuis ce thread : l'interface doit poster l'image sur le thread UI.
 */
class LibretroSessionManager(
    private val api: LibretroCoreApi,
    private val pathPolicy: LibretroPathPolicy,
    private val worker: ExecutorService = Executors.newSingleThreadExecutor()
) : Closeable {
    @Volatile
    var state: LibretroSessionState = LibretroSessionState.IDLE
        private set

    @Volatile
    private var running = false

    @Volatile
    private var disposed = false

    private var gameLoaded = false
    private var coreLoaded = false
    private var frameCallback: ((IntArray) -> Unit)? = null

    @Synchronized
    fun open(corePath: String, gamePath: String, onComplete: (Result<Unit>) -> Unit = {}) {
        if (disposed || state != LibretroSessionState.IDLE && state != LibretroSessionState.CLOSED) {
            onComplete(Result.failure(IllegalStateException("Une session est déjà active.")))
            return
        }
        state = LibretroSessionState.LOADING_CORE
        worker.execute {
            try {
                val trustedCoreFile = pathPolicy.validateCore(corePath)
                val privateGameFile = pathPolicy.validateGame(gamePath)
                check(!disposed) { "Ouverture annulée." }
                check(api.loadCore(trustedCoreFile.absolutePath) != 0) { "Le chargement du cœur Libretro a échoué." }
                coreLoaded = true
                check(!disposed) { "Ouverture annulée." }
                check(api.initialize()) { "L'initialisation du cœur a échoué." }
                check(!disposed) { "Ouverture annulée." }
                state = LibretroSessionState.CORE_READY
                state = LibretroSessionState.LOADING_GAME
                check(api.loadGame(privateGameFile.absolutePath)) { "Le cœur a refusé le fichier de jeu." }
                gameLoaded = true
                check(!disposed) { "Ouverture annulée." }
                state = LibretroSessionState.GAME_READY
                onComplete(Result.success(Unit))
            } catch (error: Exception) {
                releaseNativeResources()
                state = LibretroSessionState.ERROR
                onComplete(Result.failure(error))
            }
        }
    }

    @Synchronized
    fun start(targetFramesPerSecond: Int = 60, onFrame: (IntArray) -> Unit): Boolean {
        if (disposed || state != LibretroSessionState.GAME_READY && state != LibretroSessionState.PAUSED) return false
        if (targetFramesPerSecond !in 1..240) return false
        frameCallback = onFrame
        running = true
        state = LibretroSessionState.RUNNING
        worker.execute {
            val frameDuration = 1_000_000_000L / targetFramesPerSecond
            while (running && !disposed) {
                val frameStart = System.nanoTime()
                try {
                    if (!api.runFrame()) {
                        running = false
                        state = LibretroSessionState.ERROR
                        break
                    }
                    val frame = api.getVideoFrame()
                    if (frame.isNotEmpty()) frameCallback?.invoke(frame)
                } catch (_: Exception) {
                    running = false
                    state = LibretroSessionState.ERROR
                    break
                }
                val remaining = frameDuration - (System.nanoTime() - frameStart)
                if (remaining > 0L) {
                    try {
                        TimeUnit.NANOSECONDS.sleep(remaining)
                    } catch (_: InterruptedException) {
                        Thread.currentThread().interrupt()
                        running = false
                    }
                }
            }
            if (!disposed && state == LibretroSessionState.RUNNING) state = LibretroSessionState.PAUSED
        }
        return true
    }

    @Synchronized
    fun pause(): Boolean {
        if (state != LibretroSessionState.RUNNING) return false
        running = false
        state = LibretroSessionState.PAUSED
        return true
    }

    @Synchronized
    override fun close() {
        if (disposed) return
        disposed = true
        running = false
        state = LibretroSessionState.CLOSING
        worker.execute {
            releaseNativeResources()
            state = LibretroSessionState.CLOSED
            worker.shutdown()
        }
    }

    private fun releaseNativeResources() {
        if (gameLoaded) {
            try { api.unloadGame() } catch (_: Exception) { }
            gameLoaded = false
        }
        if (coreLoaded) {
            try { api.closeCore() } catch (_: Exception) { }
            coreLoaded = false
        }
    }
}
