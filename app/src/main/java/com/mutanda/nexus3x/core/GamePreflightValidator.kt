package com.mutanda.nexus3x.core

enum class GamePreflightStatus(val message: String) {
    READY("Précontrôle réussi : fichier reconnu et accessible. Contenu non vérifié."),
    UNKNOWN_FORMAT("Format non reconnu : lancement indisponible."),
    FILE_UNAVAILABLE("Fichier inaccessible : sélectionne-le à nouveau."),
    EMPTY_FILE("Fichier vide : lancement bloqué.")
}

/**
 * Contrôle uniquement les métadonnées et l'accès au document.
 * Ne lit pas le contenu et ne valide ni l'intégrité, ni le chiffrement, ni la compatibilité.
 */
object GamePreflightValidator {
    fun validate(
        platform: GamePlatform,
        isReadable: Boolean,
        sizeBytes: Long?
    ): GamePreflightStatus = when {
        platform == GamePlatform.UNKNOWN -> GamePreflightStatus.UNKNOWN_FORMAT
        !isReadable -> GamePreflightStatus.FILE_UNAVAILABLE
        sizeBytes == 0L -> GamePreflightStatus.EMPTY_FILE
        else -> GamePreflightStatus.READY
    }
}
