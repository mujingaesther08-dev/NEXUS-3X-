# Hôte Libretro NEXUS 3X — première tranche JNI

## Éléments présents dans le dépôt

- `LibretroNativeBridge.kt` expose les opérations JNI de chargement, initialisation, lecture vidéo/audio, mise à jour des entrées et fermeture.
- `app/src/main/cpp/libretro_host.cpp` charge une bibliothèque partagée via `dlopen` / `dlsym` et vérifie les points d'entrée Libretro de base.
- CMake construit `libnexus_libretro_host.so`.
- Gradle cible `armeabi-v7a` et `arm64-v8a` pour le pont NEXUS, avec NDK 29.0.14206865 et CMake 3.30.3.
- `LibretroVideoFrame.kt` valide les dimensions et la longueur des tableaux vidéo JNI avant leur utilisation.
- `LibretroVideoFrameTest.kt` couvre les tableaux valides, les dimensions invalides et les données tronquées.
- `LibretroVideoView.kt` est un composant Android Canvas capable d'afficher une image XRGB8888 validée en conservant ses proportions.

## Limites actuelles — très importantes

Cette tranche est une **base technique expérimentale**, pas encore un émulateur utilisable :

- aucun cœur Azahar n'est livré dans l'APK ;
- aucun jeu n'est chargé et aucune fonction `retro_run()` n'est appelée ;
- les callbacks vidéo, audio, entrée et environnement sont enregistrés avant `retro_init`, mais l'ensemble du contrat Libretro n'est pas implémenté ;
- la vue `LibretroVideoView` existe, mais elle n'est pas encore raccordée à une boucle d'émulation ni à l'écran principal ;
- les échantillons audio sont stockés, mais aucun lecteur Android `AudioTrack` n'est connecté ;
- les commandes tactiles ne sont pas encore présentées dans l'interface ;
- le rendu simultané des deux écrans 3DS, les sauvegardes et le cycle de vie Android ne sont pas gérés ;
- aucun test sur appareil réel n'a été effectué.

La compilation du pont NEXUS pour deux ABI ne signifie pas qu'un cœur 3DS existe pour ces deux architectures. Le cœur Azahar Android audité précédemment est ARM64 ; aucune version ARM32 fonctionnelle n'est validée à ce stade.

Le chargement d'une bibliothèque native exécute du code dans le processus de l'application. Ne pas charger de bibliothèque provenant d'une source inconnue.

## Étapes suivantes

1. Valider la compilation CI et les tests unitaires après chaque changement.
2. Ajouter un cœur Libretro de test minimal contrôlé afin de vérifier les callbacks sans jeu commercial ni firmware.
3. Compléter le cycle Libretro : informations système et AV, chargement/déchargement de contenu, exécution des frames et commandes d'environnement.
4. Raccorder la vidéo à la vue Android et l'audio à `AudioTrack`, avec une gestion correcte des threads et de la pause.
5. Ajouter les commandes tactiles et le rendu adapté aux deux écrans 3DS.
6. Étudier l'intégration d'un cœur Azahar ARM64 après audit de licence, de provenance et de dépendances.
7. Étudier séparément une solution ARM32 ; ne pas promettre la compatibilité 3DS sur le téléphone itel A06 avant des essais réels.

