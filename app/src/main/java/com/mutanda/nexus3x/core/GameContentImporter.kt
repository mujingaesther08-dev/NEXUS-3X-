package com.mutanda.nexus3x.core

import java.io.File
import java.io.IOException
import java.io.InputStream

/**
 * Copie un contenu choisi par l'utilisateur vers le stockage privé de l'application.
 * Le flux entrant est fermé après la copie ; le fichier temporaire est supprimé
 * si la copie échoue ou dépasse la limite configurée.
 */
object GameContentImporter {
    const val DEFAULT_MAX_BYTES: Long = 4L * 1024L * 1024L * 1024L
    private const val BUFFER_SIZE = 64 * 1024

    @Throws(IOException::class)
    fun copyToPrivateStorage(
        input: InputStream,
        destinationDirectory: File,
        displayName: String,
        maxBytes: Long = DEFAULT_MAX_BYTES
    ): File {
        require(maxBytes > 0L) { "La limite de taille doit être positive." }
        if (!destinationDirectory.exists() && !destinationDirectory.mkdirs()) {
            throw IOException("Impossible de créer le dossier privé des jeux.")
        }
        if (!destinationDirectory.isDirectory || !destinationDirectory.canWrite()) {
            throw IOException("Le dossier privé des jeux n'est pas accessible en écriture.")
        }

        val safeName = sanitizeFileName(displayName)
        val temporary = File.createTempFile("nexus-import-", ".part", destinationDirectory)
        try {
            var total = 0L
            input.buffered(BUFFER_SIZE).use { source ->
                temporary.outputStream().buffered(BUFFER_SIZE).use { target ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        if (count == 0) continue
                        if (total > maxBytes - count.toLong()) {
                            throw IOException("Fichier trop volumineux : limite de $maxBytes octets.")
                        }
                        target.write(buffer, 0, count)
                        total += count
                    }
                    target.flush()
                }
            }
            if (total == 0L) throw IOException("Le fichier sélectionné est vide.")

            val destination = uniqueDestination(destinationDirectory, safeName)
            if (!temporary.renameTo(destination)) {
                throw IOException("Impossible de finaliser la copie du fichier.")
            }
            return destination
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }

    private fun sanitizeFileName(name: String): String {
        val leaf = name.substringAfterLast('/').substringAfterLast('\\')
        val cleaned = leaf.replace(Regex("[^A-Za-z0-9._-]"), "_")
            .trim('.', '_')
            .take(120)
        return cleaned.ifBlank { "game-content.bin" }
    }

    private fun uniqueDestination(directory: File, name: String): File {
        val original = File(directory, name)
        if (!original.exists()) return original

        val extensionIndex = name.lastIndexOf('.')
        val base = if (extensionIndex > 0) name.substring(0, extensionIndex) else name
        val extension = if (extensionIndex > 0) name.substring(extensionIndex) else ""
        var suffix = 2
        while (true) {
            val candidate = File(directory, "$base ($suffix)$extension")
            if (!candidate.exists()) return candidate
            suffix++
        }
    }
}
