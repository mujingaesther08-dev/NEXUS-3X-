# Grille de validation avant intégration d'un moteur

Cette grille doit être remplie pour chaque moteur candidat avant d'ajouter ses binaires ou son code à NEXUS 3X.

## 1. Identité du candidat

- Nom du projet :
- URL du dépôt officiel :
- Version / commit figé :
- Licence principale :
- Licences des sous-modules et dépendances :
- Responsable de la vérification :

## 2. Compatibilité Android

| Vérification | ARM 32 bits | ARM 64 bits | Preuve |
|---|---|---|---|
| Compilation Android documentée | À vérifier | À vérifier | Lien vers documentation/CI |
| Bibliothèques natives produites | À vérifier | À vérifier | Liste des fichiers .so |
| ABI exacte | armeabi-v7a | arm64-v8a | Sortie de compilation |
| Version Android minimale | À vérifier | À vérifier | Documentation |
| API graphique requise | À vérifier | À vérifier | Documentation et test |
| Démarrage sur appareil réel | À vérifier | À vérifier | Rapport de test |

Ne jamais cocher une case sur la base d'une supposition. Une APK installable ne prouve pas que le moteur natif démarre ni qu'un jeu est jouable.

## 3. Validation fonctionnelle

- [ ] Le moteur démarre sans fermer l'application.
- [ ] Un contenu homebrew légal de test est détecté.
- [ ] Le rendu graphique fonctionne.
- [ ] Le son fonctionne ou les limites sont documentées.
- [ ] Les commandes tactiles fonctionnent.
- [ ] Pause, reprise et fermeture fonctionnent.
- [ ] Les journaux de crash sont conservés pour diagnostic.
- [ ] La mémoire et la température sont surveillées pendant un test prolongé.

## 4. Validation juridique

- [ ] Texte de licence lu depuis le dépôt amont.
- [ ] Notices de copyright conservées.
- [ ] Obligations de publication du code source identifiées.
- [ ] Licences des bibliothèques tierces vérifiées.
- [ ] Aucun jeu, firmware, clé ou contenu propriétaire n'est inclus.

## 5. Règle de décision

Un moteur ne peut être marqué « intégré » que si sa licence a été examinée, que ses bibliothèques natives sont présentes pour l'ABI annoncée et qu'un test réel a réussi. Tant que ces conditions ne sont pas remplies, l'état reste « candidat » ou « non disponible ».

## Candidat actuel : Azahar

Le README officiel d'Azahar indique Android 10 ou ultérieur en 64 bits, un Snapdragon 835 ou supérieur, OpenGL ES 3.2 ou Vulkan 1.1 et 2 Go de RAM minimum (4 Go recommandés). Il ne documente donc pas une cible Android ARM 32 bits. NEXUS 3X ne doit pas présenter Azahar comme compatible avec un appareil Android 32 bits.

Source officielle : https://github.com/azahar-emu/azahar#minimum-requirements
