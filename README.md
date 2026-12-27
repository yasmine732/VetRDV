# VetRDV — prise de rendez-vous vétérinaires en microservices

VetRDV permet aux propriétaires d'animaux de réserver une consultation, de suivre le dossier médical de leurs animaux et de déclarer une urgence. Les vétérinaires gèrent leur planning, leurs consultations et les urgences ; l'administrateur gère les comptes, les vétérinaires et les cliniques.

Stack : Spring Boot 4, Spring Cloud (Eureka, Gateway, OpenFeign, Resilience4j), Keycloak 26, RabbitMQ, PostgreSQL, MySQL, MongoDB, Angular, Docker Compose, Prometheus et Grafana.

![Architecture](Documentation/Diagrams/architecture.png)

## Équipe et microservices

| Microservice | Port | Base dédiée | Responsable |
| --- | --- | --- | --- |
| User | 8081 | PostgreSQL `user_db` | Emna |
| Appointment | 8082 | MongoDB | *(à compléter)* |
| Vet | 8083 | MySQL | Ons |
| Animal (2 instances) | 8084 / 8085 | MySQL | Miriam |
| Notification | 8086 | MongoDB | Yomna |
| MedicalRecord | 8087 | MySQL | Yasmine |
| **Emergency — microservice partagé** | 8088 | PostgreSQL `emergency_db` | équipe |
| API Gateway, Eureka, Keycloak, Docker, front-end | — | — | équipe |

## Structure du dépôt

```
Backend/         microservices, Eureka, Gateway, docker-compose.yml, monitoring/, keycloak/
Frontend/        vetrdv-app (application Angular) et vetrdv-frontend (console de tests)
Documentation/   collection Postman, export du realm Keycloak
  Diagrams/      architecture et diagrammes de séquence des scénarios démontrés
  Presentation/  support de la soutenance
.github/         intégration continue (GitHub Actions)
```

## Lancement

Prérequis : Docker Desktop avec au moins 8 Go de mémoire.

```powershell
cd Backend
docker compose up -d --build
```

Le premier lancement télécharge les images et compile les services (10 à 20 min). Attendez ensuite environ 1 minute que tous les services soient `UP` dans Eureka avant de vous connecter. Pour arrêter : `docker compose down` (ajoutez `-v` pour effacer les données).

| Service | Adresse |
| --- | --- |
| Application (front-end) | http://localhost:4200 |
| Console de tests (front-end technique) | http://localhost:4201 |
| API Gateway et Swagger central | http://localhost:8090/swagger-ui.html |
| Eureka | http://localhost:8761 |
| Keycloak (console : admin / admin) | http://localhost:8180 |
| RabbitMQ (guest / guest) | http://localhost:15673 |
| Prometheus | http://localhost:9090 |
| Grafana (admin / admin, tableau de bord « VetRDV ») | http://localhost:3000 |

Les bases sont publiées sur 3307 (MySQL), 5433 (PostgreSQL) et 27018 (MongoDB) pour ne pas gêner des bases installées sur le poste.

## Comptes de test

| Rôle | Keycloak (« Connexion avec Keycloak ») | Connexion VetRDV (email / mot de passe) |
| --- | --- | --- |
| Propriétaire | owner / Owner123! | owner@vetrdv.test / Owner123! |
| Vétérinaire | vet / Vet12345! | vet@vetrdv.test / Vet12345! |
| Administrateur | admin / Admin123! | admin@vetrdv.test / Admin123! |

Ces comptes sont créés automatiquement au premier démarrage : le realm Keycloak est importé depuis `Backend/keycloak/vetrdv-realm.json`, et les comptes correspondants de `user_db` par `Backend/docker/postgres/02-seed-users.sql`. Au premier usage, le vétérinaire crée sa fiche (« Ma fiche vétérinaire ») en choisissant une clinique, que l'administrateur aura créée.

## Scénario de démonstration

1. Connexion avec Keycloak (owner), ajout d'un animal, réservation d'un rendez-vous : les heures prises ou passées sont grisées.
2. Connexion vétérinaire : confirmation du rendez-vous dans « Mon planning », puis « Terminer la consultation » ; le compte rendu est enregistré dans le dossier médical et le propriétaire reçoit un message d'au revoir.
3. Le propriétaire déclare une urgence ; tous les vétérinaires la voient en rouge ; « Prendre en charge » réserve et confirme automatiquement le premier rendez-vous libre.
4. Inscription d'un compte avec « Je suis vétérinaire » : l'administrateur reçoit une notification, accepte, et le rôle passe à VET.
5. Sécurité : appel sans jeton (401) et avec un mauvais rôle (403), voir le dossier `01` de la collection Postman.
6. Pannes : arrêt de Notification (les messages attendent dans RabbitMQ, l'action réussit) ; arrêt d'une instance d'Animal (l'autre prend le relais) puis des deux (repli Resilience4j, réponse 503 claire).

Les diagrammes de séquence de ces scénarios sont dans [Documentation/Diagrams/sequences.md](Documentation/Diagrams/sequences.md).

