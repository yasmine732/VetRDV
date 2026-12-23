-- À exécuter dans l'ancienne base MySQL avant toute migration éventuelle.
-- Exporter le résultat en CSV avec en-têtes, sans modifier ni supprimer la source.
SELECT id, email, mot_de_passe, `role`, statut
FROM user_db.users
ORDER BY id;
