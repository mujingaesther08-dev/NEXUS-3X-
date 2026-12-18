# Hôte Libretro NEXUS 3X — première tranche JNI

## Éléments présents dans le dépôt

- `LibretroNativeBridge.kt` expose le chargement/initialisation du cœur, le chargement/déchargement d'un contenu local, l'exécution d'une frame, la lecture vidéo/audio, les entrées et la fermeture.
- `libretro_host.cpp` charge une bibliothèque partagée via `dlopen` / `dlsym` et vérifie les symboles Libretro nécessaires à cette tranche.
- Le pont appelle désormais `retro_load_game`, `retro_run` et `retro_unload_game` via des méthodes JNI explicites.
- `nativeRunFrame()` doit être appelé depuis un thread de travail, jamais depuis le thread UI.
- Le contenu est transmis au cœur sous forme de chemin de fichier local. `GameContentImporter` copie les URI Android SAF vers `filesDir/games`, en flux limité et avec un fichier temporaire.
- La bibliothèque propose « Préparer une copie locale » pour les fichiers DS/3DS ; cette action copie le fichier hors du thread UI et affiche son chemin privé.
- `LibretroSessionManager` orchestre le cycle de vie via un backend injectable : chargement du cœur, initialisation, chargement du jeu, boucle de frames cadencée, pause et fermeture. Les appels natifs sont sérialisés sur un thread de travail ; `JniLibretroCoreApi` relie ce gestionnaire au pont JNI. `LibretroPathPolicy` impose que le cœur provienne du dossier privé `filesDir/cores/` et le jeu de `filesDir/games/`. Les chemins canoniques sont contrôlés avant tout appel à `dlopen` ou au cœur. Douze tests du gestionnaire et quatre tests de l'adaptateur (seize au total) couvrent l'ordre d'ouverture, les échecs, la pause, le refus de chemins extérieurs, l'isolation des callbacks d'ouverture et de vidéo, ainsi que le caractère à usage unique du gestionnaire.
- `LibretroLifecycleAdapter` traduit les événements de cycle de vie en pause en arrière-plan, reprise au premier plan avec callback vidéo fourni par l'interface, et fermeture ordonnée lorsque son propriétaire est détruit. Il est indépendant d'Android et possède quatre tests unitaires. Il n'est pas encore appelé par `MainActivity`, car aucun cœur vérifié n'est disponible pour ouvrir une vraie session.\n- CMake construit `libnexus_libretro_host.so`.
- Gradle cible `armeabi-v7a` et `arm64-v8a` pour le pont NEXUS, avec NDK 29.0.14206865 et CMake 3.30.3.
- `LibretroVideoFrame.kt` valide les dimensions et convertit le canal XRGB en alpha opaque pour Android.
- `LibretroVideoFrameTest.kt` couvre les tableaux valides, la conversion alpha, les dimensions invalides et les données tronquées.
- `LibretroVideoView.kt` peut afficher une image validée en conservant ses proportions.

## Limites actuelles — très importantes

Cette tranche est une **base technique expérimentale**, pas encore un émulateur utilisable :

- aucun cœur Azahar n'est livré dans l'APK ;
- le contrôleur de session n'est pas encore appelé depuis l'interface ; le bouton de copie locale ne démarre pas l'émulation ;
- le gestionnaire possède une boucle cadencée et un adaptateur de pause/fermeture, mais l'adaptateur n'est pas encore raccordé à `MainActivity` et aucune session réelle n'est lancée depuis l'interface ;
- les commandes d'environnement Libretro sont très limitées ; les informations système et AV, les répertoires système et sauvegarde et d'autres commandes nécessaires ne sont pas encore gérés ;
- la vue `LibretroVideoView` n'est pas raccordée à un cœur en exécution ni à l'écran principal ;
- les échantillons audio sont stockés, mais aucun lecteur Android `AudioTrack` n'est connecté ;
- les commandes tactiles et le rendu simultané des deux écrans 3DS ne sont pas encore intégrés ;
- aucun test avec un cœur Libretro de test ni sur appareil réel n'a encore validé l'exécution de jeux.

La compilation du pont NEXUS pour deux ABI ne signifie pas qu'un cœur 3DS existe pour ces deux architectures. Le cœur Azahar Android audité précédemment est ARM64 ; aucune version ARM32 fonctionnelle n'est validée à ce stade.

Le chargement d'une bibliothèque native exécute du code dans le processus de l'application. Ne pas charger de bibliothèque provenant d'une source inconnue.

## Étapes suivantes

1. Vérifier les compilations et tests du gestionnaire de session et de la politique de chemins privés, notamment l'isolation des erreurs de rendu UI.
2. Ajouter un cœur Libretro de test minimal contrôlé afin de valider les callbacks et le cycle load/run/unload sans jeu commercial ni firmware.
3. Raccorder le contrôleur à un exécuteur de travail et au cycle de vie Android, avec cadence, pause, reprise et arrêt sûrs.
4. Compléter les commandes d'environnement, les informations système/AV et la gestion des répertoires.
5. Raccorder la vidéo à la vue Android et l'audio à `AudioTrack`, puis ajouter les commandes tactiles et le rendu double écran 3DS.
6. Étudier l'intégration d'un cœur Azahar ARM64 après audit de licence, provenance et dépendances.
7. Étudier séparément une solution ARM32 ; ne pas promettre la compatibilité 3DS sur l'itel A06 avant des essais réels.


## Vérification des cœurs natifs importés

`LibretroCoreImporter` accepte une bibliothèque native `.so` uniquement avec une empreinte SHA-256 attendue de 64 caractères hexadécimaux et une ABI Android explicitement sélectionnée. `ElfCoreValidator` vérifie la signature ELF, le format little-endian, la classe 32/64 bits, le type bibliothèque partagée et le processeur ARM (`armeabi-v7a` ou `arm64-v8a`). La copie est limitée à 256 Mio par défaut, écrite dans un fichier temporaire, puis renommée seulement après les deux validations. Les fichiers vides, trop volumineux, d'extension incorrecte, d'ABI incompatible ou dont l'empreinte diffère sont rejetés et le temporaire est supprimé.

Cette vérification ne prouve pas à elle seule que le fournisseur est digne de confiance : l'empreinte attendue doit venir d'une source officielle vérifiée. L'importateur n'est pas encore relié à l'interface ni au chargement JNI. Cinq tests unitaires couvrent l'empreinte, l'ABI, l'extension et la limite de taille.
