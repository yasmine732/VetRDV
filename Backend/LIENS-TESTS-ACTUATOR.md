# VetRDV - Liens de test Actuator

Lancer d'abord MySQL, puis `lancer-tout.bat`. Ouvrir les liens dans le navigateur (ou en GET dans Postman).

## Eureka

- Dashboard : http://localhost:8761
- Registre complet (XML) : http://localhost:8761/eureka/apps

## User Service (8081)

> Attention : ce service est protege par Spring Security (JWT). Tant que `/actuator/**` n'est pas ajoute aux chemins autorises dans `SecurityConfig.java`, ces liens repondent 401/403.

- Liste des endpoints Actuator : http://localhost:8081/actuator
- Health : http://localhost:8081/actuator/health
- Info : http://localhost:8081/actuator/info
- Metrics (liste) : http://localhost:8081/actuator/metrics
- Requetes HTTP (COUNT, MAX) : http://localhost:8081/actuator/metrics/http.server.requests
- Requetes HTTP reussies (200) : http://localhost:8081/actuator/metrics/http.server.requests?tag=status:200
- Memoire utilisee : http://localhost:8081/actuator/metrics/jvm.memory.used
- Threads actifs : http://localhost:8081/actuator/metrics/jvm.threads.live
- Temps de fonctionnement : http://localhost:8081/actuator/metrics/process.uptime

## Appointment Service (8082)

- Liste des endpoints Actuator : http://localhost:8082/actuator
- Health : http://localhost:8082/actuator/health
- Info : http://localhost:8082/actuator/info
- Metrics (liste) : http://localhost:8082/actuator/metrics
- Requetes HTTP (COUNT, MAX) : http://localhost:8082/actuator/metrics/http.server.requests
- Requetes HTTP reussies (200) : http://localhost:8082/actuator/metrics/http.server.requests?tag=status:200
- Memoire utilisee : http://localhost:8082/actuator/metrics/jvm.memory.used
- Threads actifs : http://localhost:8082/actuator/metrics/jvm.threads.live
- Temps de fonctionnement : http://localhost:8082/actuator/metrics/process.uptime

## Vet Service (8083)

- Liste des endpoints Actuator : http://localhost:8083/actuator
- Health : http://localhost:8083/actuator/health
- Info : http://localhost:8083/actuator/info
- Metrics (liste) : http://localhost:8083/actuator/metrics
- Requetes HTTP (COUNT, MAX) : http://localhost:8083/actuator/metrics/http.server.requests
- Requetes HTTP reussies (200) : http://localhost:8083/actuator/metrics/http.server.requests?tag=status:200
- Memoire utilisee : http://localhost:8083/actuator/metrics/jvm.memory.used
- Threads actifs : http://localhost:8083/actuator/metrics/jvm.threads.live
- Temps de fonctionnement : http://localhost:8083/actuator/metrics/process.uptime

## Animal Service (8084)

- Liste des endpoints Actuator : http://localhost:8084/actuator
- Health : http://localhost:8084/actuator/health
- Info : http://localhost:8084/actuator/info
- Metrics (liste) : http://localhost:8084/actuator/metrics
- Requetes HTTP (COUNT, MAX) : http://localhost:8084/actuator/metrics/http.server.requests
- Requetes HTTP reussies (200) : http://localhost:8084/actuator/metrics/http.server.requests?tag=status:200
- Memoire utilisee : http://localhost:8084/actuator/metrics/jvm.memory.used
- Threads actifs : http://localhost:8084/actuator/metrics/jvm.threads.live
- Temps de fonctionnement : http://localhost:8084/actuator/metrics/process.uptime

## Notification Service (8086)

- Liste des endpoints Actuator : http://localhost:8086/actuator
- Health : http://localhost:8086/actuator/health
- Info : http://localhost:8086/actuator/info
- Metrics (liste) : http://localhost:8086/actuator/metrics
- Requetes HTTP (COUNT, MAX) : http://localhost:8086/actuator/metrics/http.server.requests
- Requetes HTTP reussies (200) : http://localhost:8086/actuator/metrics/http.server.requests?tag=status:200
- Memoire utilisee : http://localhost:8086/actuator/metrics/jvm.memory.used
- Threads actifs : http://localhost:8086/actuator/metrics/jvm.threads.live
- Temps de fonctionnement : http://localhost:8086/actuator/metrics/process.uptime

## MedicalRecord Service (8087)

- Liste des endpoints Actuator : http://localhost:8087/actuator
- Health : http://localhost:8087/actuator/health
- Info : http://localhost:8087/actuator/info
- Metrics (liste) : http://localhost:8087/actuator/metrics
- Requetes HTTP (COUNT, MAX) : http://localhost:8087/actuator/metrics/http.server.requests
- Requetes HTTP reussies (200) : http://localhost:8087/actuator/metrics/http.server.requests?tag=status:200
- Memoire utilisee : http://localhost:8087/actuator/metrics/jvm.memory.used
- Threads actifs : http://localhost:8087/actuator/metrics/jvm.threads.live
- Temps de fonctionnement : http://localhost:8087/actuator/metrics/process.uptime

## API Gateway (8090)

- Liste des endpoints Actuator : http://localhost:8090/actuator
- Health : http://localhost:8090/actuator/health
- Info : http://localhost:8090/actuator/info
- Metrics (liste) : http://localhost:8090/actuator/metrics
- Requetes HTTP (COUNT, MAX) : http://localhost:8090/actuator/metrics/http.server.requests
- Requetes HTTP reussies (200) : http://localhost:8090/actuator/metrics/http.server.requests?tag=status:200
- Memoire utilisee : http://localhost:8090/actuator/metrics/jvm.memory.used
- Threads actifs : http://localhost:8090/actuator/metrics/jvm.threads.live
- Temps de fonctionnement : http://localhost:8090/actuator/metrics/process.uptime

## Test de panne (base de donnees)

1. XAMPP : Stop sur MySQL.
2. Ouvrir un lien Health ci-dessus : `"status": "DOWN"` (code HTTP 503).
3. Dashboard Eureka : les services avec MySQL passent DOWN apres environ 30 s (la Gateway reste UP).
4. XAMPP : Start sur MySQL, tout repasse UP apres environ 30 s.

## Pour avoir des chiffres dans http.server.requests

Appeler plusieurs fois un endpoint du service avant d'ouvrir la metrique, par exemple :

- Appointment : http://localhost:8082/appointments?vetId=2
- Vet : http://localhost:8083/vets
- Animal : http://localhost:8084/animals
- MedicalRecord : http://localhost:8087/api/medical-records
- Notification : http://localhost:8086/notifications
- Via la Gateway : http://localhost:8090/api/appointments?vetId=2
