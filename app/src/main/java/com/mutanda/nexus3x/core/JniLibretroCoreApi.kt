package com.mutanda.nexus3x.core

/** Adaptateur concret entre le gestionnaire de session et les méthodes JNI. */
object JniLibretroCoreApi : LibretroCoreApi {
    override fun loadCore(path: String): Int = LibretroNativeBridge.nativeLoadCore(path)
    override fun initialize(): Boolean = LibretroNativeBridge.nativeInitialize()
    override fun loadGame(path: String): Boolean = LibretroNativeBridge.nativeLoadGame(path)
    override fun runFrame(): Boolean = LibretroNativeBridge.nativeRunFrame()
    override fun getVideoFrame(): IntArray = LibretroNativeBridge.nativeGetVideoFrame()
    override fun unloadGame(): Boolean = LibretroNativeBridge.nativeUnloadGame()
    override fun closeCore(): Boolean = LibretroNativeBridge.nativeClose()
}
