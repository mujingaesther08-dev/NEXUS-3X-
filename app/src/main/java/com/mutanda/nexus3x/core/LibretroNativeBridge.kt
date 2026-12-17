package com.mutanda.nexus3x.core

/**
 * Pont JNI minimal vers l'hôte Libretro natif.
 *
 * Cette première tranche vérifie et charge une bibliothèque Libretro, puis contrôle
 * son API et initialise/ferme le cœur. Elle ne lance pas encore de jeu et ne fournit
 * pas les callbacks vidéo, audio ou contrôleurs.
 */
object LibretroNativeBridge {
    init {
        System.loadLibrary("nexus_libretro_host")
    }

    external fun nativeLoadCore(absolutePath: String): Int
    external fun nativeInitialize(): Boolean
    external fun nativeClose(): Boolean
}
