@echo off
setlocal
REM VetRDV: verifie la configuration et lance Eureka, les 7 services puis la Gateway.
set "BASE=%~dp0"
set "MISSING=0"

if not defined JWT_SECRET (echo ERREUR: JWT_SECRET doit etre configure. & set "MISSING=1")
if not defined INTERNAL_API_KEY (echo ERREUR: INTERNAL_API_KEY doit etre configure. & set "MISSING=1")
if not defined JAVA_HOME (echo ERREUR: JAVA_HOME doit pointer vers un JDK 17. & set "MISSING=1")
if not defined USER_DB_USERNAME (echo ERREUR: USER_DB_USERNAME doit etre configure. & set "MISSING=1")
if not defined USER_DB_PASSWORD (echo ERREUR: USER_DB_PASSWORD doit etre configure. & set "MISSING=1")
if not defined EMERGENCY_DB_USERNAME (echo ERREUR: EMERGENCY_DB_USERNAME doit etre configure. & set "MISSING=1")
if not defined EMERGENCY_DB_PASSWORD (echo ERREUR: EMERGENCY_DB_PASSWORD doit etre configure. & set "MISSING=1")
if "%MISSING%"=="1" (echo Configurez les variables dans Windows ou IntelliJ puis relancez. & pause & exit /b 1)
if not exist "%JAVA_HOME%\bin\java.exe" (echo ERREUR: JAVA_HOME ne contient pas bin\java.exe. & pause & exit /b 1)

echo Verification des bases locales (sans les arreter ni les demarrer)...
powershell -NoProfile -Command "foreach($p in 3306,5432,27017){if(-not (Test-NetConnection 127.0.0.1 -Port $p -InformationLevel Quiet)){Write-Host ('AVERTISSEMENT: port de base indisponible: '+$p)}}"
powershell -NoProfile -Command "$used=Get-NetTCPConnection -State Listen -ErrorAction SilentlyContinue | Where-Object { $_.LocalPort -in 8761,8081,8082,8083,8084,8086,8087,8088,8090 }; if($used){$used | Format-Table LocalAddress,LocalPort,OwningProcess; exit 1}"
if errorlevel 1 (echo Un port applicatif est deja utilise. Aucun processus n'a ete arrete. Liberez le port identifie puis relancez. & pause & exit /b 1)
powershell -NoProfile -Command "if(-not (Test-NetConnection 127.0.0.1 -Port 5672 -InformationLevel Quiet)){Write-Host 'AVERTISSEMENT: RabbitMQ absent (5672); les urgences seront enregistrées mais les notifications ne seront pas livrées tant que le broker sera arrêté.'}"

echo [1/3] Eureka Server (8761)...
start "Eureka 8761" /D "%BASE%VetRDV-Eureka" cmd /k mvnw.cmd -f eureka-server\pom.xml spring-boot:run
echo Attente d'Eureka...
timeout /t 35 /nobreak >nul

echo [2/3] Sept microservices...
start "User 8081" /D "%BASE%VetRDV-User\userservice" cmd /k mvnw.cmd spring-boot:run
timeout /t 8 /nobreak >nul
start "Appointment 8082" /D "%BASE%VetRDV-Appointment\appointment-service" cmd /k mvnw.cmd spring-boot:run
timeout /t 8 /nobreak >nul
start "Vet 8083" /D "%BASE%VetRDV-Eureka" cmd /k mvnw.cmd spring-boot:run
timeout /t 8 /nobreak >nul
start "Animal 8084" /D "%BASE%VetRDV-Animal\animals" cmd /k mvnw.cmd spring-boot:run
timeout /t 8 /nobreak >nul
start "Notification 8086" /D "%BASE%notification-service" cmd /k mvnw.cmd spring-boot:run
timeout /t 8 /nobreak >nul
start "MedicalRecord 8087" /D "%BASE%VetRDV-Medical\medicalrecordservice" cmd /k mvnw.cmd spring-boot:run
timeout /t 8 /nobreak >nul
start "Emergency 8088" /D "%BASE%VetRDV-Emergency\emergency-service" cmd /k ..\..\VetRDV-Eureka\mvnw.cmd -f pom.xml spring-boot:run

echo Attente de l'enregistrement des microservices...
timeout /t 60 /nobreak >nul
echo [3/3] API Gateway (8090)...
start "Gateway 8090" /D "%BASE%VetRDV-Eureka" cmd /k mvnw.cmd -f gateway\pom.xml spring-boot:run

echo.
echo Lancement demande. Suivez chaque fenetre et verifiez http://localhost:8761.
echo Utilisez Ctrl+C dans la fenetre d'une application pour l'arreter.
pause
endlocal
