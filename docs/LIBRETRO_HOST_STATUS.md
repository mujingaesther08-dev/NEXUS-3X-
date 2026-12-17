# Hôte Libretro NEXUS 3X — première tranche JNI

## Éléments présents dans le dépôt

- `LibretroNativeBridge.kt` expose le chargement/initialisation du cœur, le chargement/déchargement d'un contenu local, l'exécution d'une frame, la lecture vidéo/audio, les entrées et la fermeture.
- `libretro_host.cpp` charge une bibliothèque partagée via `dlopen` / `dlsym` et vérifie les symboles Libretro nécessaires à cette tranche.
- Le pont appelle désormais `retro_load_game`, `retro_run` et `retro_unload_game` via des méthodes JNI explicites.
- `nativeRunFrame()` doit être appelé depuis un thread de travail, jamais depuis le thread UI.
- Le contenu est transmis au cœur sous forme de chemin de fichier local. La copie des URI Android SAF vers un fichier local géré par l'application reste à développer.
- CMake construit `libnexus_libretro_host.so`.
- Gradle cible `armeabi-v7a` et `arm64-v8a` pour le pont NEXUS, avec NDK 29.0.14206865 et CMake 3.30.3.
- `LibretroVideoFrame.kt` valide les dimensions et convertit le canal XRGB en alpha opaque pour Android.
- `LibretroVideoFrameTest.kt` couvre les tableaux valides, la conversion alpha, les dimensions invalides et les données tronquées.
- `LibretroVideoView.kt` peut afficher une image validée en conservant ses proportions.

## Limites actuelles — très importantes

Cette tranche est une **base technique expérimentale**, pas encore un émulateur utilisable :

- aucun cœur Azahar n'est livré dans l'APK ;
- les méthodes JNI de chargement de contenu et d'exécution d'une frame ne sont pas encore appelées depuis l'interface NEXUS ;
- il n'existe pas encore de boucle d'émulation cadencée, de pause/reprise ni de gestion du cycle de vie ;
- les commandes d'environnement Libretro sont très limitées ; les informations système et AV, les répertoires système et sauvegarde et d'autres commandes nécessaires ne sont pas encore gérés ;
- la vue `LibretroVideoView` n'est pas raccordée à un cœur en exécution ni à l'écran principal ;
- les échantillons audio sont stockés, mais aucun lecteur Android `AudioTrack` n'est connecté ;
- les commandes tactiles et le rendu simultané des deux écrans 3DS ne sont pas encore intégrés ;
- aucun test avec un cœur Libretro de test ni sur appareil réel n'a encore validé l'exécution de jeux.

La compilation du pont NEXUS pour deux ABI ne signifie pas qu'un cœur 3DS existe pour ces deux architectures. Le cœur Azahar Android audité précédemment est ARM64 ; aucune version ARM32 fonctionnelle n'est validée à ce stade.

Le chargement d'une bibliothèque native exécute du code dans le processus de l'application. Ne pas charger de bibliothèque provenant d'une source inconnue.

## Étapes suivantes

1. Vérifier CI et corriger les erreurs de compilation/tests.
2. Ajouter un cœur Libretro de test minimal contrôlé afin de valider les callbacks et le cycle load/run/unload sans jeu commercial ni firmware.
3. Copier proprement un jeu choisi via Android SAF vers un fichier local privé, avec limites d'espace et suppression contrôlée.
4. Compléter les commandes d'environnement, les informations système/AV et la gestion des répertoires.
5. Créer une boucle d'émulation sur thread dédié, avec cadence, pause, reprise et arrêt sûrs.
6. Raccorder la vidéo à la vue Android et l'audio à `AudioTrack`, puis ajouter les commandes tactiles et le rendu double écran 3DS.
7. Étudier l'intégration d'un cœur Azahar ARM64 après audit de licence, provenance et dépendances.
8. Étudier séparément une solution ARM32 ; ne pas promettre la compatibilité 3DS sur l'itel A06 avant des essais réels.
