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
import android.widget.ScrollView
import android.widget.TextView
import android.text.format.Formatter
import com.mutanda.nexus3x.core.GameFileClassifier
import com.mutanda.nexus3x.core.GameFileInfo
import com.mutanda.nexus3x.core.GamePlatform
import com.mutanda.nexus3x.core.CoreRegistry
import com.mutanda.nexus3x.core.CoreStatusFormatter
import com.mutanda.nexus3x.core.DeviceProfile

class MainActivity : Activity() {
    private lateinit var selectionStatus: TextView
    private lateinit var libraryContent: TextView
    private val libraryEntries = linkedMapOf<String, LibraryEntry>()

    private data class LibraryEntry(
        val uri: Uri,
        val fileInfo: GameFileInfo
    )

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
        }

        val chooseButton = Button(this).apply {
            text = "Ajouter un ou plusieurs jeux"
            setOnClickListener { openGamePicker() }
        }

        selectionStatus = TextView(this).apply {
            text = "Aucun fichier ajouté pour le moment."
            textSize = 14f
            setPadding(0, 12, 0, 16)
        }

        val libraryTitle = TextView(this).apply {
            text = "BIBLIOTHÈQUE LOCALE"
            textSize = 18f
            setPadding(0, 18, 0, 8)
        }

        libraryContent = TextView(this).apply {
            text = "Ta bibliothèque est vide. Ajoute des fichiers de jeu pour les répertorier ici."
            textSize = 14f
            setLineSpacing(5f, 1f)
            movementMethod = ScrollingMovementMethod()
        }

        val libraryScroll = ScrollView(this).apply {
            addView(libraryContent)
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(details)
        root.addView(chooseButton)
        root.addView(selectionStatus)
        root.addView(libraryTitle)
        root.addView(libraryScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)

        restoreLibrary(savedInstanceState)
        refreshLibrary()
    }

    private fun openGamePicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        }
        startActivityForResult(intent, REQUEST_PICK_GAME)
    }

    @Deprecated("Kept compatible with the project's current Android setup")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != REQUEST_PICK_GAME || resultCode != RESULT_OK || data == null) return

        val selectedUris = mutableListOf<Uri>()
        data.clipData?.let { clip ->
            for (index in 0 until clip.itemCount) {
                clip.getItemAt(index).uri?.let(selectedUris::add)
            }
        }
        if (selectedUris.isEmpty()) data.data?.let(selectedUris::add)
        if (selectedUris.isEmpty()) return

        var addedCount = 0
        var duplicateCount = 0
        selectedUris.distinctBy(Uri::toString).forEach { uri ->
            retainReadPermission(uri, data.flags)
            val displayName = queryDisplayName(uri) ?: uri.lastPathSegment ?: "Fichier sans nom"
            val fileInfo = GameFileClassifier.classify(displayName)
            if (libraryEntries.containsKey(uri.toString())) {
                duplicateCount++
            } else {
                libraryEntries[uri.toString()] = LibraryEntry(uri, fileInfo)
                addedCount++
            }
        }

        selectionStatus.text = buildString {
            append("$addedCount fichier(s) ajouté(s) à la bibliothèque.")
            if (duplicateCount > 0) append("\n$duplicateCount doublon(s) ignoré(s).")
            append("\nLa reconnaissance se fait par extension seulement. Aucun moteur n'est encore intégré : les jeux ne peuvent pas être lancés.")
        }
        refreshLibrary()
    }

    private fun retainReadPermission(uri: Uri, resultFlags: Int) {
        val readFlag = resultFlags and Intent.FLAG_GRANT_READ_URI_PERMISSION
        if (readFlag == 0) return
        try {
            contentResolver.takePersistableUriPermission(uri, readFlag)
        } catch (_: SecurityException) {
            // Certains fournisseurs de documents n'accordent qu'un accès temporaire.
        }
    }

    private fun refreshLibrary() {
        if (libraryEntries.isEmpty()) {
            libraryContent.text = "Ta bibliothèque est vide. Ajoute des fichiers de jeu pour les répertorier ici."
            return
        }

        libraryContent.text = libraryEntries.values.mapIndexed { index, entry ->
            val platformLabel = when (entry.fileInfo.platform) {
                GamePlatform.NINTENDO_3DS -> "Nintendo 3DS"
                GamePlatform.NINTENDO_DS -> "Nintendo DS"
                GamePlatform.UNKNOWN -> "Format inconnu"
            }
            "${index + 1}. ${entry.fileInfo.displayName}\n   $platformLabel"
        }.joinToString("\n\n") +
            "\n\nTotal : ${libraryEntries.size} fichier(s).\nLes jeux sont répertoriés, mais aucun ne peut encore être lancé."
    }

    private fun restoreLibrary(state: Bundle?) {
        val uris = state?.getStringArrayList(STATE_LIBRARY_URIS) ?: return
        val names = state.getStringArrayList(STATE_LIBRARY_NAMES) ?: return
        uris.zip(names).forEach { (uriText, name) ->
            val uri = Uri.parse(uriText)
            libraryEntries[uriText] = LibraryEntry(uri, GameFileClassifier.classify(name))
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putStringArrayList(STATE_LIBRARY_URIS, ArrayList(libraryEntries.keys))
        outState.putStringArrayList(
            STATE_LIBRARY_NAMES,
            ArrayList(libraryEntries.values.map { it.fileInfo.displayName })
        )
        super.onSaveInstanceState(outState)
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
        private const val STATE_LIBRARY_URIS = "library_uris"
        private const val STATE_LIBRARY_NAMES = "library_names"
    }
}
