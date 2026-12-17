# Étude du moteur Nintendo 3DS — décision d'intégration

Dernière vérification documentaire : 17 décembre 2026.

## Candidat étudié : Azahar

Azahar est un projet open source d'émulation Nintendo 3DS basé sur Citra. Son dépôt public indique une licence GPL-3.0. Toute réutilisation ou modification doit donc respecter les obligations GPL-3.0, notamment la fourniture des avis de licence et du code source correspondant dans les conditions prévues par cette licence.

Sources officielles :
- Dépôt et README : https://github.com/azahar-emu/azahar
- Licence et changements de licence : https://github.com/azahar-emu/azahar/releases
- Versions publiées : https://github.com/azahar-emu/azahar/releases
- Workflow Android amont : https://github.com/azahar-emu/azahar/blob/master/.github/workflows/build.yml

## Compatibilité Android : blocage pour la cible 32 bits

La documentation du projet annonce pour Android :
- Android 10 ou version ultérieure ;
- système Android 64 bits ;
- processeur de classe Snapdragon 835 ou supérieur ;
- GPU compatible OpenGL ES 3.2 ou Vulkan 1.1 ;
- 2 Go de RAM minimum, 4 Go recommandés.

En conséquence, Azahar ne peut pas être présenté comme moteur compatible avec un Android 32 bits. Les versions Android publiées ne constituent pas une preuve de support ARM 32 bits. La FAQ officielle archivée de Citra précise également que les systèmes 32 bits ne sont pas officiellement prévus/pris en charge. Il ne faut pas tenter de contourner cette limite en renommant ou en copiant des bibliothèques ARM64.

## Audit de la chaîne de compilation Android

Le dépôt amont sépare explicitement sa compilation Android du flux CMake desktop :
- le projet Android se trouve dans `src/android/` ;
- le workflow officiel GitHub Actions initialise les sous-modules récursivement ;
- le workflow installe une version CMake du SDK Android, puis lance le script `.ci/android.sh` ;
- les tâches Gradle Android sont spécifiques aux variantes amont Vanilla et Google Play.

Conséquence pour NEXUS 3X : notre workflow Android actuel, qui compile uniquement l'application Kotlin/Android, ne peut pas compiler Azahar à lui seul. Une intégration réelle exige de récupérer la bonne révision amont avec ses sous-modules, d'étudier le script Android et ses variantes, puis de construire et vérifier les bibliothèques natives pour chaque ABI. Il ne faut pas ajouter une dépendance Gradle fictive ni supposer que le simple ajout d'un fichier .so suffit.

Les assets de publication observés pour une version récente comprennent un paquet Libretro Android explicitement nommé ARM64. Cela ne démontre pas l'existence d'un paquet ARM32. La présence d'un APK Android amont ne prouve pas non plus, à elle seule, que son moteur peut être intégré comme bibliothèque dans notre application.

## Décision pour NEXUS 3X

1. Garder Azahar comme candidat prioritaire pour une variante NEXUS 3X Android 64 bits, sous réserve d'un audit technique et de licence complet.
2. Ne pas annoncer Azahar compatible avec l'itel A06 si celui-ci fonctionne réellement en Android 32 bits.
3. Continuer à détecter et afficher séparément les ABI 32 et 64 bits sur l'appareil.
4. Étudier séparément un moteur 3DS réellement compilable et maintenu pour ARM 32 bits. La recherche documentaire actuelle n'a identifié aucun candidat ARM32 maintenu et officiellement pris en charge ; aucun candidat ARM32 n'est approuvé à ce stade.
5. Avant toute intégration : figer une version amont, vérifier ses sous-modules et dépendances, ses instructions Android/NDK, les bibliothèques natives produites, les licences tierces et les obligations de distribution.
6. Tester sur appareil réel avant d'afficher un statut « compatible ».

## État

Cette note est une étude de faisabilité, pas une intégration. Elle ne démontre pas qu'aucun fork expérimental ARM32 n'existe : elle indique seulement qu'aucun candidat maintenu avec support officiel documenté n'a été validé. NEXUS 3X ne contient toujours aucun moteur 3DS ou DS exécutable. Une APK qui compile ne prouve pas que l'émulation fonctionne.

## Comparaison complémentaire : Borked3DS

Un second projet examiné est Borked3DS :
- Dépôt : https://github.com/Borked3DS/Borked3DS
- Le README décrit un émulateur 3DS expérimental basé sur Citra.
- Ses prérequis Android publiés indiquent également Android 64 bits, avec un GPU OpenGL ES 3.2 ou Vulkan 1.1 et 4 Go de RAM minimum.
- Il ne constitue donc pas une solution ARM32 documentée pour l'itel A06.
- Son caractère expérimental et ses prérequis matériels ne permettent pas de le sélectionner comme moteur de production à ce stade.

