package com.mutanda.nexus3x.core

/**
 * Traduit les événements de cycle de vie de l'interface en actions de session.
 *
 * Cette classe reste indépendante d'Android afin d'être testable. L'Activity
 * devra l'appeler depuis onStop() et onDestroy() lorsqu'une vraie session sera
 * raccordée à l'interface.
 */
class LibretroLifecycleAdapter(
    private val session: LibretroSessionManager
) {
    /** Met en pause uniquement une session en cours lorsque l'application quitte l'écran. */
    fun onAppBackgrounded(): Boolean {
        return if (session.state == LibretroManagedSessionState.RUNNING) {
            session.pause()
        } else {
            false
        }
    }

    /**
     * Reprend une session mise en pause lorsque l'application revient au premier plan.
     * L'appelant fournit le callback qui transmettra les images vers l'interface.
     */
    fun onAppForegrounded(
        targetFramesPerSecond: Int = 60,
        onFrame: (IntArray) -> Unit
    ): Boolean {
        if (session.state != LibretroManagedSessionState.PAUSED) return false
        return session.start(targetFramesPerSecond, onFrame)
    }

    /** Demande la fermeture ordonnée de la session à la destruction de l'écran propriétaire. */
    fun onOwnerDestroyed() {
        session.close()
    }
}
