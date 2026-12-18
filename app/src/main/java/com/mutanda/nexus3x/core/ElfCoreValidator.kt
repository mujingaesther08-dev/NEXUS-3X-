package com.mutanda.nexus3x.core

import java.io.IOException

enum class AndroidCoreAbi(
    val elfClass: Int,
    val machine: Int
) {
    ARMEABI_V7A(1, 40),
    ARM64_V8A(2, 183)
}

/** Vérifie l'en-tête ELF minimal d'une bibliothèque Android avant son installation. */
object ElfCoreValidator {
    private const val ELF_HEADER_MIN_SIZE = 20
    private const val ET_DYN = 3

    @Throws(IOException::class)
    fun validate(bytes: ByteArray, expectedAbi: AndroidCoreAbi) {
        if (bytes.size < ELF_HEADER_MIN_SIZE) {
            throw IOException("Le fichier est trop court pour être une bibliothèque ELF.")
        }
        if (
            bytes[0] != 0x7f.toByte() ||
            bytes[1] != 'E'.code.toByte() ||
            bytes[2] != 'L'.code.toByte() ||
            bytes[3] != 'F'.code.toByte()
        ) {
            throw IOException("Signature ELF invalide.")
        }

        val elfClass = bytes[4].toInt() and 0xff
        val dataEncoding = bytes[5].toInt() and 0xff
        if (dataEncoding != 1) throw IOException("Seuls les fichiers ELF little-endian sont acceptés.")
        if (elfClass != expectedAbi.elfClass) {
            throw IOException("L'architecture ELF ne correspond pas à l'ABI Android sélectionnée.")
        }

        val type = littleEndian16(bytes, 16)
        val machine = littleEndian16(bytes, 18)
        if (type != ET_DYN) throw IOException("Le fichier ELF n'est pas une bibliothèque partagée.")
        if (machine != expectedAbi.machine) {
            throw IOException("Le processeur ELF ne correspond pas à l'ABI Android sélectionnée.")
        }
    }

    private fun littleEndian16(bytes: ByteArray, offset: Int): Int =
        (bytes[offset].toInt() and 0xff) or
            ((bytes[offset + 1].toInt() and 0xff) shl 8)
}
