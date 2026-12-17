# Feuille de route technique

## Priorités

### P0 — Fondation Android
- [x] Application Android de base.
- [x] Diagnostic Android, ABI et mémoire.
- [x] Sélection de fichier via le sélecteur Android.
- [x] Identification indicative des extensions de fichiers.
- [x] Précontrôle des fichiers : extension reconnue, accès lisible et taille non nulle si connue (sans analyse du contenu).
- [x] Contrat commun pour les futurs moteurs.
- [x] Évaluateur des prérequis ABI, API Android et console.
- [x] Déclaration des cibles natives ARM32 (`armeabi-v7a`) et ARM64 (`arm64-v8a`) dans Gradle ; présence réelle des bibliothèques natives non vérifiée.
- [x] Exécuter la compilation GitHub Actions : exécution n°57 terminée avec succès.
- [x] Exécuter les tests unitaires dans CI et publier les rapports XML comme artefact.

### P1 — Faisabilité du moteur 3DS
- [x] Identifier Azahar comme candidat open source à étudier.
- [x] Documenter que ses prérequis Android officiels sont 64 bits, Android 10+, Snapdragon 835 ou mieux et GPU OpenGL ES 3.2 ou Vulkan 1.1.
- [ ] Auditer une révision amont précise, ses sous-modules, dépendances et licences (recherche documentaire effectuée, audit d'intégration non terminé).
- [ ] Préparer une variante expérimentale ARM64 uniquement après validation de l'audit.
- [ ] Mesurer le démarrage et les performances sur un appareil 64 bits réel.
- [ ] Étudier séparément une voie ARM32 si un moteur maintenu et documenté est identifié.

### P2 — Expérience utilisateur
- [x] Bibliothèque locale des jeux avec nom et catégorie détectée par extension (sans validation du contenu).
- [x] Filtres Tous / Nintendo 3DS / Nintendo DS / Autres.
- [ ] Paramètres de commandes tactiles.
- [ ] Paramètres graphiques adaptés aux capacités détectées.
- [x] Messages clairs lorsque le moteur ou l'ABI n'est pas disponible.
- [x] Bloquer le transfert DS si le document est inaccessible ou vide (si la taille est fournie).
- [x] Effacement de la bibliothèque avec confirmation, sans supprimer les fichiers originaux.

### P3 — Qualité et distribution
- [ ] Tests de stabilité prolongés.
- [ ] Vérification des sauvegardes et de leur intégrité.
- [ ] Vérification des licences et notices dans chaque APK.
- [ ] Publication d'APK uniquement après compilation CI réussie et tests réels.

## Cibles matérielles

| Cible | Objectif | État |
|---|---|---|
| Android 64 bits moderne | Étudier et tester le moteur 3DS | Candidat, non intégré |
| Android 32 bits / itel A06 | Garder une application légère et rechercher un moteur compatible | Compatibilité 3DS non démontrée |
| Nintendo DS | Étudier un moteur distinct | Non intégré |

## Règles de communication

- « APK compilée » signifie uniquement que l'application Android a été construite.
- « Moteur intégré » signifie que les bibliothèques natives et l'adaptateur sont présents.
- « Jeu lancé » signifie qu'un test sur appareil réel a réussi.
- « Compatible » doit toujours être associé à un appareil, une version, une configuration et un résultat de test.

## Dernière validation CI

- Exécution GitHub Actions : [Android build n°57](https://github.com/mujingaesther08-dev/NEXUS-3X-/actions/runs/50117689442).
- Commit testé : `74a359a938b9c91c8e0dff29b2a11a16eca13a21`.
- Résultat final : `success`.
- Étapes vérifiées : tests unitaires, publication des rapports XML, compilation APK debug, vérification que l'APK existe et n'est pas vide, publication de l'artefact `nexus-3x-debug-apk`.
- Cette validation confirme la compilation de l'application actuelle, pas le fonctionnement d'un moteur d'émulation : aucun moteur DS ou 3DS n'est encore intégré.

## Référence officielle

Azahar : https://github.com/azahar-emu/azahar

Le README officiel précise que la version Android nécessite un système 64 bits, Android 10+, un Snapdragon 835 ou supérieur et un GPU OpenGL ES 3.2 ou Vulkan 1.1. Cela exclut toute promesse de support Android 32 bits fondée sur ce candidat.


## Audit de publication Azahar — 17 décembre 2026

- [x] Identifier une référence stable récente : Azahar 2127.1.1.
- [x] Relever l'artefact officiel Libretro Android ARM64 et son SHA-256 publié.
- [x] Distinguer la version Alpha 2128.0 de la référence stable ; ne pas utiliser l'alpha comme base de production.
- [ ] Télécharger et vérifier l'archive, inspecter ses bibliothèques natives et dépendances.
- [ ] Vérifier les obligations GPLv3 et préparer les notices/source correspondantes.
- [ ] Charger le cœur dans un module ARM64 isolé et tester sur un appareil réel.

Détails : [audit des publications Azahar](AZAHAR_RELEASE_AUDIT.md). Cet audit ne constitue pas une intégration du moteur. Aucun cœur 3DS ARM32 n'est confirmé.


## Audit Libretro Azahar 2127.1.1 — résultat technique

- [x] Lire le workflow Libretro de la révision stable 2127.1.1.
- [x] Confirmer que la cible Android du workflow est exclusivement `arm64-v8a`.
- [x] Relever NDK 29.0.14206865, CMake 3.30.3 et la cible `azahar_libretro`.
- [x] Confirmer que l'archive publiée est un cœur Libretro natif, pas une dépendance Gradle/AAR.
- [ ] Télécharger et inspecter le ZIP (contenu, ELF, dépendances, hash local).
- [ ] Concevoir et tester un hôte Libretro Android autonome.
- [ ] Intégrer le cœur uniquement après audit des licences et test de chargement sur ARM64.
- [ ] Réaliser des tests de jeux réels, de rendu double écran, audio, commandes et sauvegardes.

L'architecture requise et les sources amont sont détaillées dans [AZAHAR_RELEASE_AUDIT.md](AZAHAR_RELEASE_AUDIT.md). Aucun moteur n'est encore intégré.


## Première tranche de l'hôte Libretro JNI — 17 décembre 2026

- [x] Ajouter un pont Kotlin/JNI pour charger, initialiser et fermer une bibliothèque native Libretro.
- [x] Vérifier les symboles d'API de base `retro_api_version`, `retro_init`, `retro_deinit`.
- [x] Ajouter la cible CMake `libnexus_libretro_host.so`.
- [x] Configurer Gradle avec NDK 29.0.14206865 et CMake 3.30.3.
- [x] Faire installer les outils natifs par le workflow Android CI.
- [ ] Valider la compilation C++ dans GitHub Actions.
- [ ] Ajouter une bibliothèque Libretro de test minimale et des tests de chargement.
- [ ] Implémenter callbacks vidéo/audio/input/environment et le rendu Android.
- [ ] Intégrer puis tester Azahar ARM64 après audit de licence et de dépendances.
- [ ] Continuer l'étude d'un cœur 3DS ARM32.

Détails et limites : [LIBRETRO_HOST_STATUS.md](LIBRETRO_HOST_STATUS.md). Cette tranche ne charge aucun jeu et ne signifie pas que l'émulation 3DS fonctionne déjà.


## Ponts de données Libretro — 17 décembre 2026

- [x] Copier les images XRGB8888 vers un tampon borné accessible à Kotlin.
- [x] Mettre en file les échantillons audio PCM stéréo avec une limite mémoire.
- [x] Transmettre les états de boutons au callback d'entrée Libretro.
- [ ] Afficher les images dans une Surface Android et traiter le redimensionnement/rotation des écrans.
- [ ] Envoyer l'audio vers AudioTrack avec gestion du débit et de la latence.
- [ ] Créer les contrôles tactiles et mapper les boutons.
- [ ] Ajouter un cœur de test natif pour valider chargement, callbacks et fermeture.
