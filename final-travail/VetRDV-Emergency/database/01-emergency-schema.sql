-- À exécuter dans pgAdmin après s'être connecté à emergency_db.
-- Hibernate crée/met à jour la table au démarrage; ce script est le schéma de référence.
CREATE TABLE IF NOT EXISTS emergencies (
    id BIGSERIAL PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    owner_id BIGINT NOT NULL,
    animal_id BIGINT NOT NULL,
    vet_id BIGINT,
    appointment_id BIGINT,
    description VARCHAR(2000) NOT NULL,
    symptoms VARCHAR(2000),
    priority VARCHAR(20) NOT NULL DEFAULT 'MEDIUM',
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    location VARCHAR(500),
    created_at TIMESTAMP,
    assigned_at TIMESTAMP,
    resolved_at TIMESTAMP,
    updated_at TIMESTAMP,
    CONSTRAINT chk_emergency_priority CHECK (priority IN ('LOW','MEDIUM','HIGH','CRITICAL')),
    CONSTRAINT chk_emergency_status CHECK (status IN ('PENDING','ASSIGNED','IN_PROGRESS','RESOLVED','CANCELLED'))
);
CREATE INDEX IF NOT EXISTS idx_emergency_owner ON emergencies(owner_id);
CREATE INDEX IF NOT EXISTS idx_emergency_vet ON emergencies(vet_id);
CREATE INDEX IF NOT EXISTS idx_emergency_status ON emergencies(status);
