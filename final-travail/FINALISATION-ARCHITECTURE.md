# VetRDV — lancement et vérifications

Cette intégration garde les ports et les noms Eureka observés dans le dépôt. Le serveur unique est `VetRDV-Eureka/eureka-server`; `VetRDV-Eureka` racine reste le Vet Service et héberge le projet Gateway.

## Services et stockage

| Service | Port | Nom Eureka | Stockage |
|---|---:|---|---|
| User | 8081 | `user-service` | PostgreSQL `user_db` |
| Appointment | 8082 | `appointment-service` | MongoDB `appointment_db` |
| Vet | 8083 | `vetservice` | MySQL `vet_db` |
| Animal | 8084 | `animals` | MySQL `animal_db` |
| Notification | 8086 | `notification-service` | MongoDB `notification_db` |
| MedicalRecord | 8087 | `medicalrecordservice` | MySQL `medicalrecord_db` |
| Emergency | 8088 | `emergency-service` | PostgreSQL `emergency_db` |
| Eureka | 8761 | `eureka-server` | — |
| Gateway | 8090 | `api-gateway` | — |

Les identifiants des ressources restent des références numériques `Long` entre services. Les services ne créent pas de clés étrangères vers les bases d'un autre service.

## Préparer les bases PostgreSQL

1. Dans pgAdmin, connectez-vous au serveur PostgreSQL local, sélectionnez la base `postgres`, ouvrez Query Tool et exécutez `VetRDV-User/userservice/database/postgresql/01-create-user-db.sql` (le script crée `user_db`).
2. Exécutez le script `VetRDV-Emergency/database/00-create-emergency-db.sql` séparément depuis `postgres` (il crée `emergency_db`).
3. Sélectionnez `emergency_db`, exécutez `VetRDV-Emergency/database/01-emergency-schema.sql`. Hibernate conserve `ddl-auto=update` pour les évolutions compatibles.
4. Les scripts User déjà présents préparent la migration de MySQL; l'ancienne base n'est pas supprimée. N'exécutez pas les scripts d'import avant d'avoir exporté et vérifié les données.
5. Pour disposer du premier compte ADMIN, remplacez l'email et le hash dans `VetRDV-User/userservice/database/postgresql/04-bootstrap-admin-template.sql`. Générez le hash localement avec `BCryptPasswordEncoder` depuis le classpath Maven (ou une application locale qui utilise Spring Security Crypto), puis exécutez le script dans `user_db`. Le endpoint d'inscription public crée uniquement des Owners.

## Variables d'environnement

Configurez ces valeurs dans **Run > Edit Configurations > Environment variables** pour chaque run de service, ou dans l'environnement Windows qui lance `lancer-tout.bat` :

Configurez également `JAVA_HOME` avec le chemin du JDK 17 utilisé par IntelliJ (le dossier parent de `bin\java.exe`). Le script de démarrage vérifie cette variable avant d'ouvrir les applications.

```text
JWT_SECRET=<clé Base64 identique pour User et Gateway, au moins 32 octets décodés>
INTERNAL_API_KEY=<clé interne privée identique dans User, Appointment, Animal, Vet, MedicalRecord, Notification et Emergency>
USER_DB_URL=jdbc:postgresql://localhost:5432/user_db
USER_DB_USERNAME=<compte PostgreSQL>
USER_DB_PASSWORD=<mot de passe PostgreSQL>
EMERGENCY_DB_URL=jdbc:postgresql://localhost:5432/emergency_db
EMERGENCY_DB_USERNAME=<compte PostgreSQL>
EMERGENCY_DB_PASSWORD=<mot de passe PostgreSQL>
RABBITMQ_HOST=localhost
RABBITMQ_PORT=5672
RABBITMQ_USERNAME=guest
RABBITMQ_PASSWORD=guest
```

Générez localement des valeurs aléatoires au lieu d'utiliser ou de committer les exemples. Pour obtenir une clé Base64 de 32 octets sans l'écrire dans le dépôt, PowerShell peut affecter le résultat à une variable de session :

```powershell
$env:JWT_SECRET = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
$env:INTERNAL_API_KEY = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
```

Les deux valeurs doivent rester identiques entre les services concernés et Gateway/User. N'utilisez pas ces variables temporaires telles quelles pour plusieurs lancements IntelliJ; renseignez les valeurs générées dans les configurations locales correspondantes. Le mot de passe PostgreSQL n'est pas deviné par le projet.

Les services MySQL existants conservent leur configuration. Les URI MongoDB par défaut visent localhost:27017. Si RabbitMQ n'est pas installé, les API d'urgence restent disponibles, mais aucune livraison de notification AMQP ne peut être validée.

## Démarrage

