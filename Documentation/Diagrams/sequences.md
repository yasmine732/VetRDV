# VetRDV — diagrammes de séquence des scénarios démontrés

## 1. Connexion Keycloak et appel d'une API via la Gateway

```mermaid
sequenceDiagram
  actor P as Propriétaire
  participant FE as Frontend
  participant KC as Keycloak
  participant GW as API Gateway
  participant US as User Service
  participant AS as Animal Service
  P->>FE: « Connexion avec Keycloak »
  FE->>KC: /auth (code_challenge PKCE)
  KC-->>P: Page de connexion
  P->>KC: identifiant + mot de passe
  KC-->>FE: code d'autorisation
  FE->>KC: /token (code + code_verifier)
  KC-->>FE: access_token RS256 (aud gateway, rôle, userId)
  FE->>GW: GET /api/animals (Bearer)
  GW->>GW: signature (JWKS) + audience
  GW->>US: GET /internal/users/{id} (clé interne)
  US-->>GW: compte ACTIVE, même rôle et email
  GW->>AS: lb://ANIMALS + X-User-Id, X-User-Role
  AS-->>FE: 200 liste des animaux
  Note over GW: sans jeton → 401 · mauvais rôle → 403
```

## 2. Réservation d'un rendez-vous (synchrone)

```mermaid
sequenceDiagram
  actor P as Propriétaire
  participant GW as Gateway
  participant AP as Appointment
  participant US as User
  participant AN as Animal (2 instances)
  participant VS as Vet
  P->>GW: GET /api/appointments/availability?vetId&date
  GW->>AP: heures du jour (9h–17h, 30 min)
  AP-->>P: heures libres / grisées
  P->>GW: POST /api/appointments {animalId, vetId, dateHeure, motif}
  GW->>AP: + X-User-Id
  AP->>US: OpenFeign : propriétaire actif ?
  AP->>AN: OpenFeign : l'animal lui appartient ?
  AP->>VS: OpenFeign : le vétérinaire existe ?
  AP->>AP: heure libre ? (index unique vet + heure)
  AP-->>P: 201 rendez-vous PENDING
  Note over AP,AN: Animal indisponible → fallback Resilience4j → 503 clair
```

## 3. Confirmation, fin de consultation et dossier médical (asynchrone)

```mermaid
sequenceDiagram
  actor V as Vétérinaire
  participant AP as Appointment
  participant MR as MedicalRecord
  participant AN as Animal
  participant MQ as RabbitMQ
  participant NO as Notification
  V->>AP: PUT /status CONFIRMED
  AP-)MQ: appointment.confirmed
  MQ-)NO: notification.appointment → « rendez-vous confirmé »
  V->>MR: compte rendu : POST /medical-records (si absent)
  MR->>AN: OpenFeign : animal + propriétaire
  MR-)MQ: medical.created
  V->>MR: POST /consultations
  V->>AP: PUT /status DONE
  AP-)MQ: appointment.completed
  MQ-)NO: « Au revoir, nous espérons que la consultation s'est bien passée »
```

## 4. Urgence — microservice partagé Emergency

```mermaid
sequenceDiagram
  actor P as Propriétaire
  actor V as Vétérinaire
  participant EM as Emergency
  participant US as User
  participant AN as Animal
  participant VS as Vet
  participant AP as Appointment
  participant MQ as RabbitMQ
  participant NO as Notification
  P->>EM: POST /emergencies
  EM->>US: OpenFeign : propriétaire actif
  EM->>AN: OpenFeign : animal du propriétaire
  EM-)MQ: emergency.declared
  MQ-)NO: notification au propriétaire
  Note over V: tous les vétérinaires voient l'urgence en rouge (popup)
  V->>EM: PUT /emergencies/{id}/assign
  EM->>VS: OpenFeign : fiche du vétérinaire
  EM->>US: OpenFeign : compte VET actif
  loop 14 jours max
    EM->>AP: OpenFeign : GET /availability
  end
  EM->>AP: OpenFeign : POST /appointments (1re heure libre)
  EM->>AP: OpenFeign : PUT /status CONFIRMED
  EM-)MQ: emergency.assigned
  MQ-)NO: « prise en charge — rendez-vous le … »
  Note over V: l'urgence disparaît chez les autres vétérinaires
```

## 5. Demande de compte vétérinaire

```mermaid
sequenceDiagram
  actor X as Nouveau vétérinaire
  actor A as Admin
  participant US as User
  participant MQ as RabbitMQ
  participant NO as Notification
  X->>US: POST /users (demandeVet = true)
  US-)MQ: user.created + user.vet_request (un par admin)
  MQ-)NO: popup « demande de compte vétérinaire » chez l'admin
  A->>US: PUT /users/{id} rôle VET (Accepter)
  US-)MQ: user.vet_accepted
  MQ-)NO: « Votre demande est acceptée »
```

## 6. Pannes démontrées

```mermaid
sequenceDiagram
  participant AN as Animal
  participant MQ as RabbitMQ
  participant NO as Notification (arrêté)
  AN-)MQ: animal.created
  Note over MQ: le message attend dans notification.domain (Ready = 1)
  Note over AN: la création réussit quand même (découplage)
  NO->>MQ: redémarrage → consommation
  MQ-)NO: message traité, notification créée
```
