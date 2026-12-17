# Audit des publications Azahar — 17 décembre 2026

## Révisions observées

Les publications officielles consultées le 17 décembre 2026 montrent :
- **2127.1.1** : publication stable du 14 décembre 2026.
- **2128.0 Alpha 1** : publication alpha du 15 décembre 2026. Elle est explicitement annoncée comme instable et destinée aux essais.

Source officielle : https://github.com/azahar-emu/azahar/releases

## Preuve de compilation ARM64

La publication stable 2127.1.1 contient l'archive :
`azahar-libretro-android-arm64-v8a-2127.1.1.zip`

SHA-256 publié par Azahar :
`15d2fbd0832268f5c5ddb978b4a72394825d938e547837e0b620154936a371f0`

Cela constitue une preuve de disponibilité d'un artefact Libretro Android ARM64 pour cette version. Cela ne prouve pas que l'archive est directement intégrable dans NEXUS 3X : il reste à examiner son contenu, ses dépendances, son interface, les bibliothèques partagées et les obligations de licence applicables.

Dans les assets de cette publication consultés, aucun paquet Libretro Android ARM32 n'a été identifié. Ne pas en déduire qu'aucun fork ancien ou expérimental n'existe ; cela signifie seulement qu'aucun artefact ARM32 officiel n'a été validé dans cet audit.

## Décision

1. Figer **2127.1.1** comme référence stable pour le premier audit d'intégration ARM64.
2. Ne pas baser une intégration de production sur 2128.0 Alpha 1.
3. Ne pas intégrer directement l'archive binaire avant inspection de son contenu, de ses dépendances et de sa licence.
4. Ne pas annoncer la compatibilité ARM32 sur la base de cet artefact ARM64.
5. Conserver l'application NEXUS 3X compilable sans moteur lorsque l'ABI du cœur n'est pas disponible.

## Prochaines vérifications obligatoires

- Télécharger l'archive officielle et vérifier son SHA-256.
- Lister les fichiers et identifier le nom exact du cœur partagé.
- Inspecter les dépendances ELF et les bibliothèques Android requises.
- Vérifier la licence exacte du cœur et des dépendances, les notices et la disponibilité du code source correspondant.
- Créer un module d'intégration isolé ARM64 et un test de chargement natif minimal.
- Construire l'APK, puis tester le chargement sur un appareil Android ARM64 réel.
- N'annoncer un jeu fonctionnel qu'après un test réel de lancement, rendu, audio et commandes.

## Conclusion

Aucun moteur 3DS n'est ajouté par cet audit. Il définit une référence stable et une preuve d'artefact ARM64 pour orienter la prochaine expérimentation, sans prétendre que l'émulation est déjà intégrée ou fonctionnelle.


## Audit de la chaîne Libretro Android à la révision 2127.1.1

Le workflow amont exact de cette révision a été consulté :
https://github.com/azahar-emu/azahar/blob/2127.1.1/.github/workflows/libretro.yml

Le job `libretro-android` fixe explicitement :
- ABI cible : `arm64-v8a` uniquement ;
- Android API de compilation : 21 ;
- Android NDK : `29.0.14206865` ;
- CMake : `3.30.3` ;
- option CMake : `-DENABLE_LIBRETRO=ON` ;
- sous-modules Git : initialisation récursive ;
- cible native : `azahar_libretro` ;
- bibliothèque attendue sous `bin/Release/azahar_libretro.*` ;
- empaquetage par `.ci/libretro-pack.sh`.

Script amont d'empaquetage :
https://github.com/azahar-emu/azahar/blob/2127.1.1/.ci/libretro-pack.sh

Ce script crée une archive ZIP contenant la bibliothèque native compilée. Ce paquet est donc un **cœur Libretro**, et non un AAR Android ou un module Gradle prêt à ajouter à NEXUS 3X.

### Conséquences pour l'architecture NEXUS 3X

Une intégration Libretro nécessitera au minimum :
1. un hôte Libretro Android (chargement du cœur, callbacks vidéo/audio/input et cycle de vie) ;
2. un chargement natif contrôlé du fichier partagé pour l'ABI correspondante ;
3. la gestion des chemins système et des fichiers de données nécessaires ;
4. un écran de rendu et la gestion des deux écrans 3DS ;
5. la gestion des permissions, sauvegardes et reprise/fermeture de session ;
6. un audit de licence complet pour le cœur et toutes ses dépendances ;
7. des tests sur un appareil ARM64 réel.

**Décision :** ne pas copier le ZIP dans `jniLibs` et ne pas déclarer le moteur intégré. NEXUS 3X ne possède pas encore l'hôte Libretro. La première tâche d'implémentation est de concevoir et tester cet hôte indépendamment, puis seulement d'y charger le cœur Azahar ARM64. La cible ARM32 reste hors de portée du job amont consulté.

## Correction de date

L'API officielle GitHub indique que la publication stable 2127.1.1 a été publiée le **14 décembre 2026** (et non le 13 décembre). Le fichier ZIP Libretro Android ARM64 publié mesure 12 000 827 octets et son SHA-256 déclaré est celui indiqué plus haut.
