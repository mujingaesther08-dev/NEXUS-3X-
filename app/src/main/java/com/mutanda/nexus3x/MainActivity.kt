package com.mutanda.nexus3x

import android.app.Activity
import android.app.ActivityManager
import android.os.Build
import android.os.Bundle
import android.text.method.ScrollingMovementMethod
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView
import android.text.format.Formatter

class MainActivity : Activity() {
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

        val details = TextView(this).apply {
            text = """
                Android : ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})
                ABI détectées : ${supportedAbis.ifBlank { "Non disponibles" }}
                ABI 32 bits : $abi32
                ABI 64 bits : $abi64
                RAM totale : $totalRam
                RAM disponible au démarrage : $availableRam

                ÉTAT DES MOTEURS
                Nintendo 3DS : non intégré
                Nintendo DS : non intégré

                Cette application est actuellement une base de développement avec diagnostic matériel. Elle ne lance pas encore de jeux.
                La compatibilité 3DS dépendra du processeur, du GPU, des pilotes et de la mémoire. La détection des ABI ne garantit pas qu'un jeu fonctionnera.
            """.trimIndent()
            textSize = 15f
            setLineSpacing(6f, 1f)
            movementMethod = ScrollingMovementMethod()
        }

        root.addView(title)
        root.addView(subtitle)
        root.addView(details)
        setContentView(root)
    }
}
