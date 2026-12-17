package com.mutanda.nexus3x.core

/**
 * Pont JNI expérimental vers l'hôte Libretro natif.
 *
 * Les appels nativeRunFrame doivent être exécutés depuis un thread de travail.
 * Le chemin du jeu doit être un chemin de fichier local lisible par l'application.
 */
object LibretroNativeBridge {
    init {
        System.loadLibrary("nexus_libretro_host")
    }

    external fun nativeLoadCore(absolutePath: String): Int
    external fun nativeInitialize(): Boolean

    /** Charge un contenu local après initialisation du cœur. */
    external fun nativeLoadGame(absolutePath: String): Boolean

    /** Exécute une frame. Ne pas appeler depuis le thread UI. */
    external fun nativeRunFrame(): Boolean

    external fun nativeUnloadGame(): Boolean

    /** Retourne [largeur, hauteur, pixels XRGB8888...] ou un tableau vide. */
    external fun nativeGetVideoFrame(): IntArray

    /** Retourne des échantillons PCM stéréo entrelacés (L, R). */
    external fun nativeReadAudioSamples(maxFrames: Int): ShortArray

    /** Met à jour un bouton Libretro (valeur généralement 0 ou 1). */
    external fun nativeSetInputState(
        port: Int,
        device: Int,
        index: Int,
        id: Int,
        value: Int
    )

    external fun nativeClose(): Boolean
}
