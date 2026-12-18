package com.mutanda.nexus3x.core

import java.io.Closeable
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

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

enum class LibretroManagedSessionState {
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
    var state: LibretroManagedSessionState = LibretroManagedSessionState.IDLE
        private set

    @Volatile
    private var running = false

    @Volatile
    private var disposed = false

    private var gameLoaded = false
    private var coreLoaded = false
    private var frameCallback: ((IntArray) -> Unit)? = null
    @Volatile
    private var loopGeneration = 0L

    @Synchronized
    fun open(corePath: String, gamePath: String, onComplete: (Result<Unit>) -> Unit = {}) {
        if (disposed || state != LibretroManagedSessionState.IDLE) {
            onComplete(Result.failure(IllegalStateException("Une session est déjà active.")))
            return
        }
        state = LibretroManagedSessionState.LOADING_CORE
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
                state = LibretroManagedSessionState.CORE_READY
                state = LibretroManagedSessionState.LOADING_GAME
                check(api.loadGame(privateGameFile.absolutePath)) { "Le cœur a refusé le fichier de jeu." }
                gameLoaded = true
                check(!disposed) { "Ouverture annulée." }
                state = LibretroManagedSessionState.GAME_READY
                safelyNotify(onComplete, Result.success(Unit))
            } catch (error: Exception) {
                releaseNativeResources()
                state = LibretroManagedSessionState.ERROR
                safelyNotify(onComplete, Result.failure(error))
            }
        }
    }

    @Synchronized
    fun start(targetFramesPerSecond: Int = 60, onFrame: (IntArray) -> Unit): Boolean {
        if (disposed || state != LibretroManagedSessionState.GAME_READY && state != LibretroManagedSessionState.PAUSED) return false
        if (targetFramesPerSecond !in 1..240) return false
        frameCallback = onFrame
        val generation = ++loopGeneration
        running = true
        state = LibretroManagedSessionState.RUNNING
        worker.execute {
            val frameDuration = 1_000_000_000L / targetFramesPerSecond
            while (running && !disposed && loopGeneration == generation) {
                val frameStart = System.nanoTime()
                try {
                    if (!api.runFrame()) {
                        running = false
                        state = LibretroManagedSessionState.ERROR
                        break
                    }
                    val frame = api.getVideoFrame()
                    if (frame.isNotEmpty()) {
                        val callback = frameCallback
                        if (callback != null) safelyNotifyFrame(callback, frame)
                    }
                } catch (_: Exception) {
                    running = false
                    state = LibretroManagedSessionState.ERROR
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
            if (!disposed && loopGeneration == generation && state == LibretroManagedSessionState.RUNNING) {
                running = false
                state = LibretroManagedSessionState.PAUSED
            }
        }
        return true
    }

    @Synchronized
    fun pause(): Boolean {
        if (state != LibretroManagedSessionState.RUNNING) return false
        running = false
        loopGeneration++
        state = LibretroManagedSessionState.PAUSED
        return true
    }

    @Synchronized
    override fun close() {
        if (disposed) return
        disposed = true
        running = false
        loopGeneration++
        state = LibretroManagedSessionState.CLOSING
        worker.execute {
            releaseNativeResources()
            state = LibretroManagedSessionState.CLOSED
            worker.shutdown()
        }
    }

    /** Une erreur d'affichage côté application ne doit pas arrêter le cœur. */
    private fun safelyNotifyFrame(callback: (IntArray) -> Unit, frame: IntArray) {
        try {
            callback(frame)
        } catch (_: Exception) {
            // La frame suivante pourra être affichée normalement.
        }
    }

    /** Les callbacks applicatifs ne doivent jamais déclencher le nettoyage du cœur. */
    private fun safelyNotify(callback: (Result<Unit>) -> Unit, result: Result<Unit>) {
        try {
            callback(result)
        } catch (_: Exception) {
            // L'erreur du callback appartient à l'appelant, pas au moteur natif.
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
