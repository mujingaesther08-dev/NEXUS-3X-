package com.mutanda.nexus3x.core

enum class GamePlatform(val label: String) {
    NINTENDO_3DS("Nintendo 3DS"),
    NINTENDO_DS("Nintendo DS"),
    UNKNOWN("Format non reconnu")
}

data class GameFileInfo(
    val displayName: String,
    val extension: String,
    val platform: GamePlatform
)

/**
 * Reconnaissance indicative par extension uniquement.
 * Elle ne vérifie ni l'intégrité, ni le chiffrement, ni la compatibilité du fichier.
 */
object GameFileClassifier {
    private val nintendo3dsExtensions = setOf("3ds", "cia", "cxi", "3dsx")
    private val nintendoDsExtensions = setOf("nds")

    fun classify(displayName: String): GameFileInfo {
        val cleanName = displayName.trim()
            .substringAfterLast('/')
            .substringAfterLast('\\')
        val extension = cleanName.substringAfterLast('.', "").lowercase()
        val platform = when (extension) {
            in nintendo3dsExtensions -> GamePlatform.NINTENDO_3DS
            in nintendoDsExtensions -> GamePlatform.NINTENDO_DS
            else -> GamePlatform.UNKNOWN
        }
        return GameFileInfo(
            displayName = cleanName.ifBlank { "Fichier sans nom" },
            extension = extension,
            platform = platform
        )
    }
}
