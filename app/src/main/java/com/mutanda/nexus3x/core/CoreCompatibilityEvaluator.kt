package com.mutanda.nexus3x.core

/** Informations réelles du système Android, fournies par l'application au moment du contrôle. */
data class DeviceProfile(
    val androidApi: Int,
    val supportedAbis: List<String>
)

data class CoreCompatibility(
    val compatible: Boolean,
    val reasons: List<String>
)

/**
 * Vérifie les prérequis déclarés d'un moteur.
 * Ce contrôle ne garantit ni les performances ni la compatibilité de chaque jeu.
 */
object CoreCompatibilityEvaluator {
    fun evaluate(
        core: EmulatorCore,
        platform: GamePlatform,
        device: DeviceProfile
    ): CoreCompatibility {
        val reasons = mutableListOf<String>()
        val supportsPlatform = when (platform) {
            GamePlatform.NINTENDO_3DS -> core.capabilities.supportsNintendo3DS
            GamePlatform.NINTENDO_DS -> core.capabilities.supportsNintendoDS
            GamePlatform.UNKNOWN -> false
        }

        if (!supportsPlatform) {
            reasons += when (platform) {
                GamePlatform.NINTENDO_3DS -> "Ce moteur ne déclare pas la prise en charge de Nintendo 3DS."
                GamePlatform.NINTENDO_DS -> "Ce moteur ne déclare pas la prise en charge de Nintendo DS."
                GamePlatform.UNKNOWN -> "Le format du jeu n'est pas reconnu."
            }
        }

        if (device.androidApi < core.capabilities.minimumAndroidApi) {
            reasons += "Android API ${core.capabilities.minimumAndroidApi} minimum requis."
        }

        val requiredAbis = core.capabilities.supportedAbis
        if (requiredAbis.isEmpty()) {
            reasons += "Les architectures compatibles du moteur ne sont pas renseignées."
        } else if (device.supportedAbis.none { it in requiredAbis }) {
            reasons += "Aucune architecture native compatible avec ce moteur n'est disponible."
        }

        return CoreCompatibility(
            compatible = reasons.isEmpty(),
            reasons = reasons
        )
    }
}
