# eEarly Mobile Service (OSS)

Backend for the eEarly mobile app: onboarding, biometric measurement ingestion (REST + gRPC),
Keycloak-backed auth, and EHRbase (openEHR) integration.

Modules:

- `eearly` — Spring Boot app (run this)
- `eearly-mobile` — mobile-facing domain/services
- `eearly-backoffice` — backoffice-facing domain/services
- `eearly-common` — shared code, Keycloak/EHRbase clients, proto definitions

---

## Prerequisites

| Requirement | Version / note |
|-------------|----------------|
| Java | 22 |
| Maven | 3.9+ (wrapper `./mvnw` included) |
| Docker | local Postgres + Mailhog + nginx |
| Nexus | `https://nexus.result.si` (VPN); required to build, see below |

### Maven configuration

This project's internal `si.result.r3` library (`r3-rest-filter`) is resolved from Result's Nexus
(`https://nexus.result.si/repository/r3-release/`, declared in the root `pom.xml`) until it is
published publicly, so building (`mvn package`) needs access to it (VPN); reads are anonymous, so
no `~/.m2/settings.xml` credentials are needed for that.

### Related services (local E2E)

| Service | How to run | Host ports |
|---------|------------|------------|
| **Mobile Keycloak** | `eearly-mobile-module-keycloak` → see its README | `9091` (app), `9190` (mgmt) |
| **EHRbase** | `eearly-ehr-module-opensource` → `docker compose up -d` | `8000` (API), `9092` (EHR Keycloak) |
| **This service's infra** | this repo → `docker compose up -d` in `docker/` | DB `5433`, Mailhog `8025`/`1025`, nginx `80` |
| **This service (app)** | Maven on host, see below | REST `8081`, gRPC `8082` |

`eearly-admin-module-service-opensource` can be run against this service for the full apnea
analysis flow — see that repo's README.

---

## Quick start

### 1. Infrastructure

```bash
cd /path/to/eearly-mobile-module-service-opensource
docker compose -f docker/docker-compose.yml up -d
```

Starts:

- Postgres on `localhost:5433` (db/user/password `postgres`, per the top-level `.env`)
- Mailhog on `localhost:8025` (UI) / `1025` (SMTP)
- An nginx reverse proxy on `localhost:80` (fronts REST/gRPC + Keycloak — optional for local dev, safe to ignore if you call `8081`/`8082` directly)

### 2. Mobile Keycloak

Start `eearly-mobile-module-keycloak` locally (see its README) so it's reachable at
`http://localhost:9091`, realm `eearly-mobile`. Fetch client secrets from the admin console
(**Clients → <client> → Credentials**):

- `eearly-user-administrator` → `KEYCLOAK_ADMIN_CLIENT_SECRET`
- `admin-service` → used by `eearly-admin-module-service` (`MOBILE_KEYCLOAK_ADMIN_CLIENT_SECRET`), not needed by this service itself

### 3. Environment

Configuration layering: the core defaults live in the `eearly-common` library
(`eearly-common/src/main/resources/eearly-mobile-defaults.yml`) and have the lowest precedence.
The app's own `eearly/src/main/resources/application.yml` (app-level settings only), profile
files, environment variables and system properties override them. Libraries `eearly-common`,
`eearly-backoffice` and `eearly-mobile` are plain jars; only `eearly` is the runnable app. The
default logging policy (`logback-spring.xml`) is packaged in `eearly-common` too.

The app reads everything from environment variables (no `application-local.yaml` profile) —
Spring does **not** auto-load `.env`. Copy [`.env.example`](.env.example) to `.env`, fill in the
placeholders (Keycloak/EHR client secrets — see the comments in that file for where to get each
one), then:

```bash
set -a && source .env && set +a
```

before starting the JAR/`spring-boot:run`. Two things in there are easy to get wrong and worth
calling out specifically:

- `EHR_BASE_URL` must be the full REST API path, not just the host, **and** end with a trailing
  slash — `EhrbaseClient` uses it verbatim as its `WebClient` base URL and appends relative paths
  like `ehr/{id}`; without the trailing slash, URI resolution drops the last path segment (`v1`)
  instead of appending to it.
