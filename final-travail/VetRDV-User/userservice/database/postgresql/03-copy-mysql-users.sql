-- Pré-requis : importer l'export CSV de MySQL dans public.users_mysql_import
-- avec les colonnes id,email,mot_de_passe,role,statut.
-- Exécuter une seule fois sur une table users vide. Rien n'est supprimé.
BEGIN;

DO $$
BEGIN
    IF EXISTS (
        SELECT 1 FROM public.users_mysql_import
        WHERE id IS NULL OR email IS NULL OR mot_de_passe IS NULL
           OR "role" IS NULL OR statut IS NULL
    ) THEN
        RAISE EXCEPTION 'La table d''import contient une valeur obligatoire NULL';
    END IF;

    IF EXISTS (
        SELECT id FROM public.users_mysql_import
        GROUP BY id HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'La table d''import contient des identifiants en double';
    END IF;

    IF EXISTS (
        SELECT email FROM public.users_mysql_import
        GROUP BY email HAVING COUNT(*) > 1
    ) THEN
        RAISE EXCEPTION 'La table d''import contient des emails en double';
    END IF;

    IF EXISTS (
        SELECT 1 FROM public.users_mysql_import
        WHERE "role" NOT IN ('OWNER', 'VET', 'ADMIN')
    ) THEN
        RAISE EXCEPTION 'La table d''import contient un rôle inconnu';
    END IF;

    IF EXISTS (SELECT 1 FROM public.users) THEN
        RAISE EXCEPTION 'La table users doit être vide pour cette première migration';
    END IF;
END $$;

INSERT INTO public.users (id, email, mot_de_passe, "role", statut)
SELECT id, email, mot_de_passe, "role", statut
FROM public.users_mysql_import
ORDER BY id;

-- Aligne l'identité PostgreSQL sur le plus grand ID importé.
SELECT setval(
    pg_get_serial_sequence('public.users', 'id'),
    COALESCE(MAX(id), 1),
    MAX(id) IS NOT NULL
)
FROM public.users;

COMMIT;