## Sécurité

- Keycloak, realm `vetrdv` : rôles OWNER, VET et ADMIN ; client public `vetrdv-angular` (PKCE) pour le front ; client confidentiel `gateway`. Export : [Documentation/vetrdv-realm.json](Documentation/vetrdv-realm.json).
- La Gateway valide le jeton : signature (JWKS de Keycloak, ou secret partagé pour le JWT VetRDV), audience `gateway`, puis existence, statut actif et rôle du compte auprès du User Service. Elle applique ensuite les règles d'accès par rôle et transmet `X-User-Id` et `X-User-Role`.
- Sans jeton : 401. Mauvais rôle (par exemple un propriétaire qui lit la liste des comptes) : 403.

## Communication entre microservices

| Module | Synchrone (OpenFeign, par nom de service via Eureka) | Asynchrone (RabbitMQ, exchange `vetrdv.events`) |
| --- | --- | --- |
| User | appelé par tous les modules | publie `user.*` |
| Animal | → User | publie `animal.*` |
| Vet | → User | publie `vet.*` |
| Appointment | → User, Animal, Vet | publie `appointment.*` |
| MedicalRecord | → Animal, Appointment, User, Vet | publie `medical.*` |
| Emergency | → Animal, Appointment, MedicalRecord, User, Vet | publie `emergency.*` |
| Notification | → User | consomme `notification.domain`, `notification.appointment`, `notification.emergency` |

Erreurs et indisponibilité : `ErrorDecoder` (5xx → 502), circuit breaker et repli Resilience4j (503 explicite) dans Appointment ; un événement non publié (RabbitMQ arrêté) ne fait jamais échouer l'opération métier. Les erreurs d'Appointment suivent le format Problem Details (`application/problem+json`).

## Microservice partagé : Emergency

Emergency répond au besoin le plus critique du projet : traiter une urgence vite et sans intervention manuelle. Il orchestre cinq services en synchrone (vérification du propriétaire et de l'animal, fiche et compte du vétérinaire, recherche de la première heure libre, réservation puis confirmation du rendez-vous) et publie chaque étape sur RabbitMQ pour notifier le propriétaire. Il est enregistré dans Eureka, routé et sécurisé par la Gateway (`/api/emergencies`), et utilisé par le front-end (alerte rouge chez tous les vétérinaires, disparition dès qu'un vétérinaire prend l'urgence).

## Valeur ajoutée

- **Monitoring** : chaque service expose ses métriques Micrometer (`/actuator/prometheus`) ; Prometheus les collecte et Grafana affiche le tableau de bord « VetRDV » (services UP/DOWN, requêtes par seconde, erreurs 5xx, temps de réponse, mémoire JVM, messages RabbitMQ, état du circuit breaker).
- **CI/CD** : `.github/workflows/ci.yml` compile les 9 projets Maven, le front-end Angular et valide le `docker-compose.yml` à chaque push.
- **Tolérance aux pannes** : deux instances d'Animal avec répartition de charge par la Gateway et par OpenFeign ; Resilience4j.

## Documentation

- Swagger de chaque service, regroupé dans l'API Gateway : http://localhost:8090/swagger-ui.html (bouton Authorize : jeton bearer).
- Collection Postman : [Documentation/VetRDV-validation2.postman_collection.json](Documentation/VetRDV-validation2.postman_collection.json). Lancez d'abord le dossier `00` (jetons Keycloak).
- Diagrammes : [Documentation/Diagrams](Documentation/Diagrams).

## Écarts par rapport à la conception de la validation 1

*(À relire et compléter par l'équipe : liste des évolutions réalisées depuis la validation 1.)*

- **Authentification** : Keycloak ajouté. Il coexiste avec le JWT du User Service ; la Gateway accepte les deux.
- **Rendez-vous** : les créneaux saisis à la main sont remplacés par des horaires fixes (lundi au vendredi, 9h–17h, tranches de 30 min) et une recherche des heures libres. L'ancien mode par créneau reste accepté par l'API.
- **Communication asynchrone** : RabbitMQ, d'abord limité à Appointment et Emergency, est étendu à tous les modules.
- **Résilience** : Resilience4j (circuit breaker et repli) et seconde instance d'Animal.
- **Comptes et notifications** : inscription avec prénom et nom, demande de compte vétérinaire validée par l'administrateur, notifications affichées en popup.
- **Urgences** : la priorité est retirée de l'interface ; la prise en charge réserve automatiquement un rendez-vous.
- **Nouveautés** : monitoring Prometheus et Grafana, intégration continue, erreurs au format Problem Details dans Appointment.

## Dépannage

- **« Service indisponible » juste après le démarrage** : attendre que le service soit `UP` dans Eureka (environ 30 s après son démarrage).
- **Keycloak** : ne pas lancer en parallèle un autre conteneur Keycloak sur le port 8180.
- **Données de démonstration** : pour repartir de zéro, `docker compose down -v` puis `docker compose up -d`.
