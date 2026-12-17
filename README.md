# NEXUS 3X

NEXUS 3X est un projet d'application Android orienté émulation Nintendo 3DS, avec Nintendo DS comme objectif secondaire.

## Objectifs

- Une application Android simple avec bibliothèque de jeux et diagnostics.
- Nintendo 3DS en priorité, Nintendo DS ensuite.
- Des cibles 32 bits et 64 bits uniquement lorsque le moteur et toutes ses dépendances natives les prennent réellement en charge.
- Des compilations Android automatisées via GitHub Actions.
- Des informations honnêtes sur les limites matérielles : une APK compilée ne garantit pas que les jeux 3DS fonctionneront sur un appareil donné.

## Limites matérielles importantes

L'itel A06 ciblé par le projet est décrit comme un appareil Android 32 bits avec 2 Go de RAM. C'est une cible très limitée pour l'émulation 3DS. Le projet ne promet donc ni vitesse complète, ni compatibilité avec tous les jeux sur cet appareil.

## Architecture prévue

1. Application Android : bibliothèque, paramètres, permissions, sélecteur de fichiers et diagnostics.
2. Couche d'intégration : adaptateurs isolés pour les moteurs open source dont les licences et prérequis sont compatibles.
3. Compilation native : bibliothèques séparées par ABI, sans inclure silencieusement des binaires incompatibles.
4. Qualité : tests automatisés et essais sur appareils réels.

## Fonctions présentes dans l'application

- Diagnostics de la version Android, des ABI prises en charge et de la mémoire.
- Sélection de plusieurs fichiers avec le sélecteur de documents Android.
- Bibliothèque locale conservée entre les lancements lorsque l'accès persistant est accordé.
- Reconnaissance indicative des extensions 3DS (`.3ds`, `.cia`, `.cxi`, `.3dsx`) et DS (`.nds`).
- Précontrôle des fichiers : extension reconnue, accès lisible et taille non nulle lorsque connue.
- Filtres Tous, 3DS, DS et Autres.
- Effacement confirmé de la liste et des permissions de lecture détenues par l'application, sans supprimer les fichiers originaux.

La catégorie d'un jeu est déduite du nom et de son extension. Le précontrôle vérifie seulement l'accès au document et, si le fournisseur donne cette information, que sa taille n'est pas nulle. Il ne vérifie pas le contenu, l'intégrité, le chiffrement ni la compatibilité du jeu. Les jeux DS peuvent être transmis à melonDS si celui-ci est installé et que le jeu a déjà été ajouté à sa bibliothèque. Aucun moteur 3DS n'est intégré.

## État du développement

La base Android, les contrats d'interface des futurs moteurs et le workflow GitHub Actions sont présents dans le dépôt.

Le workflow est configuré pour exécuter les tests unitaires, construire une APK debug et publier cette APK comme artefact. **La compilation et les tests ne sont considérés comme réussis qu'après vérification d'une exécution verte dans l'onglet Actions.** Le code du workflow ne prouve pas à lui seul qu'une compilation a réussi.

Aucun moteur Nintendo 3DS ou Nintendo DS fonctionnel n'est actuellement intégré. Le projet n'est donc pas encore un émulateur jouable.

## Lancer une compilation

1. Ouvrir l'onglet **Actions** du dépôt GitHub.
2. Sélectionner le workflow **Android build**.
3. Choisir **Run workflow** sur la branche `main`.
4. Attendre la fin de l'exécution et vérifier que les étapes de tests et de compilation sont vertes.
5. Si le workflow réussit, télécharger l'artefact `nexus-3x-debug-apk` depuis cette exécution.

En cas d'échec, consulter les journaux du workflow avant de considérer l'APK comme compilable.

## Tests sur appareil

Consulter [le plan de tests Android](docs/DEVICE_TEST_PLAN.md) pour vérifier la bibliothèque, les permissions, les diagnostics et les essais à effectuer avant toute annonce de compatibilité.

## Licences et fichiers de jeu

Avant toute intégration d'un moteur tiers, vérifier sa licence exacte, les obligations de redistribution et les notices requises. Ne pas ajouter au dépôt de ROM, firmware, clés ou fichiers propriétaires protégés par le droit d'auteur.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Étude du moteur 3DS](docs/3DS_CORE_RESEARCH.md)
- [Liste de contrôle d'intégration](docs/CORE_INTEGRATION_CHECKLIST.md)
- [Feuille de route](docs/ROADMAP.md)
- [Plan de tests sur appareil](docs/DEVICE_TEST_PLAN.md)
