-- Export non destructif à exécuter sur l'ancienne base MySQL appointment_db.
-- Enregistrer le résultat de cette requête en JSON compatible mongoimport avant de basculer.
SELECT id, owner_id AS ownerId, animal_id AS animalId, vet_id AS vetId,
       slot_id AS slotId, motif, statut
FROM appointments
ORDER BY id;

-- NE PAS exécuter de DROP/TRUNCATE sur MySQL. Vérifier les doublons de créneaux actifs
-- dans l'export avant de créer l'index unique MongoDB.
