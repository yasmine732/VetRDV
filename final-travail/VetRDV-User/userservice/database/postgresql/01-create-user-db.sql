-- À exécuter dans pgAdmin sur la base par défaut `postgres`.
-- Si user_db existe déjà, ne pas supprimer la base : passer à l'étape suivante.
CREATE DATABASE user_db
    WITH ENCODING 'UTF8'
    TEMPLATE template0;
