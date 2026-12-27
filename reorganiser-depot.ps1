# Réorganise le dépôt selon la grille de la validation 2 :
#   final-travail\          -> Backend\
#   final-travail\frontend\ -> Frontend\
#   ci-github-actions.yml   -> .github\workflows\ci.yml
# A lancer UNE fois depuis la racine du dépôt, IntelliJ / VS Code fermés :
#   powershell -ExecutionPolicy Bypass -File .\reorganiser-depot.ps1
$ErrorActionPreference = 'Stop'
Set-Location $PSScriptRoot
$utf8 = New-Object System.Text.UTF8Encoding($false)

if (Test-Path .\final-travail) {
  Push-Location .\final-travail
  docker compose down          # libère les fichiers montés (les données des bases sont conservées)
  Pop-Location
  Rename-Item .\final-travail Backend
  Write-Host "final-travail -> Backend"
}
if (Test-Path .\Backend\frontend) {
  Move-Item .\Backend\frontend .\Frontend
  Write-Host "Backend\frontend -> Frontend"
}
# Le docker-compose pointe maintenant vers ..\Frontend
$compose = Join-Path $PWD 'Backend\docker-compose.yml'
$text = [IO.File]::ReadAllText($compose)
$text = $text.Replace('./frontend/', '../Frontend/')
[IO.File]::WriteAllText($compose, $text, $utf8)
# Pipeline d'integration continue GitHub Actions
if (Test-Path .\ci-github-actions.yml) {
  New-Item -ItemType Directory -Force .\.github\workflows | Out-Null
  Move-Item -Force .\ci-github-actions.yml .\.github\workflows\ci.yml
  Write-Host "CI -> .github\workflows\ci.yml"
}
Write-Host "docker-compose.yml mis a jour. Relancez : cd Backend ; docker compose up -d --build"
