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

L'interface de la bibliothèque propose désormais « Préparer une copie locale »
pour les fichiers DS et 3DS. La copie s'effectue sur un thread de travail et
affiche le chemin privé obtenu. Ce bouton ne lance pas encore le moteur natif ;
le pont JNI doit encore être raccordé à un cycle de vie de jeu et testé avec un
cœur Libretro compatible.

## Sécurité et limites

Les fichiers sont fournis par l'utilisateur et restent dans le stockage privé
de NEXUS 3X. Ne pas charger une bibliothèque native non vérifiée. Les fichiers
de jeux doivent être détenus légalement par l'utilisateur. Aucun ROM, BIOS,
firmware ou clé propriétaire n'est fourni par le projet.

## Conservation de la copie

Après une copie réussie, l'application enregistre le chemin local dans sa
bibliothèque. Au prochain démarrage, elle vérifie que le chemin canonique reste
à l'intérieur du dossier privé `files/games/`, et que le fichier existe et est
lisible. Une copie valide peut ainsi être retrouvée même si l'autorisation
Android sur l'URI d'origine n'est plus disponible. Les chemins externes ou
sortant du dossier privé sont ignorés.

Quand l'utilisateur vide la bibliothèque, les copies privées validées associées
aux entrées sont également supprimées. Les fichiers originaux choisis dans le
stockage Android ne sont jamais supprimés.
