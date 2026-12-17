package com.mutanda.nexus3x

import android.app.Activity
import android.app.ActivityManager
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import android.text.method.ScrollingMovementMethod
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.text.format.Formatter
import com.mutanda.nexus3x.core.GameFileClassifier
import com.mutanda.nexus3x.core.GamePlatform
import com.mutanda.nexus3x.core.CoreRegistry
import com.mutanda.nexus3x.core.CoreStatusFormatter
import com.mutanda.nexus3x.core.DeviceProfile

class MainActivity : Activity() {
    private lateinit var selectionStatus: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 36, 28, 36)
        }

        val title = TextView(this).apply {
            text = "NEXUS 3X"
            textSize = 30f
            gravity = Gravity.CENTER
        }

        val subtitle = TextView(this).apply {
            text = "Diagnostic de l'appareil"
            textSize = 18f
            gravity = Gravity.CENTER
            setPadding(0, 12, 0, 20)
        }

        val memoryInfo = ActivityManager.MemoryInfo()
        (getSystemService(ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(memoryInfo)

        val supportedAbis = Build.SUPPORTED_ABIS.joinToString(", ")
        val abi32 = Build.SUPPORTED_32_BIT_ABIS.joinToString(", ").ifBlank { "Aucune déclarée" }
        val abi64 = Build.SUPPORTED_64_BIT_ABIS.joinToString(", ").ifBlank { "Aucune déclarée" }
        val totalRam = Formatter.formatFileSize(this, memoryInfo.totalMem)
        val availableRam = Formatter.formatFileSize(this, memoryInfo.availMem)
        val deviceProfile = DeviceProfile(
            androidApi = Build.VERSION.SDK_INT,
            supportedAbis = Build.SUPPORTED_ABIS.toList()
        )
        val coreStatus3ds = CoreStatusFormatter.format(
            GamePlatform.NINTENDO_3DS, CoreRegistry.availableCores, deviceProfile
        )
        val coreStatusDs = CoreStatusFormatter.format(
            GamePlatform.NINTENDO_DS, CoreRegistry.availableCores, deviceProfile
        )

        val details = TextView(this).apply {
            text = """
                Android : ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
                ABI détectées : ${supportedAbis.ifBlank { "Non disponibles" }}
                ABI 32 bits : $abi32
                ABI 64 bits : $abi64
                RAM totale : $totalRam
                RAM disponible : $availableRam

                ÉTAT DES MOTEURS
                $coreStatus3ds
                $coreStatusDs

                La compatibilité 3DS dépendra du processeur, du GPU, des pilotes et de la mémoire. La détection des ABI ne garantit pas qu'un jeu fonctionnera.
            """.trimIndent()
            textSize = 15f
            setLineSpacing(6f, 1f)
            movementMethod = ScrollingMovementMethod()
        }

        val chooseButton = Button(this).apply {
            text = "Choisir un fichier de jeu"
            setOnClickListener { openGamePicker() }
        }

        selectionStatus = TextView(this).apply {
            text = "Aucun fichier sélectionné. La sélection ne lance pas encore le jeu."
            textSize = 14f
            setPadding(0, 12, 0, 0)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(details)
        root.addView(chooseButton)
        root.addView(selectionStatus)
        setContentView(root)
    }

    private fun openGamePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
        }
        startActivityForResult(intent, REQUEST_PICK_GAME)
    }

    @Deprecated("Kept compatible with the project's current Android setup")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_PICK_GAME || resultCode != RESULT_OK) return
        val uri: Uri = data?.data ?: return

        val flags = data.flags and
            (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
        try {
            contentResolver.takePersistableUriPermission(uri, flags)
        } catch (_: SecurityException) {
            // Some document providers grant only temporary access.
        }

        val displayName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "Fichier sans nom"
        val fileInfo = GameFileClassifier.classify(displayName)
        val platform = when (fileInfo.platform) {
            GamePlatform.NINTENDO_3DS -> "Format associé à Nintendo 3DS"
            GamePlatform.NINTENDO_DS -> "Format associé à Nintendo DS"
            GamePlatform.UNKNOWN -> "Format non reconnu automatiquement"
        }

        selectionStatus.text = "Fichier sélectionné : ${fileInfo.displayName}\n$platform\nReconnaissance par extension seulement. Aucun moteur n'est encore intégré : le jeu ne peut pas être lancé."
    }

    private fun queryDisplayName(uri: Uri): String? {
        var cursor: Cursor? = null
        return try {
            cursor = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else null
        } finally {
            cursor?.close()
        }
    }

    companion object {
        private const val REQUEST_PICK_GAME = 3103
    }
}
