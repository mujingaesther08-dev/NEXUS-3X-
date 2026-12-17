package com.mutanda.nexus3x.core

import java.io.File

/**
 * Autorise uniquement les fichiers réguliers lisibles placés dans les répertoires privés
 * dédiés de l'application. La canonicalisation bloque les traversées ../ et les liens sortants.
 */
class LibretroPathPolicy(
    private val coreDirectory: File,
    private val gameDirectory: File
) {
    fun validateCore(path: String): File = validateInside(path, coreDirectory, "cœur")
    fun validateGame(path: String): File = validateInside(path, gameDirectory, "jeu")

    private fun validateInside(path: String, directory: File, label: String): File {
        require(path.isNotBlank()) { "Chemin du $label absent." }
        val root = directory.canonicalFile
        val candidate = File(path).canonicalFile
        val prefix = root.path + File.separator
        require(candidate.path.startsWith(prefix)) {
            "Le fichier $label doit rester dans le dossier privé prévu."
        }
        require(candidate.isFile && candidate.canRead()) {
            "Le fichier $label est absent ou illisible."
        }
        return candidate
    }
}
