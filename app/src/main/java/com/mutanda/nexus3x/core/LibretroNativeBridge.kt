package com.mutanda.nexus3x.core

/**
 * Pont JNI expérimental vers l'hôte Libretro natif.
 *
 * Les données image/audio peuvent être récupérées par l'application hôte.
 * Aucun rendu Android ni sortie audio n'est encore connecté automatiquement.
 */
object LibretroNativeBridge {
    init {
        System.loadLibrary("nexus_libretro_host")
    }

    external fun nativeLoadCore(absolutePath: String): Int
    external fun nativeInitialize(): Boolean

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