Cette comparaison ne prouve pas qu'aucun code ARM32 ancien ou expérimental n'existe. Elle confirme seulement que les deux candidats examinés ici ne fournissent pas de voie Android 32 bits officiellement documentée.

## Tableau de décision actualisé

| Candidat | Android 64 bits | Android 32 bits | Décision actuelle |
|---|---|---|---|
| Azahar | Prérequis publiés ; chaîne Android amont identifiée | Non documenté / non pris en charge officiellement | Candidat à auditer pour ARM64 |
| Borked3DS | Prérequis publiés | Non documenté / non pris en charge officiellement | Non retenu pour la cible ARM32 |
| Moteur ARM32 maintenu | Non identifié | Non identifié | Recherche ouverte |

Sources à consulter avant toute décision :
- Azahar : https://github.com/azahar-emu/azahar
- Borked3DS : https://github.com/Borked3DS/Borked3DS

Aucun code natif de ces projets n'a été copié dans NEXUS 3X. Aucun moteur n'est intégré par cette mise à jour documentaire.


## Recherche élargie : Panda3DS et Mikage (17 décembre 2026)

### Panda3DS / Pandroid

Sources officielles :
- Site de téléchargement : https://panda3ds.com/download.html
- FAQ : https://panda3ds.com/faq.html
- Dépôt : https://github.com/wheremyfoodat/Panda3DS

Constats :
- Le site officiel propose une version Android explicitement étiquetée ARM64.
- La FAQ précise que Pandroid est encore en développement précoce et que compatibilité et performances peuvent varier.
- Le projet est sous GPLv3.
- Aucune version Android ARM32 n'est annoncée dans la matrice officielle consultée.

Décision : candidat à surveiller pour une éventuelle variante ARM64 expérimentale, mais **pas une solution pour l'itel A06 32 bits**. Son état précoce ne permet pas non plus de promettre une bonne compatibilité des jeux.

### Mikage

Sources officielles :
- FAQ : https://mikage.app/faq/
- Site du projet : https://mikage.app/

Constats :
- Mikage est un projet de recherche 3DS avec une édition développeur annoncée.
- La FAQ précise que l'émulateur n'est pas disponible en téléchargement public général et que les exigences matérielles seront annoncées ultérieurement.
- Les informations publiques ne démontrent pas la disponibilité d'un binaire Android ARM32 prêt à intégrer.

Décision : ne pas sélectionner Mikage comme dépendance distribuable de NEXUS 3X tant qu'un accès développeur autorisé, une licence d'intégration claire, les sources nécessaires et une cible ARM32 vérifiable ne sont pas disponibles.

### Citra et Citra MMJ

Les forks historiques peuvent être utiles pour comprendre le code et les anciennes stratégies Android, mais une ancienne APK ou un fork non maintenu ne suffit pas à établir un support ARM32 fiable. Il faut vérifier la configuration ABI exacte, les instructions de compilation actuelles, les dépendances natives et la maintenance du fork choisi. Aucune version Citra/Citra MMJ ARM32 n'est approuvée dans cette étude.

## Tableau de décision après recherche élargie

| Projet | Preuve Android ARM64 | Preuve Android ARM32 maintenue | Décision |
|---|---|---|---|
| Azahar | Oui, documentation et artefact ARM64 | Non identifiée | Candidat ARM64 à auditer |
| Borked3DS | Oui, prérequis Android 64 bits | Non identifiée | Pas pour ARM32 |
| Panda3DS / Pandroid | Oui, téléchargement officiel ARM64 | Non annoncée | Surveiller ARM64 ; pas ARM32 |
| Mikage | Projet Android / édition développeur, pas de binaire public général | Non identifiée | Pas intégrable actuellement |
| Citra MMJ / forks historiques | À vérifier selon chaque fork | Aucune preuve maintenue validée | Non approuvé |

## Conclusion de faisabilité

À cette date, la recherche élargie n'a toujours pas trouvé de moteur Nintendo 3DS Android ARM32 maintenu et officiellement documenté, avec une chaîne de compilation et un binaire vérifiables. Il serait trompeur de promettre que NEXUS 3X pourra exécuter la 3DS sur un Android 32 bits de 2 Go avec les moteurs actuellement validés.

Le travail réaliste est de conserver la compatibilité de l'application avec les appareils ARM32, de poursuivre l'étude d'un cœur ARM32 seulement si une preuve technique apparaît, et de développer séparément une voie ARM64 expérimentale. Le support DS doit faire l'objet d'une étude distincte ; un moteur DS ARM32 pourrait apporter une première fonction d'émulation plus réaliste sur la cible faible, sans garantir la 3DS.
