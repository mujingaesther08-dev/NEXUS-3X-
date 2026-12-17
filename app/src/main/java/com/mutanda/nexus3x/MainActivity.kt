package com.mutanda.nexus3x

import android.app.Activity
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.Intent
import android.content.ActivityNotFoundException
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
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
    private var activeFilter: GamePlatform? = null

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

        val launchDsButton = Button(this).apply {
            text = "Choisir un jeu DS à ouvrir dans melonDS"
            setOnClickListener { chooseDsGameToLaunch() }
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

        val filterRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        listOf(
            "Tous" to null,
            "3DS" to GamePlatform.NINTENDO_3DS,
            "DS" to GamePlatform.NINTENDO_DS,
            "Autres" to GamePlatform.UNKNOWN
        ).forEach { (label, platform) ->
            filterRow.addView(Button(this).apply {
                text = label
                textSize = 11f
                setOnClickListener {
                    activeFilter = platform
                    refreshLibrary()
                }
            }, LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f))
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
        root.addView(launchDsButton)
        root.addView(selectionStatus)
        root.addView(libraryTitle)
        root.addView(Button(this).apply {
            text = "Vider la bibliothèque"
            setOnClickListener { confirmClearLibrary() }
        })
        root.addView(filterRow)
        root.addView(libraryScroll, LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f
        ))
        setContentView(root)

        restoreLibrary()
        refreshLibrary()
    }

    private fun chooseDsGameToLaunch() {
        val dsEntries = libraryEntries.values.filter {
            it.fileInfo.platform == GamePlatform.NINTENDO_DS
        }
        if (dsEntries.isEmpty()) {
            selectionStatus.text = "Aucun jeu Nintendo DS (.nds) dans la bibliothèque."
            return
        }

        val labels = dsEntries.map { it.fileInfo.displayName }.toTypedArray()
        AlertDialog.Builder(this)
            .setTitle("Choisir un jeu Nintendo DS")
            .setItems(labels) { _, which ->
                launchDsGame(dsEntries[which])
            }
            .setNegativeButton("Annuler", null)
            .show()
    }

    private fun launchDsGame(entry: LibraryEntry) {
        val launchIntent = Intent(Intent.ACTION_VIEW).apply {
            setClassName(
                "me.magnum.melonds",
                "me.magnum.melonds.ui.emulator.EmulatorActivity"
            )
            setDataAndType(entry.uri, "*/*")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        try {
            startActivity(launchIntent)
            selectionStatus.text = "Demande envoyée à melonDS pour ${entry.fileInfo.displayName}. Ce jeu doit déjà avoir été analysé dans la bibliothèque melonDS."
        } catch (_: ActivityNotFoundException) {
            selectionStatus.text = "melonDS n'est pas installé ou son activité n'est pas disponible. Installe melonDS Android, puis ajoute ce jeu dans sa bibliothèque."
        } catch (_: SecurityException) {
            selectionStatus.text = "Android n'a pas autorisé l'accès au fichier. Sélectionne à nouveau le jeu depuis le stockage."
        }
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
        saveLibrary()
        refreshLibrary()
    }

    private fun confirmClearLibrary() {
        if (libraryEntries.isEmpty()) {
            selectionStatus.text = "La bibliothèque est déjà vide."
            return
        }
        AlertDialog.Builder(this)
            .setTitle("Vider la bibliothèque ?")
            .setMessage("Les références aux jeux seront retirées de NEXUS 3X. Les fichiers originaux ne seront pas supprimés.")
            .setNegativeButton("Annuler", null)
            .setPositiveButton("Vider") { _, _ -> clearLibrary() }
            .show()
    }

    private fun clearLibrary() {
        val persistedPermissions = contentResolver.persistedUriPermissions
            .filter { permission -> libraryEntries.values.any { it.uri == permission.uri } }
        persistedPermissions.forEach { permission ->
            try {
                contentResolver.releasePersistableUriPermission(
                    permission.uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // La suppression de la liste continue même si un fournisseur refuse la révocation.
            }
        }
        libraryEntries.clear()
        saveLibrary()
        refreshLibrary()
        selectionStatus.text = "Bibliothèque vidée. Les fichiers originaux sont conservés sur ton appareil."
    }

    private fun saveLibrary() {
        val json = JSONArray()
        libraryEntries.values.forEach { entry ->
            json.put(JSONObject().apply {
                put("uri", entry.uri.toString())
                put("name", entry.fileInfo.displayName)
            })
        }
        getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE).edit()
            .putString(PREFERENCES_LIBRARY, json.toString())
            .apply()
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

        val filteredEntries = libraryEntries.values.filter { entry ->
            activeFilter == null || entry.fileInfo.platform == activeFilter
        }
        if (filteredEntries.isEmpty()) {
            libraryContent.text = "Aucun fichier dans cette catégorie.\n\nTotal dans la bibliothèque : ${libraryEntries.size}."
            return
        }

        libraryContent.text = filteredEntries.mapIndexed { index, entry ->
            val platformLabel = when (entry.fileInfo.platform) {
                GamePlatform.NINTENDO_3DS -> "Nintendo 3DS"
                GamePlatform.NINTENDO_DS -> "Nintendo DS"
                GamePlatform.UNKNOWN -> "Format inconnu"
            }
            "${index + 1}. ${entry.fileInfo.displayName}\n   $platformLabel"
        }.joinToString("\n\n") +
            "\n\nAffichés : ${filteredEntries.size} / ${libraryEntries.size} fichier(s).\nLes jeux sont répertoriés, mais aucun ne peut encore être lancé."
    }

    private fun restoreLibrary() {
        val saved = getSharedPreferences(PREFERENCES_NAME, MODE_PRIVATE)
            .getString(PREFERENCES_LIBRARY, null) ?: return
        val grantedUris = contentResolver.persistedUriPermissions
            .filter { it.isReadPermission }
            .map { it.uri.toString() }
            .toSet()
        try {
            val json = JSONArray(saved)
            for (index in 0 until json.length()) {
                val item = json.optJSONObject(index) ?: continue
                val uriText = item.optString("uri")
                val name = item.optString("name", "Fichier sans nom")
                if (uriText !in grantedUris) continue
                val uri = Uri.parse(uriText)
                libraryEntries[uriText] = LibraryEntry(uri, GameFileClassifier.classify(name))
            }
        } catch (_: Exception) {
            // Une préférence endommagée ne doit pas empêcher l'ouverture de l'application.
            libraryEntries.clear()
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        var cursor: Cursor? = null
        return try {
            cursor = contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            if (cursor != null && cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index) else null
            } else null
        } catch (_: Exception) {
            // Un fournisseur de documents défaillant ne doit pas faire planter l'ajout.
            null
        } finally {
            cursor?.close()
        }
    }

    companion object {
        private const val REQUEST_PICK_GAME = 3103
        private const val PREFERENCES_NAME = "nexus3x_library"
        private const val PREFERENCES_LIBRARY = "saved_games_json"
    }
}
