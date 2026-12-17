# Options d'intégration d'un moteur 3DS

Mise à jour : 17 décembre 2026

## Décision actuelle

NEXUS 3X conserve son interface Android et sa bibliothèque de jeux. Aucun moteur 3DS n'est encore intégré. Il ne faut pas ajouter une dépendance native fictive ni afficher un bouton « Jouer » qui prétend lancer une émulation inexistante.

Pour Azahar, la voie à étudier en premier est son cœur Libretro ARM64, mais uniquement pour les appareils 64 bits. Le paquet publié consulté est explicitement nommé `azahar-libretro-android-arm64-v8a`. Aucune archive Android ARM32 équivalente n'a été identifiée dans cette publication. Azahar ne résout donc pas le besoin ARM32 de NEXUS 3X.

## Comparaison des voies possibles

| Voie | Principe | Avantages | Risques / limites | Statut |
|---|---|---|---|---|
| Bibliothèque native + JNI | Charger le moteur dans le processus NEXUS 3X et communiquer via JNI | Expérience intégrée, contrôle de l'affichage et des commandes | Il faut une API native stable, gérer threads, rendu, cycle de vie Android, mémoire et ABI | À étudier |
| Cœur Libretro | Charger un cœur compatible dans un frontend Libretro | Interface standardisée pour jeux, vidéo, audio et commandes | Il faut implémenter l'hôte Libretro ou adopter une base frontend compatible ; vérifier ABI, licence et fonctions Android | Piste ARM64 à auditer |
| Application séparée | Ouvrir une autre application d'émulation avec un Intent Android | Peut éviter d'intégrer immédiatement le code natif | Dépend d'une application installée et d'une interface publique documentée ; transfert d'URI et retour à NEXUS non garantis | Non retenue sans contrat public |

## Ce que les éléments publics permettent d'affirmer

- Azahar publie une application Android autonome et des cœurs Libretro.
- La publication Android Libretro examinée fournit un artefact ARM64 `arm64-v8a`.
- Le dépôt Azahar possède une chaîne de compilation Android dédiée ; elle ne se réduit pas à ajouter le projet Kotlin actuel comme dépendance Gradle.
- Le dépôt actuel NEXUS 3X ne contient pas le code source d'Azahar, de bibliothèque native 3DS, ni de pont JNI opérationnel.

Sources à revalider lors de chaque mise à jour :
- https://github.com/azahar-emu/azahar
- https://github.com/azahar-emu/azahar/releases
- https://github.com/azahar-emu/azahar/blob/master/.github/workflows/libretro.yml

## Architecture cible proposée

1. Garder l'interface, la bibliothèque et les autorisations de fichiers dans le module Android.
2. Définir un adaptateur par moteur, sans exposer les détails JNI ou Libretro à l'interface.
3. Faire vérifier à l'exécution l'ABI réelle, la version Android et les capacités du moteur.
4. Refuser proprement le lancement si le moteur ne correspond pas à l'appareil ; ne jamais tenter de charger une bibliothèque d'une autre ABI.
5. Pour le rendu, prévoir une surface Android dédiée et un cycle de vie explicite : préparation, chargement, démarrage, pause, reprise, arrêt et libération.
6. Garder les fichiers de jeux fournis par l'utilisateur via l'accès document Android ; ne pas inclure de ROM, firmware, clés ou données propriétaires.

## Contrat minimal à obtenir avant le code d'intégration

- Nom et version exacte du cœur.
- Licence et obligations de redistribution complètes.
- ABI Android réellement compilées, avec fichiers `.so` vérifiés.
- API d'initialisation, chargement, commandes, audio, vidéo et arrêt.
- Mode de transfert des URI Android ou des descripteurs de fichiers.
- Règles de thread et de cycle de vie.
- Exemple reproductible de compilation et test sur appareil réel.

## Prochain jalon

Auditer le paquet Libretro Azahar ARM64 (contenu de l'archive, nom du cœur, dépendances et licence), puis décider si NEXUS 3X doit héberger un cœur Libretro ou construire un adaptateur JNI. En parallèle, continuer la recherche d'un moteur 3DS ARM32 maintenu. Aucun choix ARM32 ne doit être annoncé avant preuve de compilation et test sur appareil réel.

## Limite matérielle connue

Le téléphone cible signalé, itel A06 avec Android 32 bits et 2 Go de RAM, ne peut pas utiliser un cœur fourni uniquement pour ARM64. Même avec un moteur compatible ARM32, les performances 3DS ne sont pas garanties et devront être mesurées sur l'appareil.
