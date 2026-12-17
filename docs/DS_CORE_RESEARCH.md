# Étude du moteur Nintendo DS — melonDS Android

Dernière vérification documentaire : 17 décembre 2026.

## Candidat étudié

Projet amont : https://github.com/rafaelvcaetano/melonDS-android  
README : https://github.com/rafaelvcaetano/melonDS-android/blob/master/README.md  
Configuration Android : https://github.com/rafaelvcaetano/melonDS-android/blob/master/app/build.gradle.kts  
Licence indiquée par le dépôt : GPL-3.0.

melonDS Android est un port Android du moteur melonDS pour Nintendo DS et DSi. Il constitue une piste beaucoup plus réaliste que la 3DS pour étudier une première fonction d'émulation sur un appareil ancien.

## Preuve ARM32

La configuration Gradle consultée déclare les ABI globales `arm64-v8a` et `x86_64`. Elle ajoute toutefois `armeabi-v7a` pour la variante de publication GitHub (flavor `gitHub`). Cela constitue une preuve de configuration de compilation ARM32 dans ce dépôt amont, mais pas une preuve que chaque révision, dépendance ou appareil fonctionne correctement.

Source à recontrôler avant de figer une révision : `app/build.gradle.kts` du dépôt amont.

## Limite de performance sur les anciens appareils 32 bits

Le README amont avertit que les performances sur les anciens appareils, particulièrement les appareils 32 bits, sont très faibles en raison de l'absence de prise en charge JIT dans ce contexte.

Conséquence pour l'itel A06 (Android 32 bits, 2 Go de RAM déclaré par l'utilisateur) :
- la compatibilité ABI ne garantit pas une vitesse jouable ;
- il faut mesurer les performances sur l'appareil réel ;
- commencer par des tests de démarrage et de homebrew léger ;
- ne pas promettre une compatibilité complète ni une vitesse normale.

## Deux voies possibles pour NEXUS 3X

### A. Intégration native dans NEXUS 3X

Cette voie nécessiterait de construire et maintenir le moteur et toutes ses dépendances natives pour chaque ABI, d'auditer les modifications amont et la GPL-3.0, puis de créer un adaptateur JNI testé. Aucun binaire ni code de melonDS n'est actuellement intégré à NEXUS 3X.

### B. Lancement externe facultatif

Le README melonDS Android documente un lancement depuis un frontend tiers :
- package : `me.magnum.melonds` ;
- activité : `me.magnum.melonds.ui.emulator.EmulatorActivity` ;
- méthode préférée : transmettre l'URI du document du jeu comme données de l'Intent et accorder la permission de lecture ;
- prérequis signalé : le jeu doit déjà avoir été analysé/ajouté dans la bibliothèque de melonDS.

Cette voie ne transforme pas NEXUS 3X en émulateur autonome : melonDS doit être installé séparément, gérer ses propres paramètres et sauvegardes, et accepter le transfert de document sur l'appareil cible. La disponibilité de l'activité et le comportement réel doivent être testés sur la version installée. NEXUS 3X ne doit pas supposer que l'application externe est présente.

## Décision provisoire

- **Candidat DS ARM32 :** melonDS Android, retenu pour un essai de compatibilité documentaire, pas encore approuvé pour intégration.
- **Première étape technique recommandée :** vérifier la présence du package melonDS, tester le transfert d'un URI de fichier DS avec permission de lecture et afficher un message clair si l'application n'est pas installée.
- **Intégration native :** reportée jusqu'à l'audit complet du code source, des sous-modules, des dépendances natives et des obligations GPL-3.0.
- **Test sur itel A06 :** indispensable avant toute promesse de fonctionnement ou de performance.

## État actuel de NEXUS 3X

NEXUS 3X possède une bibliothèque locale et reconnaît l'extension `.nds`, mais aucun moteur DS n'y est intégré et aucun jeu ne peut encore être lancé depuis NEXUS 3X. Cette note est une étude de faisabilité ; elle ne constitue pas une intégration, un test d'émulation ou une validation de compilation.
