# Plan de tests sur appareil — NEXUS 3X

Ce plan décrit les vérifications à effectuer sur un téléphone Android réel. Une fonction ne doit être déclarée validée qu'après un résultat observé et noté.

## 1. Avant de commencer

Noter pour chaque appareil :
- Modèle exact et version Android.
- ABI de l'appareil (ARM32, ARM64 ou les deux).
- RAM totale et mémoire disponible au lancement.
- Version/commit de NEXUS 3X installé.
- Résultat de la compilation GitHub Actions associée.

Ne pas utiliser de ROM, firmware ou clé provenant d'une source non autorisée.

## 2. Bibliothèque locale

| Essai | Action | Résultat attendu |
|---|---|---|
| Ajouter un fichier | Sélectionner un fichier avec extension .3ds ou .nds | Le nom apparaît avec une catégorie indicative |
| Sélection multiple | Sélectionner plusieurs fichiers | Chaque URI unique apparaît une fois |
| Doublon | Sélectionner à nouveau un fichier déjà ajouté | Le doublon est ignoré |
| Filtre 3DS | Appuyer sur 3DS | Seules les entrées classées 3DS apparaissent |
| Filtre DS | Appuyer sur DS | Seules les entrées classées DS apparaissent |
| Filtre Autres | Appuyer sur Autres | Seules les extensions inconnues apparaissent |
| Redémarrage | Fermer puis rouvrir l'application | Les entrées accessibles persistent |
| Accès révoqué | Retirer l'accès au document depuis le fournisseur si possible | L'entrée inaccessible n'est pas restaurée |
| Effacement | Confirmer « Vider la bibliothèque » | La liste est vide ; les fichiers source restent présents |
| Annulation | Annuler la boîte de dialogue d'effacement | La bibliothèque reste inchangée |

## 3. Diagnostics

- Vérifier que la version Android et le niveau API affichés correspondent aux paramètres système.
- Vérifier que les ABI affichées correspondent à celles de l'appareil.
- Vérifier que les valeurs de mémoire sont plausibles.
- Vérifier que l'absence de moteur est annoncée sans bouton de lancement trompeur.

## 4. Compilation et tests automatisés

Dans GitHub Actions, vérifier séparément :
- La tâche `testDebugUnitTest`.
- La tâche `assembleDebug`.
- La présence de l'artefact APK uniquement si la compilation réussit.

Conserver l'URL de l'exécution et le SHA du commit testé. Une compilation verte valide la construction de l'application, pas l'émulation.

## 5. Validation d'un moteur d'émulation

Aucun moteur n'étant actuellement intégré, ces essais sont bloqués :
- Démarrage d'un jeu DS ou 3DS.
- Rendu graphique et audio.
- Sauvegarde et restauration d'état.
- Contrôles tactiles et manette.
- Stabilité et performances sur ARM32 et ARM64.

Ces points ne pourront être cochés qu'après intégration légale d'un moteur et essais sur appareils physiques.

## 6. Rapport de test à remplir

- Appareil :
- Android / API :
- ABI :
- Commit :
- Exécution GitHub Actions :
- Bibliothèque : Réussi / Échoué / Non testé
- Permissions persistantes : Réussi / Échoué / Non testé
- Diagnostics : Réussi / Échoué / Non testé
- Observations et journaux :
