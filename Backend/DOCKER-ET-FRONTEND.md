# VetRDV : frontend Angular et Docker

## Ce qui a été ajouté
| Fichier | Rôle |
|---|---|
| `frontend/vetrdv-app/` | Application VetRDV de l'équipe (port 4200) : connexion VetRDV ou Keycloak, écrans par rôle |
| `frontend/vetrdv-frontend/` | Console de tests Angular (port 4201) : comptes et tokens, données, comm. synchrone, comm. asynchrone, sécurité, supervision |
| `*/Dockerfile` (9 services) | Image de chaque microservice : compilation Maven dans un conteneur, puis exécution avec `eclipse-temurin:17-jre` |
| `frontend/vetrdv-frontend/Dockerfile` | Compilation Angular (node) puis nginx |
| `docker-compose.yml` | Tout le projet : MySQL, PostgreSQL, MongoDB, RabbitMQ, Keycloak, Eureka, 7 services, Gateway, frontend |
| `docker/postgres/01-create-databases.sql` | Crée `user_db` et `emergency_db` au premier démarrage de PostgreSQL |

## Lancer tout le projet avec Docker
1. Ouvrir Docker Desktop (Settings → Resources : au moins 6 Go de mémoire).
2. Libérer les ports : fermer les fenêtres de `demarrer-local.bat`, et `docker stop vetrdv-keycloak` si l'ancien Keycloak tourne.
3. Dans `final-travail` :
   ```
   docker compose up -d --build
   ```
   Premier lancement : 10 à 20 minutes (téléchargement des images et compilation des 9 services).
4. Vérifier : `docker compose ps`, puis Eureka http://localhost:8761 (8 services UP au bout de 1 à 2 minutes).
5. Ouvrir l'application : http://localhost:4200 (console de tests : http://localhost:4201)

| Outil | Adresse |
|---|---|
| Application | http://localhost:4200 |
| Console de tests | http://localhost:4201 |
| Eureka | http://localhost:8761 |
| Gateway + Swagger | http://localhost:8090/swagger-ui.html |
| RabbitMQ | http://localhost:15673 (guest / guest) |
| Keycloak | http://localhost:8180 (admin / admin) |
| MySQL / PostgreSQL / MongoDB | ports 3307 / 5433 / 27018 (root/root, postgres/postgres) |

Commandes utiles : `docker compose logs -f appointment-service`, `docker compose stop animals` (test 503),
`docker compose stop notification-service` (test de la file RabbitMQ), `docker compose down` (arrêter),
`docker compose down -v` (arrêter et effacer les données).

## Version allégée (moins de place disque : environ 7 à 8 Go)
Seules les applications tournent dans Docker ; elles utilisent les bases déjà installées sur le PC
(MySQL de XAMPP, PostgreSQL 19, MongoDB, RabbitMQ) et donc tes données de test habituelles.
1. Une seule fois : clic droit sur `preparer-bases-pour-docker.bat` → **Exécuter en tant qu'administrateur**
   (MySQL doit être démarré dans XAMPP). Il ouvre PostgreSQL et MongoDB aux conteneurs et crée l'utilisateur
   `vetrdv` dans RabbitMQ et MySQL. Les fichiers modifiés sont sauvegardés en `.avant-docker.bak`.
2. Démarrer MySQL (XAMPP), PostgreSQL, MongoDB, RabbitMQ ; fermer les fenêtres de `demarrer-local.bat`.
3. Dans `final-travail` :
   ```
   set PG_PASSWORD=ton_mot_de_passe_postgres
   docker compose -f docker-compose.local-db.yml up -d --build
   ```
   Keycloak : garder le conteneur `vetrdv-keycloak` sur le port 8180, ou ajouter `--profile keycloak`.
4. Arrêter : `docker compose -f docker-compose.local-db.yml down`

## Premier test dans le frontend
Les bases Docker sont vides. Dans le frontend, page **Comptes & tokens** :
1. Inscrire dans cet ordre `owner@vetrdv.test` (Owner123!), `vet@vetrdv.test` (Vet12345!), `admin@vetrdv.test` (Admin123!).
   Ids 1, 2, 3 et mêmes emails que les utilisateurs Keycloak : c'est ce qui permet « Connexion avec Keycloak ».
2. Passer vet et admin dans le bon rôle (PostgreSQL Docker, port 5433, base user_db) :
   ```
   docker exec -it vetrdv-postgres psql -U postgres -d user_db -c "UPDATE users SET role='VET' WHERE email='vet@vetrdv.test'; UPDATE users SET role='ADMIN' WHERE email='admin@vetrdv.test';"
   ```
3. Se connecter avec les 3 comptes (boutons owner / vet / admin), puis suivre les pages dans l'ordre du menu.

## Docker Hub (atelier)
```
docker login
set DOCKERHUB_USER=ton_nom_docker_hub
docker compose build
docker compose push
```

## Test « deux instances » (répartition de charge)
Animal Service tourne en **deux instances** : `animals` (port 8084) et `animals-2` (port 8085), même image, même base.
1. Eureka http://localhost:8761 : la ligne **ANIMALS** affiche **2** instances (deux adresses).
2. Dans un terminal : `docker compose logs -f animals animals-2`
3. Dans l'application (http://localhost:4200, compte owner), ouvrir **Animaux** et cliquer plusieurs fois sur **Actualiser**
   (ou créer des rendez-vous : Appointment appelle Animal par OpenFeign).
4. Les requêtes apparaissent tour à tour dans les logs de `vetrdv-animal` et de `vetrdv-animal-2` : le load balancer
   (Spring Cloud LoadBalancer, round robin) répartit les appels entre les instances trouvées dans Eureka.
5. Tolérance aux pannes : `docker compose stop animals` → les appels continuent sur `animals-2` (après la mise à jour d'Eureka,
   environ 30 s) ; `docker compose start animals` → l'instance revient dans Eureka.
