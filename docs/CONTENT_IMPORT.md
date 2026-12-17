# Importation des fichiers de jeux

NEXUS 3X reçoit les fichiers sélectionnés avec le Storage Access Framework Android.
Une URI `content://` n'est pas un chemin de fichier natif et ne doit pas être
transmise directement à `retro_load_game`.

## Règles de l'importateur

- Copie en flux vers le stockage privé de l'application.
- Tampon de 64 Kio pour limiter la mémoire utilisée.
- Limite par défaut de 4 Gio ; l'appelant peut imposer une limite plus basse.
- Refus des fichiers vides et des dossiers de destination non accessibles.
- Nom de fichier nettoyé et suffixe ajouté en cas de collision, sans écraser un jeu existant.
- Écriture dans un fichier temporaire puis renommage après copie complète.
- Suppression du fichier temporaire en cas d'erreur.

L'importateur est une brique utilitaire testée. Il ne signifie pas encore que
l'interface appelle le moteur natif : il reste à raccorder cette copie à un
travailleur Android, puis à vérifier le chemin local avant d'appeler le pont JNI.

## Sécurité et limites

Les fichiers sont fournis par l'utilisateur et restent dans le stockage privé
de NEXUS 3X. Ne pas charger une bibliothèque native non vérifiée. Les fichiers
de jeux doivent être détenus légalement par l'utilisateur. Aucun ROM, BIOS,
firmware ou clé propriétaire n'est fourni par le projet.
