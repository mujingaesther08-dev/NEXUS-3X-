# Audit des publications Azahar — 17 décembre 2026

## Révisions observées

Les publications officielles consultées le 17 décembre 2026 montrent :
- **2127.1.1** : publication stable du 13 décembre 2026.
- **2128.0 Alpha 1** : publication alpha du 15 décembre 2026. Elle est explicitement annoncée comme instable et destinée aux essais.

Source officielle : https://github.com/azahar-emu/azahar/releases

## Preuve de compilation ARM64

La publication stable 2127.1.1 contient l'archive :
`azahar-libretro-android-arm64-v8a-2127.1.1.zip`

SHA-256 publié par Azahar :
`15d2fbd0832268f5c5ddb978b4a72394825d938e547837e0b620154936a371f0`

Cela constitue une preuve de disponibilité d'un artefact Libretro Android ARM64 pour cette version. Cela ne prouve pas que l'archive est directement intégrable dans NEXUS 3X : il reste à examiner son contenu, ses dépendances, son interface, les bibliothèques partagées et les obligations GPLv3.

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
- Vérifier la licence GPLv3, les notices et la disponibilité du code source correspondant.
- Créer un module d'intégration isolé ARM64 et un test de chargement natif minimal.
- Construire l'APK, puis tester le chargement sur un appareil Android ARM64 réel.
- N'annoncer un jeu fonctionnel qu'après un test réel de lancement, rendu, audio et commandes.

## Conclusion

Aucun moteur 3DS n'est ajouté par cet audit. Il définit une référence stable et une preuve d'artefact ARM64 pour orienter la prochaine expérimentation, sans prétendre que l'émulation est déjà intégrée ou fonctionnelle.
