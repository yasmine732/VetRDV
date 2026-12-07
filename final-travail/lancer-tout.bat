@echo off
REM ============================================================
REM  VetRDV - lance Eureka, les 6 microservices puis la Gateway
REM  Chaque service s'ouvre dans sa propre fenetre.
REM  Pour arreter un service : Ctrl+C dans sa fenetre.
REM  Prerequis : MySQL demarre (root sans mot de passe).
REM ============================================================
set "BASE=%~dp0"

echo [1/3] Eureka Server (8761)...
start "Eureka 8761" /D "%BASE%VetRDV-Eureka" cmd /k mvnw.cmd -f eureka-server\pom.xml spring-boot:run
echo Attente du demarrage d'Eureka (60 s)...
timeout /t 60 /nobreak >nul

echo [2/3] Microservices...
start "User 8081" /D "%BASE%VetRDV-User\userservice" cmd /k mvnw.cmd spring-boot:run
timeout /t 15 /nobreak >nul
start "Appointment 8082" /D "%BASE%VetRDV-Appointment\appointment-service" cmd /k mvnw.cmd spring-boot:run
timeout /t 15 /nobreak >nul
start "Vet 8083" /D "%BASE%VetRDV-Eureka" cmd /k mvnw.cmd spring-boot:run
timeout /t 15 /nobreak >nul
start "Animal 8084" /D "%BASE%VetRDV-Animal\animals" cmd /k mvnw.cmd spring-boot:run
timeout /t 15 /nobreak >nul
start "Notification 8086" /D "%BASE%notification-service" cmd /k mvnw.cmd spring-boot:run
timeout /t 15 /nobreak >nul
start "MedicalRecord 8087" /D "%BASE%VetRDV-Medical\medicalrecordservice" cmd /k mvnw.cmd spring-boot:run

echo Attente du demarrage des microservices (90 s)...
timeout /t 90 /nobreak >nul

echo [3/3] API Gateway (8090)...
start "Gateway 8090" /D "%BASE%VetRDV-Eureka" cmd /k mvnw.cmd -f gateway\pom.xml spring-boot:run

echo.
echo Tout est lance. Verifiez http://localhost:8761 dans environ 1 minute.
pause
