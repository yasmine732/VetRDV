# VetRDV — architecture finale

```mermaid
flowchart LR
  U([Navigateur]) --> FE["Frontend Angular<br/>nginx :4200"]
  FE -- "1. connexion PKCE" --> KC["Keycloak :8180<br/>realm vetrdv"]
  FE -- "2. /api/** + jeton" --> GW["API Gateway :8090<br/>JWT VetRDV + Keycloak"]
  GW -. "JWKS" .-> KC
  GW -- "lb://" --> EU["Eureka :8761"]

  subgraph MS["Microservices (enregistrés dans Eureka)"]
    USR["User :8081<br/>PostgreSQL user_db"]
    APP["Appointment :8082<br/>MongoDB"]
    VET["Vet :8083<br/>MySQL"]
    ANI["Animal ×2 :8084/:8085<br/>MySQL"]
    MED["MedicalRecord :8087<br/>MySQL"]
    NOT["Notification :8086<br/>MongoDB"]
    EMG["Emergency (partagé) :8088<br/>PostgreSQL emergency_db"]
  end
  GW --> MS

  %% Traits pleins : appels synchrones OpenFeign (par nom de service via Eureka)
  APP --> USR & ANI & VET
  ANI --> USR
  VET --> USR
  MED --> ANI & USR & VET & APP
  EMG --> USR & ANI & VET & APP & MED
  NOT --> USR

  %% Pointillés : événements asynchrones RabbitMQ
  RMQ[["RabbitMQ<br/>exchange vetrdv.events"]]
  USR -. "user.*" .-> RMQ
  ANI -. "animal.*" .-> RMQ
  VET -. "vet.*" .-> RMQ
  MED -. "medical.*" .-> RMQ
  APP -. "appointment.*" .-> RMQ
  EMG -. "emergency.*" .-> RMQ
  RMQ == "3 files notification.*" ==> NOT

  PROM["Prometheus :9090"] -. "/actuator/prometheus" .-> MS
  GRAF["Grafana :3000"] --> PROM
```

Légende : traits pleins = appels synchrones OpenFeign (par nom de service, via Eureka) ; pointillés = événements RabbitMQ ; trait épais = consommation par Notification.

| Composant | Rôle |
| --- | --- |
| API Gateway | Point d'entrée unique. Valide le JWT VetRDV (HS256) ou le jeton Keycloak (RS256, audience `gateway`), vérifie le compte auprès du User Service, applique les règles de rôle, puis route en `lb://` via Eureka en ajoutant `X-User-Id` et `X-User-Role`. |
| Eureka | Registre des services ; permet OpenFeign par nom de service et la répartition de charge (Animal en 2 instances). |
| Keycloak | Authentification OpenID Connect (PKCE pour le front, client confidentiel `gateway`), rôles OWNER, VET, ADMIN. |
| RabbitMQ | Communication asynchrone : chaque module publie ses événements métier, Notification les consomme. |
| Emergency (microservice partagé) | Orchestration des urgences : vérifie propriétaire et animal, affiche l'urgence à tous les vétérinaires, et à la prise en charge réserve et confirme automatiquement le premier rendez-vous libre du vétérinaire (OpenFeign vers 5 services + événements RabbitMQ). |
| Prometheus / Grafana | Métriques Micrometer de chaque service et tableau de bord VetRDV. |
