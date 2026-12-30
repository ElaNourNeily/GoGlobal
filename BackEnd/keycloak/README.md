# SkillForge Keycloak local demo

The existing realm is **Skill-Forge** (case and hyphen matter).

| Component | Settings |
| --- | --- |
| Keycloak | http://localhost:8080 |
| Realm | Skill-Forge |
| Issuer | http://localhost:8080/realms/Skill-Forge |
| Existing API client / required access-token audience | API Gateway |
| Public Angular client | skillforge-web |
| Angular origin | http://localhost:4200 |
| API Gateway | http://localhost:8086 |
| Eureka | http://localhost:8761 |

The local Keycloak server was configured in place with realm roles STUDENT,
TEACHER, ORGANIZER, WORKSHOP_MANAGER, CERTIFIER and ADMIN. The original API Gateway
client was preserved. The Angular client has authorization code flow with PKCE
S256, no client secret, direct grants disabled, and an audience mapper that puts
API Gateway into access tokens. Two local demo users have been set up. Their
passwords are not stored in the project.

## Start

On Windows, double-click `Start-Keycloak.bat` in the web project root. Keep its terminal open.

The local installation is now in the web project folder (`web/keycloak-26.8.2`). From the web project root, run in PowerShell:
```powershell
$env:JAVA_HOME = "$HOME\.jdks\ms-21.0.10"
Set-Location .\keycloak-26.8.2
.\bin\kc.bat start-dev --db=dev-file --http-host=127.0.0.1 --http-port=8080
```

Admin console: http://localhost:8080/admin

The saved realm is already configured. For a different machine with NO existing
realm, import the supplied JSON using `kc.bat import --file <path-to-skillforge-realm.json> --override=false`.
Do not overwrite an existing realm; it contains your users, roles and clients.

Start RabbitMQ, databases, Eureka, and the microservices as documented in the
backend README, then restart the API Gateway to load the updated configuration.

## Angular

Install keycloak-js in the actual Angular application. Configure the adapter:
```ts
const keycloak = new Keycloak({
  url: 'http://localhost:8080',
  realm: 'Skill-Forge',
  clientId: 'skillforge-web'
});
await keycloak.init({ onLoad: 'login-required', pkceMethod: 'S256' });
```

Refresh the access token before API requests and add
`Authorization: Bearer <access_token>` to requests to http://localhost:8086/api/v1/.
Use access tokens, not ID tokens. Do not store the token in localStorage or
embed a client secret in Angular.

## Verification

- Public GET /actuator/health returns 200.
- GET /api/v1/formations without a token returns 401.
- STUDENT POST /api/v1/formations returns 403.
- TEACHER may write catalogue resources, with payload validation by MS1.
- Angular CORS preflight permits Authorization and Content-Type from localhost:4200.
- The gateway validates JWT signature, expiry, issuer and audience and overwrites
  client-supplied X-User-Id with the authenticated subject for legacy services.
- Internal routes are blocked by the gateway.

**Development only:** services currently bind to localhost and are not
all independently JWT-protected. Never expose their ports directly or claim
production-ready object-level authorization. Angular is implemented; the sixth microservice remains deferred.

References:
https://www.keycloak.org/securing-apps/javascript-adapter
https://docs.spring.io/spring-security/reference/reactive/oauth2/resource-server/jwt.html

## Self-registration

Angular now has a **Créer un compte étudiant** button that opens Keycloak's real
registration page using Authorization Code + PKCE. Keycloak handles username,
email, name and password directly; no password or administrative token is sent to Angular.

In the local realm, self-registration is enabled, duplicate emails disabled and
passwords require at least eight characters. STUDENT is a composite of
default-roles-skill-forge. A newly registered user therefore gets only STUDENT
as a SkillForge business role; administrator-assigned teaching/management roles
remain separate. Do not grant staff roles through public registration.

The custom SkillForge login theme is saved in themes/skillforge/login. On another
installation, copy themes/skillforge to Keycloak's themes folder and select it
under Realm settings > Themes > Login theme. No restart was required for this
local development server.

For staff access, an administrator can manage each registered user's role mappings
in the Keycloak Admin Console. Self-registration is intended for the local demo;
for public deployment configure verified email, HTTPS and account abuse controls.
