package com.mutanda.nexus3x.core

import android.content.Context
import android.os.Build
import android.os.Process
import java.io.File
import java.io.InputStream

/** Point d'entrée Android qui impose l'ABI du processus courant. */
object AndroidCoreInstaller {
    fun install(
        context: Context,
        input: InputStream,
        fileName: String,
        trustedSha256: String
    ): File {
        val abi = AndroidCoreAbiSelector.select(
            is64BitProcess = Process.is64Bit(),
            supportedAbis = Build.SUPPORTED_ABIS.toList()
        ) ?: throw IllegalStateException(
            "Aucune ABI native ARM compatible avec ce processus Android n'est disponible."
        )

        val privateCoreDirectory = File(context.filesDir, "cores")
        return LibretroCoreImporter.copyVerifiedCore(
            input = input,
            destinationDirectory = privateCoreDirectory,
            fileName = fileName,
            expectedSha256 = trustedSha256,
            expectedAbi = abi
        )
    }
}