- `EHR_KEYCLOAK_CLIENT_SECRET` / `KEYCLOAK_ADMIN_CLIENT_SECRET`: the values checked into each
  Keycloak repo's `realm-config` are not reliably what's actually active on a running instance —
  fetch the real one from that Keycloak's own admin console (Clients → *client* → Credentials)
  once it's up.

| Variable | Default in code | Purpose |
|----------|-----------------|---------|
| `DB_SCHEMA` | `eearly_mobile` | Postgres schema (created automatically on startup, see note below) |
| `KEYCLOAK_REALM` | `eearly-mobile` | This service's realm |
| `KEYCLOAK_MOBILE_CLIENT_ID` | `eearly-mobile` | Public client used by the mobile app |
| `KEYCLOAK_ADMIN_SERVICE_CLIENT_ID` | `admin-service` | Client `eearly-admin-module-service` authenticates as |
| `MOBILE_KEYCLOAK_REALM` | `eearly-mobile` | Realm used for onboarding links |
| `MOBILE_KEYCLOAK_CLIENT_ID` | `eearly-mobile` | Client used for onboarding links |
| `ONBOARDING_CODE_VALIDITY` | `P30D` | How long an onboarding link stays valid (ISO-8601 such as `P30D`, or `30d`); a link works once |
| `ONBOARDING_RATE_LIMIT_PER_MINUTE` | `10` | Requests per minute and client address for the anonymous onboarding endpoints (`429` above it) |
| `ONBOARDING_RATE_LIMIT_TRUST_FORWARDED_FOR` | `false` | Use the first `X-Forwarded-For` address as the client address; only behind a proxy that sets the header |
| `EHR_KEYCLOAK_REALM` | `eearly-ehrbase` | EHR Keycloak realm |
| `EHR_KEYCLOAK_CLIENT_ID` | `ehrbase` | EHR Keycloak client |
| `ADMIN_SERVICE_URL` | empty | Base URL of the admin service's internal API; with the three below, enables telling it when a patient changes their language in the app. Left empty, nothing is sent |
| `ADMIN_KEYCLOAK_BASE_URL` | empty | Keycloak that issues this service's token for the admin service |
| `ADMIN_KEYCLOAK_REALM` | `eearly-admin` | Realm of that Keycloak |
| `ADMIN_KEYCLOAK_CLIENT_ID` | `eearly-mobile-service` | Client (client credentials) used for the call |
| `ADMIN_KEYCLOAK_CLIENT_SECRET` | empty | Secret of that client |

Push notifications (Firebase) are **not included** in this OSS build — `sendNotificationForToken`,
`notifyAboutNewSchedules`, and `sendMeasurementReminder` are no-ops (they log and return, no
Firebase SDK/credentials involved). The gRPC/REST methods and their proto contracts are unchanged,
so existing clients still work; they just won't receive a push notification.

The bundled migration (`eearly-common/src/main/resources/db/migration/common/V1__consolidated_schema.sql`)
runs automatically on every startup via the app's own `FlywayInitializer`, which creates the
`DB_SCHEMA` schema and tables for you if they don't already exist. This is independent of
`spring.flyway.enabled` (`false` by default in the core defaults) — **do not** set
`SPRING_FLYWAY_ENABLED=true`, it only turns on Spring Boot's own Flyway autoconfiguration, which
registers a bean with the same name as `FlywayInitializer` and crashes the app on startup.

### 4. Generate proto / gRPC classes

```bash
./mvnw generate-sources
```

(Also runs automatically as part of `package`/`install`.)

### 5. Build

```bash
./mvnw clean install -DskipTests
```

### 6. Run

```bash
./mvnw -pl eearly -am spring-boot:run
```

or, after building a jar:

```bash
java -jar eearly/target/eearly.jar
```

- REST: `http://localhost:8081`
- gRPC: `localhost:8082`

---

## Example: push and read back a measurement (curl + grpcurl)

This creates a user, gets a patient JWT, and writes a heart-rate + SpO₂ measurement to EHRbase —
entirely against this service, with no admin-service involved except to obtain the one token
needed below.

### 1. Get a token authorized to create users

