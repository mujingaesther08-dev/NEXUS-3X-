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
- [ ] Exécuter la compilation GitHub Actions et corriger les erreurs éventuelles.
- [ ] Exécuter les tests unitaires dans CI et vérifier les rapports XML publiés comme artefact.

### P1 — Faisabilité du moteur 3DS
- [x] Identifier Azahar comme candidat open source à étudier.
- [x] Documenter que ses prérequis Android officiels sont 64 bits, Android 10+, Snapdragon 835 ou mieux et GPU OpenGL ES 3.2 ou Vulkan 1.1.
- [ ] Auditer la version amont précise, ses sous-modules, dépendances et licences.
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

## Référence officielle

Azahar : https://github.com/azahar-emu/azahar

Le README officiel précise que la version Android nécessite un système 64 bits, Android 10+, un Snapdragon 835 ou supérieur et un GPU OpenGL ES 3.2 ou Vulkan 1.1. Cela exclut toute promesse de support Android 32 bits fondée sur ce candidat.
