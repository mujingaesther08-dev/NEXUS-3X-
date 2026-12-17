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
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.text.format.Formatter
import com.mutanda.nexus3x.core.GameFileClassifier
import com.mutanda.nexus3x.core.GameContentImporter
import com.mutanda.nexus3x.core.GameFileInfo
import com.mutanda.nexus3x.core.GamePlatform
import com.mutanda.nexus3x.core.GamePreflightValidator
import com.mutanda.nexus3x.core.CoreRegistry
import com.mutanda.nexus3x.core.CoreStatusFormatter
import com.mutanda.nexus3x.core.DeviceProfile

class MainActivity : Activity() {
    private lateinit var selectionStatus: TextView
    private lateinit var libraryContent: LinearLayout
    private val libraryEntries = linkedMapOf<String, LibraryEntry>()
    private var activeFilter: GamePlatform? = null

    private data class LibraryEntry(
        val uri: Uri,
        val fileInfo: GameFileInfo,
        val sizeBytes: Long?,
        val localFile: java.io.File? = null
    )

    private data class DocumentMetadata(
        val displayName: String?,
        val sizeBytes: Long?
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

        libraryContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, 8, 0, 16)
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

    private fun launchDsGame(entry: LibraryEntry) {
        val preflight = GamePreflightValidator.validate(
            entry.fileInfo.platform,
            canReadGameFile(entry.uri),
            entry.sizeBytes
        )
        if (preflight != com.mutanda.nexus3x.core.GamePreflightStatus.READY) {
            selectionStatus.text = preflight.message
            refreshLibrary()
            return
        }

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

    private fun canReadGameFile(uri: Uri): Boolean {
        return try {
            contentResolver.openAssetFileDescriptor(uri, "r")?.use { true } ?: false
        } catch (_: Exception) {
            false
        }
    }

    /**
     * Prépare une copie locale privée pour le futur appel au pont Libretro.
     * La copie s'effectue hors du thread UI et ne supprime jamais le fichier source.
     */
    private fun prepareGameForCore(entry: LibraryEntry) {
        if (entry.localFile?.isFile == true) {
            selectionStatus.text = "Copie déjà prête : ${entry.localFile.absolutePath}"
            return
        }
        selectionStatus.text = "Copie de ${entry.fileInfo.displayName} en cours…"
        Thread {
            val result = try {
                val source = contentResolver.openInputStream(entry.uri)
                    ?: throw java.io.IOException("Android n'a pas fourni de flux lisible.")
                source.use { input ->
                    GameContentImporter.copyToPrivateStorage(
                        input = input,
                        destinationDirectory = java.io.File(filesDir, "games"),
                        displayName = entry.fileInfo.displayName
                    )
                }
            } catch (error: Exception) {
                runOnUiThread {
                    if (!isFinishing) {
                        selectionStatus.text = "Échec de la copie : ${error.message ?: "erreur inconnue"}"
                    }
                }
                return@Thread
            }
            runOnUiThread {
                if (!isFinishing) {
                    libraryEntries[entry.uri.toString()] = entry.copy(localFile = result)
                    saveLibrary()
                    refreshLibrary()
                    selectionStatus.text =
                        "Copie prête et enregistrée : ${result.absolutePath}. Le moteur n'est pas encore raccordé à ce bouton."
                }
            }
        }.start()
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
            val metadata = queryDocumentMetadata(uri)
            val displayName = metadata?.displayName ?: uri.lastPathSegment ?: "Fichier sans nom"
            val fileInfo = GameFileClassifier.classify(displayName)
            if (libraryEntries.containsKey(uri.toString())) {
                duplicateCount++
            } else {
                libraryEntries[uri.toString()] = LibraryEntry(uri, fileInfo, metadata?.sizeBytes)
                addedCount++
            }
        }

        selectionStatus.text = buildString {
            append("$addedCount fichier(s) ajouté(s) à la bibliothèque.")
            if (duplicateCount > 0) append("\n$duplicateCount doublon(s) ignoré(s).")
            append("\nLa reconnaissance se fait par extension. Les jeux DS peuvent être transmis à melonDS ; le moteur 3DS n'est pas encore intégré.")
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
        libraryEntries.values.mapNotNull { it.localFile }
            .distinctBy { it.absolutePath }
            .forEach { privateCopy ->
                // Ne supprimer que les copies validées dans le dossier privé de l'application.
                if (validatedPrivateGameFile(privateCopy.absolutePath) != null) {
                    privateCopy.delete()
                }
            }
        libraryEntries.clear()
        saveLibrary()
        refreshLibrary()
        selectionStatus.text = "Bibliothèque vidée. Les copies privées ont été supprimées ; les fichiers originaux sont conservés."
    }

    private fun saveLibrary() {
        val json = JSONArray()
        libraryEntries.values.forEach { entry ->
            json.put(JSONObject().apply {
                put("uri", entry.uri.toString())
                put("name", entry.fileInfo.displayName)
                put("sizeBytes", entry.sizeBytes ?: JSONObject.NULL)
                put("localPath", entry.localFile?.absolutePath ?: JSONObject.NULL)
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
        libraryContent.removeAllViews()
        if (libraryEntries.isEmpty()) {
            addLibraryMessage("Ta bibliothèque est vide. Ajoute des fichiers de jeu pour les répertorier ici.")
            return
        }

        val filteredEntries = libraryEntries.values.filter { entry ->
            activeFilter == null || entry.fileInfo.platform == activeFilter
        }
        if (filteredEntries.isEmpty()) {
            addLibraryMessage("Aucun fichier dans cette catégorie. Total : ${libraryEntries.size}.")
            return
        }

        filteredEntries.forEachIndexed { index, entry ->
            val platformLabel = when (entry.fileInfo.platform) {
                GamePlatform.NINTENDO_3DS -> "Nintendo 3DS"
                GamePlatform.NINTENDO_DS -> "Nintendo DS"
                GamePlatform.UNKNOWN -> "Format inconnu"
            }
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(12, 12, 12, 12)
            }
            item.addView(TextView(this).apply {
                text = "${index + 1}. ${entry.fileInfo.displayName}"
                textSize = 16f
            })
            item.addView(TextView(this).apply {
                text = platformLabel
                textSize = 13f
                setPadding(0, 4, 0, 2)
            })
            val isReadable = entry.localFile?.isFile == true || canReadGameFile(entry.uri)
            item.addView(TextView(this).apply {
                val readableSize = (entry.localFile?.takeIf { it.isFile }?.length() ?: entry.sizeBytes)
                    ?.let { Formatter.formatFileSize(this@MainActivity, it) } ?: "Inconnue"
                text = "Taille du fichier : $readableSize"
                textSize = 12f
                setPadding(0, 0, 0, 2)
            })
            if (entry.localFile?.isFile == true) {
                item.addView(TextView(this).apply {
                    text = "Copie privée prête"
                    textSize = 12f
                })
            }
            val preflight = GamePreflightValidator.validate(
                entry.fileInfo.platform,
                isReadable,
                entry.sizeBytes
            )
            item.addView(TextView(this).apply {
                text = preflight.message
                textSize = 12f
                setPadding(0, 0, 0, 6)
            })

            when (entry.fileInfo.platform) {
                GamePlatform.NINTENDO_DS -> {
                    item.addView(Button(this).apply {
                        text = "Préparer une copie locale"
                        isEnabled = preflight == com.mutanda.nexus3x.core.GamePreflightStatus.READY
                        setOnClickListener { prepareGameForCore(entry) }
                    })
                    item.addView(Button(this).apply {
                        text = if (preflight == com.mutanda.nexus3x.core.GamePreflightStatus.READY) "Ouvrir dans melonDS" else "Précontrôle non réussi"
                        isEnabled = preflight == com.mutanda.nexus3x.core.GamePreflightStatus.READY
                        setOnClickListener { launchDsGame(entry) }
                    })
                }
                GamePlatform.NINTENDO_3DS -> {
                    item.addView(Button(this).apply {
                        text = "Préparer une copie locale"
                        isEnabled = preflight == com.mutanda.nexus3x.core.GamePreflightStatus.READY
                        setOnClickListener { prepareGameForCore(entry) }
                    })
                    item.addView(TextView(this).apply {
                        text = "Moteur 3DS non intégré — lancement indisponible"
                        textSize = 13f
                    })
                }
                GamePlatform.UNKNOWN -> item.addView(TextView(this).apply {
                    text = "Format non reconnu — lancement indisponible"
                    textSize = 13f
                })
            }
            libraryContent.addView(item, LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ))
        }

        addLibraryMessage("Affichés : ${filteredEntries.size} / ${libraryEntries.size} fichier(s).")
    }

    private fun addLibraryMessage(message: String) {
        libraryContent.addView(TextView(this).apply {
            text = message
            textSize = 14f
            setPadding(8, 12, 8, 12)
        })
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
                val uri = Uri.parse(uriText)
                val localFile = item.optString("localPath").takeIf { it.isNotBlank() && it != "null" }
                    ?.let(::validatedPrivateGameFile)
                if (uriText !in grantedUris && localFile == null) continue
                val sizeBytes = if (item.has("sizeBytes") && !item.isNull("sizeBytes")) {
                    item.optLong("sizeBytes").takeIf { it >= 0L }
                } else null
                libraryEntries[uriText] = LibraryEntry(
                    uri, GameFileClassifier.classify(name), sizeBytes, localFile
                )
            }
        } catch (_: Exception) {
            // Une préférence endommagée ne doit pas empêcher l'ouverture de l'application.
            libraryEntries.clear()
        }
    }

    /**
     * Accepte uniquement les copies présentes dans le dossier privé games/.
     * Les chemins enregistrés dans les préférences ne sont pas considérés fiables.
     */
    private fun validatedPrivateGameFile(path: String): java.io.File? {
        return try {
            val gamesDirectory = java.io.File(filesDir, "games").canonicalFile
            val candidate = java.io.File(path).canonicalFile
            val prefix = gamesDirectory.path + java.io.File.separator
            candidate.takeIf {
                it.path.startsWith(prefix) && it.isFile && it.canRead()
            }
        } catch (_: java.io.IOException) {
            null
        } catch (_: SecurityException) {
            null
        }
    }

    private fun queryDocumentMetadata(uri: Uri): DocumentMetadata? {
        var cursor: Cursor? = null
        return try {
            cursor = contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null
            )
            if (cursor != null && cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                val displayName = if (nameIndex >= 0) cursor.getString(nameIndex) else null
                val sizeBytes = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    cursor.getLong(sizeIndex).takeIf { it >= 0L }
                } else null
                DocumentMetadata(displayName, sizeBytes)
            } else null
        } catch (_: Exception) {
            // Certains fournisseurs ne renvoient pas toutes les métadonnées.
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