`POST /api/v1/onboarding/create-user` and `POST /api/v1/onboarding/users/{userId}/onboarding-link`
require the realm role `onboard-patient` (see `WebSecurityConfiguration`). The `admin-service`
client's service account carries that role, so get a token as that client:

```bash
export ADMIN_SERVICE_SECRET=<from mobile Keycloak: Clients -> admin-service -> Credentials>

export SERVICE_TOKEN=$(curl -s -X POST \
  http://localhost:9091/realms/eearly-mobile/protocol/openid-connect/token \
  -H 'Content-Type: application/x-www-form-urlencoded' \
  -d 'grant_type=client_credentials' \
  -d 'client_id=admin-service' \
  -d "client_secret=${ADMIN_SERVICE_SECRET}" \
  | jq -r '.access_token')
```

### 2. Create a user

```bash
curl -s -X POST http://localhost:8081/api/v1/onboarding/create-user \
  -H "Authorization: Bearer ${SERVICE_TOKEN}" \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Test","lastName":"User","email":"test.'"$(date +%s)"'@example.com"}' \
  | tee /tmp/user.json | jq .

export USER_ID=$(jq -r '.user.id' /tmp/user.json)
export ONBOARDING_CODE=$(jq -r '.onboardingUrl' /tmp/user.json | awk -F/ '{print $NF}')
```

`onboardingUrl` in the response is `<ONBOARDING_BASE_URL>/{code}`, where `{code}` is a one-time
onboarding code (43 URL-safe characters). The app takes the link, appends `/configuration` and
redeems the code at `/api/v1/onboarding/{code}/configuration` (next step); the response carries
the patient's `userId`. Opening the link in a
browser (`GET /api/v1/onboarding/{code}`) only redirects to the app store and does not use up the code. A code is valid for
`ONBOARDING_CODE_VALIDITY` (default 30 days) and works once. To give an existing patient a new
link, call `POST /api/v1/onboarding/users/{userId}/onboarding-link` with the same service token; it
returns `{"onboardingUrl": "..."}` and any earlier unused link stops working.

### 3. Get the patient JWT

```bash
curl -s "http://localhost:8081/api/v1/onboarding/${ONBOARDING_CODE}/configuration" \
  | tee /tmp/config.json | jq .

export ACCESS_TOKEN=$(jq -r '.accessToken' /tmp/config.json)
```

The code is used up by this call: repeating it, or using an unknown, expired or malformed code,
returns the same `404` (as do links in the old `/{userId}` format). The endpoint is anonymous and limited per client address
(`ONBOARDING_RATE_LIMIT_PER_MINUTE`, default 10 per minute; `429` when exceeded). Behind a reverse
proxy that sets `X-Forwarded-For`, set `ONBOARDING_RATE_LIMIT_TRUST_FORWARDED_FOR=true` so the
limit applies per client and not per proxy. Onboarding codes are never written to the service's
logs; the bundled nginx configuration masks them in its access log as well.

### 4. Push measurements (gRPC)

One measurement type per call — mixing types in one `CreateMeasurement` call only writes the
first type's composition. The two type ids below are seeded by this repo's own Flyway migration
(`V1__consolidated_schema.sql`), which runs automatically on first startup.

```bash
# Heart rate
grpcurl -plaintext \
  -H "Authorization: Bearer ${ACCESS_TOKEN}" \
  -d '{"measurements":[{"measurementTypeId":"3d51f149-4eb2-42af-b217-8f5a754968eb","value":72,"measuredAt":"2026-09-15 10:00:00.000","measurementBatchId":"hr-1"}]}' \
  localhost:8082 si.result.eearly.genproto.MeasurementService/CreateMeasurement

# SpO2 (separate call, separate batch id)
grpcurl -plaintext \
  -H "Authorization: Bearer ${ACCESS_TOKEN}" \
  -d '{"measurements":[{"measurementTypeId":"0ecc92b4-dd67-4ed0-952d-cbbd05026332","value":97,"measuredAt":"2026-09-15 10:00:00.000","measurementBatchId":"spo2-1"}]}' \
  localhost:8082 si.result.eearly.genproto.MeasurementService/CreateMeasurement
```

