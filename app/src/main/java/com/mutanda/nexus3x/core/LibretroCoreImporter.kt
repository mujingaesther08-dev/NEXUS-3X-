package com.mutanda.nexus3x.core

import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/**
 * Copie un cœur natif seulement si son empreinte SHA-256 correspond à une valeur
 * attendue obtenue depuis une source de confiance. Aucun chargement JNI ici.
 */
object LibretroCoreImporter {
    const val DEFAULT_MAX_BYTES = 256L * 1024L * 1024L

    @Throws(IOException::class, IllegalArgumentException::class)
    fun copyVerifiedCore(
        input: InputStream,
        destinationDirectory: File,
        fileName: String,
        expectedSha256: String,
        expectedAbi: AndroidCoreAbi,
        maxBytes: Long = DEFAULT_MAX_BYTES
    ): File {
        require(expectedSha256.matches(Regex("[0-9a-fA-F]{64}"))) {
            "Une empreinte SHA-256 valide est obligatoire."
        }
        require(maxBytes > 0L) { "La limite de taille doit être positive." }
        val safeName = fileName.substringAfterLast('/').substringAfterLast('\\')
            .replace(Regex("[^A-Za-z0-9._-]"), "_")
            .take(100)
        require(safeName.endsWith(".so", ignoreCase = true) && safeName != ".so") {
            "Le fichier doit être une bibliothèque Android .so."
        }
        if (!destinationDirectory.exists() && !destinationDirectory.mkdirs()) {
            throw IOException("Impossible de créer le dossier privé des cœurs.")
        }
        if (!destinationDirectory.isDirectory || !destinationDirectory.canWrite()) {
            throw IOException("Le dossier privé des cœurs n'est pas accessible en écriture.")
        }

        val temporary = File.createTempFile("core-", ".part", destinationDirectory)
        try {
            val digest = MessageDigest.getInstance("SHA-256")
            var total = 0L
            input.use { source ->
                temporary.outputStream().buffered().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val count = source.read(buffer)
                        if (count < 0) break
                        if (count == 0) continue
                        total += count
                        if (total > maxBytes) throw IOException("Le cœur dépasse la taille maximale autorisée.")
                        digest.update(buffer, 0, count)
                        output.write(buffer, 0, count)
                    }
                }
            }
            if (total == 0L) throw IOException("Le fichier du cœur est vide.")
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actual.equals(expectedSha256, ignoreCase = true)) {
                throw IOException("L'empreinte SHA-256 du cœur ne correspond pas.")
            }
            val elfHeader = ByteArray(20)
            try {
                java.io.DataInputStream(temporary.inputStream().buffered()).use { it.readFully(elfHeader) }
            } catch (_: java.io.EOFException) {
                throw IOException("En-tête ELF incomplet.")
            }
            ElfCoreValidator.validate(elfHeader, expectedAbi)

            val base = File(destinationDirectory, safeName)
            var destination = base
            var suffix = 1
            while (destination.exists()) {
                destination = File(destinationDirectory, "${base.nameWithoutExtension}-$suffix.so")
                suffix++
            }
            if (!temporary.renameTo(destination)) {
                throw IOException("Impossible d'enregistrer le cœur vérifié.")
            }
            return destination
        } catch (error: Exception) {
            temporary.delete()
            throw error
        }
    }
}