1. Vérifiez que MySQL (3306), MongoDB (27017) et PostgreSQL (5432) sont démarrés. Le script ne démarre et n'arrête aucun service Windows.
2. Configurez les variables nécessaires ci-dessus.
3. Lancez `lancer-tout.bat` depuis le dossier principal. Il ouvre Eureka, les sept services puis la Gateway dans des fenêtres distinctes.
4. Vérifiez les applications dans [Eureka](http://localhost:8761) et contrôlez les logs de chaque fenêtre pour savoir si la base attendue est accessible.
5. Quand RabbitMQ est disponible, les queues `notification.emergency` et `notification.appointment` sont déclarées durablement par les services concernés.

## URLs utiles

- Eureka : [http://localhost:8761](http://localhost:8761)
- Swagger central : [http://localhost:8090/swagger-ui.html](http://localhost:8090/swagger-ui.html)
- Docs JSON Emergency : `http://localhost:8090/docs/emergency/v3/api-docs`
- Gateway Emergency : `http://localhost:8090/api/emergencies`
- User login : `POST http://localhost:8090/api/users/login`
- Notification : `http://localhost:8090/api/notifications`
- Les endpoints Actuator détaillés doivent être appelés directement sur le port du service; aucune route Gateway `/actuator/**` n'est déclarée.

## Workflow Emergency

1. Connectez un propriétaire via User Service; la réponse contient `token`, `id`, `role`.
2. Utilisez le token Bearer dans Postman. La Gateway vérifie sa signature et injecte les headers `X-User-Id`/`X-User-Role` à partir des claims signés.
3. `POST /api/emergencies` valide le propriétaire et l'animal via Eureka/Feign. L'urgence est créée même sans créneau.
4. `PUT /api/emergencies/{id}/assign` affecte un vétérinaire actif. `slotId` est facultatif; lorsqu'il est fourni, le service demande une réservation normale à Appointment Service, qui applique l'unicité atomique Mongo.
5. `PUT /api/emergencies/{id}/priority` réserve la validation de priorité au vétérinaire affecté ou à un administrateur.
6. Le vétérinaire affecté peut passer à `IN_PROGRESS`, `RESOLVED`; un propriétaire peut annuler sa propre urgence. Les événements `DECLARED`, `ASSIGNED`, `RESOLVED`, `CANCELLED` sont envoyés vers RabbitMQ et Notification les persiste en Mongo. Si le broker est arrêté au moment de publier, l'opération métier demeure enregistrée mais l'événement est perdu (aucune outbox de reprise n'est implémentée).
7. Le vétérinaire affecté peut consulter `GET /api/emergencies/{id}/medical-history`. Le service ne pose pas de diagnostic.

Transition valides : `PENDING -> ASSIGNED | CANCELLED`, `ASSIGNED -> IN_PROGRESS | CANCELLED`, `IN_PROGRESS -> RESOLVED | CANCELLED`. La priorité initiale est `MEDIUM`; seul le vétérinaire affecté ou un ADMIN peut la changer.

## Tests Postman et manuels

Importer [VetRDV-Integration.postman_collection.json](VetRDV-Integration.postman_collection.json), définir `baseUrl=http://localhost:8090`, se connecter, et copier `token` dans la variable collection `jwt` (la collection conserve le token automatiquement après le login).

Scénarios conseillés :

1. `POST /api/users` avec un mot de passe; vérifier que la réponse ne l'expose pas. `POST /api/users/login`; vérifier le token.
2. Sans token, essayer `GET /api/users/{id}` : 401. Avec token, consulter son compte; tenter celui d'un autre Owner : 403.
3. `POST /api/animals` avec l'identifiant du Owner connecté; essayer un autre `ownerId` : 403.
4. Créer une notification pour soi; vérifier le destinataire User. Tenter `GET` d'une notification appartenant à un autre Owner : 403.
5. Créer un rendez-vous avec un animal et un créneau disponibles; créer de nouveau avec le même créneau en parallèle : une réponse 201, l'autre 409. Annuler puis recréer : succès attendu.
6. Déclarer une urgence, tenter une affectation d'un vétérinaire non connecté : 403; affecter son propre compte VET; vérifier `ASSIGNED`, puis priorité, `IN_PROGRESS`, `RESOLVED`.
7. Avec RabbitMQ, vérifier la création des documents Notification après déclaration, affectation, résolution et annulation. Arrêter seulement le consommateur Notification puis reprendre : les messages déjà en queue demeurent dans la queue durable. Le broker arrêté pendant la publication entraîne la perte de cette notification, sans perte de l'urgence.
8. Vérifier les accès Swagger centralisés et les URL `/docs/<service>/v3/api-docs`.
9. Tester les endpoints Actuator localement : `/actuator/health`, `/actuator/info`, `/actuator/metrics`, `/actuator/loggers`; ne pas les tester via Gateway.

Pour les comptes Vet et ADMIN de démonstration, connectez-vous avec le compte ADMIN puis appelez `POST /api/users/admin` avec un rôle `VET` et un statut `ACTIVE`; connectez ensuite ce compte Vet pour obtenir `vetJwt`. Ne configurez pas `role=VET` sur l'inscription publique `POST /api/users`.

Pour Appointment, lancer le test de collision avec deux créations concurrentes, puis vérifier la libération après annulation. Pour Mongo historique, lire d'abord `VetRDV-Appointment/appointment-service/database/mongodb/01-prepare-legacy-appointments.sql` et suivre le script de préparation avant d'activer le nouvel index unique.

## Limites opérationnelles à valider

- RabbitMQ n'est pas installé/écoute pas dans l'environnement audité; l'installation doit inclure Erlang/OTP compatible avec la version RabbitMQ choisie. Une fois installé, vérifier 5672 et 15672 puis relancer les services.
- L'existence et les identifiants des bases `user_db` et `emergency_db` doivent être validés avec les variables privées du poste.
- Les appels Feign et JWT compilent mais le test bout-en-bout exige Eureka, Gateway et les sept applications démarrées avec leurs bases.
- Le port MongoDB, les bases et les collections sont vérifiés au démarrage effectif; aucun import ou effacement de données n'est lancé par les scripts du projet.
