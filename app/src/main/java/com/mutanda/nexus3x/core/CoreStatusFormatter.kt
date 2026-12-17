package com.mutanda.nexus3x.core

/**
 * Produit un état lisible des moteurs enregistrés pour l'écran d'accueil.
 * « Compatible » signifie uniquement que les prérequis déclarés correspondent.
 */
object CoreStatusFormatter {
    fun format(platform: GamePlatform, cores: List<EmulatorCore>, device: DeviceProfile): String {
        val platformName = when (platform) {
            GamePlatform.NINTENDO_3DS -> "Nintendo 3DS"
            GamePlatform.NINTENDO_DS -> "Nintendo DS"
            GamePlatform.UNKNOWN -> "console inconnue"
        }
        if (platform == GamePlatform.UNKNOWN) return "$platformName : format non reconnu."
        if (cores.isEmpty()) return "$platformName : aucun moteur intégré pour le moment."

        val results = cores.map { core ->
            core to CoreCompatibilityEvaluator.evaluate(core, platform, device)
        }
        val compatible = results.filter { it.second.compatible }
        if (compatible.isNotEmpty()) {
            return "$platformName : ${compatible.size} moteur(s) répond(ent) aux prérequis déclarés. Les performances restent à tester."
        }

        val names = results.joinToString("; ") { (core, result) ->
            "${core.displayName} : ${result.reasons.joinToString(" ")}"
        }
        return "$platformName : aucun moteur compatible. $names"
    }
}