Both calls should return `{}` on success — that's the real confirmation the write reached EHRbase.

### 5. Read the measurements back

`GetMeasurementsForUser` takes a caller-supplied `userId`, so only the admin service client
(`KEYCLOAK_ADMIN_SERVICE_CLIENT_ID`, matched against the token's `client_id` claim) may call it;
use the `SERVICE_TOKEN` from step 1. A patient token is rejected with `PERMISSION_DENIED`.
Patients call `GetMeasurements` (no `userId`), which resolves the user from the JWT itself,
same request shape otherwise.

**Careful: this is a different timestamp format than `CreateMeasurement` used above** —
`startDateTime`/`endDateTime` here are parsed as `OffsetDateTime`/`ZonedDateTime` (ISO-8601 with
a zone, e.g. `...Z`), not the space-separated `yyyy-MM-dd HH:mm:ss.SSS` `measuredAt` uses.

```bash
grpcurl -plaintext \
  -H "Authorization: Bearer ${SERVICE_TOKEN}" \
  -d "{\"userId\":\"${USER_ID}\",\"measurementTypes\":[\"HEART_RATE\",\"OXYGEN_SATURATION\"],\"startDateTime\":\"2026-09-15T09:00:00Z\",\"endDateTime\":\"2026-09-15T11:00:00Z\",\"page\":0,\"size\":10}" \
  localhost:8082 si.result.eearly.genproto.MeasurementService/GetMeasurementsForUser
```

The response's `measurements` array should contain the entries you pushed in step 4, matching
`measurementTypeId`, `value`, `measuredAt`, and `measurementBatchId`.

---

## Getting a JWT for gRPC calls (Postman)

1. Ask a Keycloak admin to create an account for you, or use your own Keycloak account.
2. In Postman, create an environment for Keycloak access with variables:

   ```yaml
   server: https://keycloak.result.si   # or http://localhost:9091 for local Keycloak
   realm: eEarly                        # or eearly-mobile for local Keycloak
   clientId: eearly-mobile
   user: your keycloak user
   password: your keycloak password
   ```

   ![img.png](img.png)

3. Create a POST request:
   - Select the environment created above.
   - URL: `{{server}}/realms/{{realm}}/protocol/openid-connect/token`
   - Body parameters as shown:

     ![img_1.png](img_1.png)

   - Send. Response:

     ![img_2.png](img_2.png)

   - Check your email for the OTP Keycloak sends, copy it into the `email_otp` body parameter, and resend the request. Response:

     ![img_3.png](img_3.png)

   - Copy the `access_token` value.
4. Use that value as a Bearer token (Authorization tab) on your gRPC request — it should now be authenticated.

---

## Generating EHRbase classes

EHRbase (openEHR) classes are generated by running the generator plugin inside the `eearly-common` module:

```bash
./mvnw -pl eearly-common generate-sources
```

---

## Push notifications

This build ships no push notification provider. The calls that would send a push (a new schedule,
a measurement reminder, and the token notification RPC) are logged at DEBUG level and nothing is
sent. The token notification RPC returns an empty message id.

To send them, provide a bean of type `si.result.eearly.service.push.PushNotificationService` from
an add-on module on the classpath. Its bean replaces the default logging implementation, which
registers only when no other `PushNotificationService` bean exists.

## Using the core as a library

The library modules and the BOM `eearly-mobile-bom` are published by internal CI from `main` (snapshots) and from
`v*` tags (releases). The runnable `eearly` application is not published. Import the BOM and add the library modules
you need without versions:

```xml
<dependencyManagement>
  <dependencies>
    <dependency>
      <groupId>si.result.eearly</groupId>
      <artifactId>eearly-mobile-bom</artifactId>
      <version>1.0.0-SNAPSHOT</version>
      <type>pom</type>
      <scope>import</scope>
    </dependency>
  </dependencies>
</dependencyManagement>

<dependencies>
  <dependency>
    <groupId>si.result.eearly</groupId>
    <artifactId>eearly-mobile</artifactId>
  </dependency>
</dependencies>
```

For local development, run `./mvnw install` to put the artifacts into your local Maven repository.

### Testing add-ons against the core

`eearly-mobile-test-support` contains the fixtures for tests of modules built on the core (Docker
required). Declare it in test scope; the version comes from the BOM:

```xml
<dependency>
  <groupId>si.result.eearly</groupId>
  <artifactId>eearly-mobile-test-support</artifactId>
  <scope>test</scope>
</dependency>
```

| Class | Purpose |
|---|---|
| `CoreTestEnvironment` | Context initializer: fake configuration, a stub token issuer, random ports, the migrated database |
| `CorePostgres` | One PostgreSQL container per JVM (`-Deearly.test.postgres-image` overrides the image) |
| `CoreJwts`, `CoreSecurity` | Patient, admin service and other client tokens; run code as a caller |
| `ProfileBuilder`, `MeasurementBuilder`, `ScheduleBuilder`, `TestCaretaker`, `CoreMeasurementType` | Test data |
| `CoreFakePortsConfiguration` | Recording fakes for push, admin service, Keycloak and EHR |

The test application must scan the core the same way a real one does (components, entities and JPA
repositories under `si.result.eearly`):

```java
@SpringBootTest(classes = MyAddonTestApplication.class)
@ContextConfiguration(initializers = CoreTestEnvironment.class)
@Import(CoreFakePortsConfiguration.class)
class MyAddonTest {

  @Autowired ProfileServiceGrpcFacade profiles;
  @Autowired ProfileRepository profileRepository;
  @Autowired RecordingAdminServiceClient adminService;

  @Test
  void patientChangesLanguage() {
    UUID userId = profileRepository.save(ProfileBuilder.profile().build()).getUserId();

    var response = CoreSecurity.callAs(CoreJwts.patient(userId), () -> profiles.updateLanguage(
        UpdateLanguageRequest.newBuilder().setLanguage("en").build()));

    assertEquals("en", response.getLanguage());
    assertEquals(1, adminService.languageChanges().size());
  }
}
```

Calling a facade directly skips the gRPC access rules. The database and the cached context are shared
between tests, so use new ids and `reset()` the fakes.

### Versioning and releases

All POMs, including the BOM, carry the same literal version. A release sets that version in every `pom.xml`,
tags the commit `v<version>`, and then sets the next `-SNAPSHOT` version.

---

## Troubleshooting

### Nexus / Maven resolve failure

This project's internal `si.result.r3:r3-rest-filter` library is resolved from Result's Nexus until
it is published publicly, so `mvn package` needs VPN access to `https://nexus.result.si`. If you hit a
resolve failure for other artifacts, it's most likely a public one (Maven Central); retry, or check
your network.

### App fails on startup with a missing/unset environment variable

Most config keys in the core defaults (`eearly-common/src/main/resources/eearly-mobile-defaults.yml`) have no default — double-check
the exports in [Environment](#3-environment) above, in particular `DB_URL`, `DB_USERNAME`,
`DB_PASSWORD`, `KEYCLOAK_URL`, `EHR_BASE_URL`, `EHR_KEYCLOAK_BASE_URL`,
`EHR_KEYCLOAK_CLIENT_SECRET`, `ONBOARDING_API_BASE_URL`, `ONBOARDING_BASE_URL`,
`MOBILE_APP_STORE_FALLBACK_URL`, `MOBILE_KEYCLOAK_BASE_URL`, `MOBILE_KEYCLOAK_HOST`.
(`LOGGING_FILE_PATH` is the exception — it now defaults to `./logs/eearly-mobile.log` if unset.)

### 401 from Keycloak

Confirm `KEYCLOAK_URL`/`MOBILE_KEYCLOAK_BASE_URL` point at a running Keycloak with the
`eearly-mobile` realm imported, and that client secrets match what's configured in that realm's
**Credentials** tab.

---

## Related repositories

- [eearly-mobile-module-keycloak](https://github.com/e-early/eearly-mobile-module-keycloak.git) — this service's Keycloak realm/image
- [eearly-admin-module-service-opensource](https://github.com/e-early/eearly-admin-module-service.git) — admin backend that talks to this service (measurements, onboarding)
- [eearly-ehr-module-opensource](https://github.com/e-early/eearly-ehr-module-service.git) — EHRbase + EHR Keycloak
