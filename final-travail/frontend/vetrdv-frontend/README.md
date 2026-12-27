# VetRDV - Console de tests (Angular)

Interface pour faire et montrer les tests du projet : communication synchrone (OpenFeign + Eureka + Resilience4j),
communication asynchrone (RabbitMQ) et securite (JWT VetRDV, roles, Keycloak).
Tous les appels passent par l'API Gateway (http://localhost:8090). Chaque requete est affichee dans le journal a droite.

## Lancer en developpement
```
npm install
npm start          # http://localhost:4200
```
## Lancer avec Docker
Depuis `final-travail` : `docker compose up -d --build`, puis http://localhost:4200

## Configuration
`public/config.js` (adresse de la Gateway, de Keycloak, liens). `public/config.docker.js` est utilise dans l'image Docker.

## Pages
- Comptes & tokens : connexion VetRDV, inscription, creation d'un VET (ADMIN), token Keycloak, contenu du token.
- Preparer les donnees : clinique, veterinaire, creneaux, animal.
- Comm. synchrone : 5 scenarios (201, 404, 404, 409, 503 avec Resilience4j).
- Comm. asynchrone : confirmer / annuler un RDV, urgences, notifications en direct (RabbitMQ).
- Securite : 10 tests (401, 403, 200, Keycloak).
- Supervision : liens Eureka, Swagger, RabbitMQ, Keycloak, sante de la Gateway.
