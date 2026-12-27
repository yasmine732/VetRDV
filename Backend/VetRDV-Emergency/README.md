# Emergency Service

Port `8088`, Eureka `emergency-service`, PostgreSQL `emergency_db`; Java 17, Spring Boot 4.0.0, Spring Cloud 2025.1.0. Le service valide User/Animal/Vet/Appointment/MedicalRecord par OpenFeign et envoie les événements d'urgence sur l'exchange RabbitMQ `vetrdv.events`.

## Endpoints (via Gateway)

- `POST /api/emergencies`
- `GET /api/emergencies?ownerId=&vetId=&statut=&priority=`
- `GET /api/emergencies/{id}`
- `PUT /api/emergencies/{id}`
- `PUT /api/emergencies/{id}/assign` — corps `{ "vetId": 7, "slotId": 12 }`; `slotId` facultatif
- `PUT /api/emergencies/{id}/priority` — corps `{ "priority": "HIGH" }`, réservé au vétérinaire affecté/ADMIN
- `PUT /api/emergencies/{id}/status` — valeurs `IN_PROGRESS`, `RESOLVED`, `CANCELLED` selon la transition
- `PUT /api/emergencies/{id}/cancel`
- `GET /api/emergencies/{id}/medical-history` — vétérinaire affecté/ADMIN

Exemple de déclaration :

```json
{
  "ownerId": 1,
  "animalId": 3,
  "description": "Difficulté respiratoire observée",
  "symptoms": "Symptômes rapportés par le propriétaire",
  "location": "Adresse communiquée au service"
}
```

La priorité est fixée à `MEDIUM` à la déclaration. Un vétérinaire affecté peut ensuite la valider. L'identité propriétaire transmise doit correspondre au claim signé par la Gateway. Une urgence est conservée même lorsqu'un rendez-vous ne peut pas être réservé; aucun rendez-vous existant n'est déplacé ni supprimé.

## Événements AMQP

Exchange topic durable `vetrdv.events`; le service déclare la queue durable `notification.emergency`, liée par `emergency.#`. Le payload JSON commun est `com.vetrdv.contracts.messaging.EmergencyEvent`. Notification Service persiste les types `URGENCE_DECLAREE`, `URGENCE_ASSIGNEE`, `URGENCE_RESOLUE` et `URGENCE_ANNULEE`. L'indisponibilité du broker ne fait pas échouer l'écriture métier; le log avertit que la notification n'a pas pu être publiée.

## Installation locale

Exécuter `database/00-create-emergency-db.sql` depuis la base `postgres`, puis `database/01-emergency-schema.sql` depuis `emergency_db`. Renseigner `EMERGENCY_DB_USERNAME`, `EMERGENCY_DB_PASSWORD`, `INTERNAL_API_KEY`, `JWT_SECRET` et les variables RabbitMQ localement. Le script racine `lancer-tout.bat` démarre ce module avec le wrapper Maven partagé de `VetRDV-Eureka`.
