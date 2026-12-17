# Étude du moteur Nintendo 3DS — décision d'intégration

Dernière vérification documentaire : 17 décembre 2026.

## Candidat étudié : Azahar

Azahar est un projet open source d'émulation Nintendo 3DS basé sur Citra. Son dépôt public indique une licence GPL-3.0. Toute réutilisation ou modification doit donc respecter les obligations GPL-3.0, notamment la fourniture des avis de licence et du code source correspondant dans les conditions prévues par cette licence.

Sources officielles :
- Dépôt et README : https://github.com/azahar-emu/azahar
- Licence et changements de licence : https://github.com/azahar-emu/azahar/releases
- Versions publiées : https://github.com/azahar-emu/azahar/releases
- FAQ Citra archivée sur les systèmes pris en charge : https://citra.azahar-emu.org/wiki/faq/

## Compatibilité Android : blocage pour la cible 32 bits

La documentation du projet annonce pour Android :
- Android 10 ou version ultérieure ;
- système Android 64 bits ;
- processeur de classe Snapdragon 835 ou supérieur ;
- GPU compatible OpenGL ES 3.2 ou Vulkan 1.1 ;
- 2 Go de RAM minimum, 4 Go recommandés.

En conséquence, Azahar ne peut pas être présenté comme moteur compatible avec un Android 32 bits. Les versions Android publiées ne constituent pas une preuve de support ARM 32 bits. La FAQ officielle archivée de Citra précise également que les systèmes 32 bits ne sont pas officiellement prévus/pris en charge. Il ne faut pas tenter de contourner cette limite en renommant ou en copiant des bibliothèques ARM64.

## Décision pour NEXUS 3X

1. Garder Azahar comme candidat prioritaire pour une variante NEXUS 3X Android 64 bits, sous réserve d'un audit technique et de licence complet.
2. Ne pas annoncer Azahar compatible avec l'itel A06 si celui-ci fonctionne réellement en Android 32 bits.
3. Continuer à détecter et afficher séparément les ABI 32 et 64 bits sur l'appareil.
4. Étudier séparément un moteur 3DS réellement compilable et maintenu pour ARM 32 bits. La recherche documentaire actuelle n'a identifié aucun candidat ARM32 maintenu et officiellement pris en charge ; aucun candidat ARM32 n'est approuvé à ce stade.
5. Avant toute intégration : figer une version amont, vérifier ses sous-modules et dépendances, ses instructions Android/NDK, les bibliothèques natives produites, les licences tierces et les obligations de distribution.
6. Tester sur appareil réel avant d'afficher un statut « compatible ».

## État

Cette note est une étude de faisabilité, pas une intégration. Elle ne démontre pas qu'aucun fork expérimental ARM32 n'existe : elle indique seulement qu'aucun candidat maintenu avec support officiel documenté n'a été validé. NEXUS 3X ne contient toujours aucun moteur 3DS ou DS exécutable. Une APK qui compile ne prouve pas que l'émulation fonctionne.
