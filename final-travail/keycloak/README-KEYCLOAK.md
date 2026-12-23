# Keycloak dans VetRDV (ateliers « Sécurité MS avec Keycloak » et « Keycloak Gateway »)

La Gateway (8090) est un **OAuth2 Resource Server** : elle accepte **deux** sortes de tokens.

| Token | Obtenu par | Vérifié par la Gateway avec |
|---|---|---|
| JWT VetRDV (inchangé) | `POST /api/users/login` | `JWT_SECRET` (HS256) |
| Access token Keycloak | Keycloak, realm `vetrdv`, client `gateway` | clés publiques du realm (signature, émetteur, expiration) |

Dans les deux cas, la Gateway applique les mêmes règles de rôles, puis transmet `X-User-Id`, `X-User-Role`
et `X-Auth-Provider` (`vetrdv` ou `keycloak`) aux microservices. Si Keycloak est arrêté, le JWT VetRDV marche toujours.

## 1. Démarrer Keycloak
Docker Desktop démarré, puis double-clic sur `demarrer-keycloak.bat`.
Console : http://localhost:8180 (admin / admin) → realm **vetrdv**.

Le realm importé contient :
- les rôles de realm `OWNER`, `VET`, `ADMIN` ;
- le client `gateway` (confidentiel, secret `vetrdv-gateway-secret`, Root URL http://localhost:8090,
  Standard flow + Direct access grants + Service accounts) ;
- l'attribut utilisateur `userId` envoyé dans le token (claim `userId`) ;
- 3 utilisateurs de test :

| Utilisateur | Mot de passe | Rôle | userId |
|---|---|---|---|
| owner | Owner123! | OWNER | 1 |
| vet | Vet12345! | VET | 2 |
| admin | Admin123! | ADMIN | 3 |

`userId` doit être l'id du même compte dans `user_db` (table `users`). Pour le changer :
Users → (utilisateur) → Attributes → `userId` → Save.

## 2. Obtenir un token dans Postman
Onglet **Authorization** → Type **OAuth 2.0** → Configure New Token :
- Token Name : `KeycloakToken`
- Grant type : **Password Credentials** (utilisateur owner/vet/admin) ou **Client Credentials** (comme l'atelier Gateway)
- Access Token URL : `http://localhost:8180/realms/vetrdv/protocol/openid-connect/token`
  (Realm settings → Endpoints → OpenID Endpoint Configuration → `token_endpoint`)
- Client ID : `gateway` — Client Secret : `vetrdv-gateway-secret`
- Username / Password : ceux du tableau (Password Credentials seulement)
- Client Authentication : Send as Basic Auth header

**Get New Access Token** → **Use Token**.
Un token Client Credentials a le rôle ADMIN et `userId = 0`.

## 3. Tests
| Requête via la Gateway | Attendu |
|---|---|
| `GET http://localhost:8090/api/appointments` sans token | 401 |
| la même avec le token Keycloak de `owner` | 200 |
| `POST /api/appointments` avec le token Keycloak de `vet` | 403 (seuls OWNER/ADMIN créent) |
| `POST /api/appointments` avec le token Keycloak de `owner` | 201 |
| token Keycloak expiré ou modifié | 401 |
| ancien token VetRDV (`/api/users/login`) | fonctionne toujours |

## Fichiers concernés (Gateway)
- `pom.xml` : `spring-boot-starter-security-oauth2-resource-server`
- `security/SecurityConfig.java` : chaîne Spring Security WebFlux
- `security/KeycloakConfig.java` : décodeur des tokens Keycloak
- `security/JwtGatewayFilter.java` : accepte les deux tokens
- `application.properties` : `spring.security.oauth2.resourceserver.jwt.issuer-uri` / `jwk-set-uri`
  (désactiver avec la variable `KEYCLOAK_ENABLED=false`)
