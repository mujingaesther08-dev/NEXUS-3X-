package com.mutanda.nexus3x

import android.app.Activity
import android.os.Bundle
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(28, 28, 28, 28)
        }

        val title = TextView(this).apply {
            text = "NEXUS 3X"
            textSize = 30f
            gravity = Gravity.CENTER
        }

        val status = TextView(this).apply {
            text = "Fondation Android installée\n\nNintendo 3DS : moteur non intégré\nNintendo DS : moteur non intégré\n\nCette version est une base technique, pas encore un émulateur jouable."
            textSize = 16f
            gravity = Gravity.CENTER
            setPadding(0, 24, 0, 0)
        }

        root.addView(title)
        root.addView(status)
        setContentView(root)
    }
}
