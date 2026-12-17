# Hôte Libretro NEXUS 3X — première tranche JNI

## Ce qui vient d'être ajouté

Le dépôt contient désormais une première passerelle native expérimentale :
- `LibretroNativeBridge.kt` expose trois opérations JNI : charger, initialiser et fermer un cœur.
- `app/src/main/cpp/libretro_host.cpp` utilise `dlopen` / `dlsym` pour charger une bibliothèque partagée et vérifier les symboles `retro_api_version`, `retro_init` et `retro_deinit`.
- Le pont refuse une bibliothèque qui n'expose pas ces symboles ou qui ne rapporte pas la version d'API Libretro 1.
- CMake construit `libnexus_libretro_host.so`.
- Gradle cible les ABI `armeabi-v7a` et `arm64-v8a`, avec NDK 29.0.14206865 et CMake 3.30.3.
- GitHub Actions installe maintenant ces outils natifs afin que la compilation vérifie aussi le pont JNI.

## Limites actuelles — très importantes

Cette tranche est un **chargeur de cœur minimal**, pas encore un émulateur utilisable :
- aucun cœur Azahar n'est livré dans l'APK ;
- les callbacks vidéo, audio, entrée et environnement sont enregistrés avant `retro_init` ;
- la vidéo XRGB8888 est copiée dans un tampon borné (maximum 1920 × 1080 pixels) récupérable depuis Kotlin ;
- l'audio PCM stéréo est placé dans une file bornée et récupérable par blocs ;
- les états de boutons peuvent être transmis depuis Kotlin au callback d'entrée ;
- le pont n'accepte actuellement que le format de pixel XRGB8888.
- les données vidéo/audio sont accessibles à Kotlin, mais aucun rendu Surface/Canvas ni AudioTrack n'est encore raccordé ;
- les commandes tactiles ne sont pas encore présentées dans l'interface ;
- aucun jeu n'est chargé ou exécuté ;
- aucun rendu des deux écrans 3DS n'est fourni ;
- le cycle de vie Android, les sauvegardes et les contrôleurs ne sont pas connectés ;
- aucun essai sur appareil réel n'a été effectué.

Le chargeur ne doit pas être appelé avec un fichier provenant d'une source inconnue. Le chargement d'une bibliothèque native exécute du code dans le processus de l'application.

## Prochaines étapes techniques

1. Faire réussir la compilation CI avec NDK/CMake et corriger les erreurs éventuelles.
2. Ajouter un test natif contrôlé avec une petite bibliothèque Libretro de test, sans jeu commercial ni firmware.
3. Connecter les tampons aux composants Android Surface/Canvas et AudioTrack, puis ajouter les commandes tactiles ;
4. Compléter les commandes d'environnement requises par le cœur et valider le comportement avec un cœur de test.
4. Créer le rendu Android et la gestion de la surface graphique.
5. Vérifier les obligations de licence et la provenance du cœur Azahar.
6. Charger le cœur Azahar 64 bits uniquement sur un appareil ARM64 réel.
7. Étudier séparément une solution ARM32 ; le cœur Azahar audité est ARM64 uniquement.

## Sécurité

Le chemin de bibliothèque est fourni par l'appelant. Avant toute interface utilisateur de chargement, il faudra restreindre la sélection aux fichiers natifs explicitement vérifiés et gérer les erreurs de chargement sans planter l'application.
