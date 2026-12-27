-- Execute une seule fois, au premier demarrage du conteneur PostgreSQL.
-- Les tables sont creees par Hibernate (ddl-auto=update) au demarrage des services.
CREATE DATABASE user_db;
CREATE DATABASE emergency_db;
