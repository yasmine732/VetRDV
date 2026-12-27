-- Modèle facultatif à exécuter une seule fois sur user_db après avoir remplacé
-- l'email et le hash par une valeur BCrypt générée localement.
-- Ne pas mettre un mot de passe en clair dans ce script ni dans Git.
INSERT INTO users (email, mot_de_passe, role, statut)
VALUES ('admin@example.invalid', '<REMPLACER_PAR_HASH_BCRYPT>', 'ADMIN', 'ACTIVE');
