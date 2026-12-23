@echo off
REM Lance Keycloak 26 dans Docker sur http://localhost:8180 et importe le realm "vetrdv" (vetrdv-realm.json).
REM Prerequis : Docker Desktop demarre.
cd /d "%~dp0"
docker start vetrdv-keycloak >nul 2>&1
if not errorlevel 1 (
  echo Conteneur vetrdv-keycloak deja cree : redemarre.
  goto fin
)
echo Creation du conteneur Keycloak (premier lancement : telechargement de l'image)...
docker run -d --name vetrdv-keycloak -p 8180:8080 ^
  -e KC_BOOTSTRAP_ADMIN_USERNAME=admin -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin ^
  -v "%cd%:/opt/keycloak/data/import" ^
  quay.io/keycloak/keycloak:26.4 start-dev --import-realm
:fin
echo.
echo Keycloak demarre en 30 a 60 secondes.
echo Console d'administration : http://localhost:8180   (admin / admin)   realm : vetrdv
pause
