# PlatePilote — Production and Android beta runbook

This document describes the configuration contract for the production profile and the Android release workflow. It does not authorize provisioning cloud resources or publishing a release.

## 1. Backend production configuration

Activate the profile with:

```text
SPRING_PROFILES_ACTIVE=prod
```

The application listens on the platform-provided `PORT`, falling back to `8080` for local production-profile checks. The health endpoint is `/actuator/health`.

### Required runtime variables

| Variable | Purpose |
| --- | --- |
| `DB_URL` | PostgreSQL JDBC URL (prefer the provider's pooled endpoint where applicable) |
| `DB_USERNAME` / `DB_PASSWORD` | Database credentials |
| `REDIS_HOST` | Redis hostname; required because production cache mode is Redis |
| `REDIS_PORT` | Redis port; defaults to `6379` |
| `REDIS_PASSWORD` | Redis password, if required by the provider |
| `REDIS_SSL` | TLS for Redis; defaults to `true` |
| `JWT_SECRET` | Base64-encoded signing secret; store as a secret, never in source control |
| `MAIL_HOST` / `MAIL_PORT` | SMTP host and port |
| `BREVO_SMTP_USERNAME` / `BREVO_SMTP_KEY` | Brevo SMTP credentials (SMTP key, not the Brevo API key) |
| `R2_ENDPOINT` | Cloudflare R2 S3-compatible endpoint |
| `R2_REGION` | R2 signing region; defaults to `auto` |
| `R2_ACCESS_KEY` / `R2_SECRET_KEY` | R2 credentials |
| `R2_BUCKET` | Bucket name; defaults to the existing `mes-recettes-images` bucket |
| `R2_PUBLIC_URL_TEMPLATE` | Public object URL template configured for the bucket |
| `CORS_ALLOWED_ORIGINS` | Comma-separated exact frontend origins; do not use a wildcard with credentials |

### Optional integrations

Stripe remains disabled until all required Stripe values are configured. The application may start with these values empty, but billing operations must remain unavailable until configuration is complete:

- `STRIPE_SECRET_KEY`
- `STRIPE_WEBHOOK_SECRET`
- `STRIPE_PRICE_MONTHLY`
- `STRIPE_PRICE_YEARLY`

The following variables are also optional depending on enabled features: `AI_SERVICE_URL`, `USDA_API_KEY`, `THEMEALDB_API_KEY`, `EDAMAM_APP_ID`, `EDAMAM_APP_KEY`, `SPOONACULAR_API_KEY`, `NUTRITIONIX_APP_ID`, `NUTRITIONIX_APP_KEY`, `GOOGLE_OAUTH_CLIENT_IDS`, `APPLE_OAUTH_CLIENT_IDS`, and `FACEBOOK_OAUTH_CLIENT_ID`.

### Operational rules

- Inject credentials through the cloud provider's secret manager; never commit a populated `.env`, service key, or credential file.
- Flyway owns schema changes. Test the full migration chain against an empty PostgreSQL database and an upgrade path before a production migration.
- Hibernate remains in `validate` mode; do not switch production to `create`, `update`, or `create-drop`.
- Keep `RATE_LIMIT_TRUSTED_PROXIES` empty until the actual proxy chain has been verified. Do not trust arbitrary `X-Forwarded-For` values.
- Swagger UI and OpenAPI endpoints are disabled in the production profile.
- Confirm database backups, restore procedure, SMTP delivery, R2 read/write, Redis TLS, CORS, and health checks before public traffic.

## 2. Initial Cloud Run evaluation profile

These are conservative starting values for a later controlled evaluation, not a deployment instruction:

- Region: `europe-west3` (Frankfurt)
- Request-based CPU billing; minimum instances: `0`
- Initial maximum instances: `1`
- Initial allocation: `1 vCPU / 1 GiB RAM`
- Initial concurrency: `10`
- Container port: `8080` (Cloud Run supplies `PORT`)
- Startup/readiness health path: `/actuator/health`

A zero-cost deployment cannot be guaranteed: network egress to services outside the included free-tier region may be billable, and a billing account is required. No Cloud Run service, registry, build, or paid resource should be created until cost and billing ownership are explicitly approved.

## 3. Android beta release

The workflow is `.github/workflows/android-release.yml`. Manual builds are restricted to `release/production-readiness`; tagged builds use a `v*` tag.

Required repository variable:

- `PLATEPILOT_API_BASE_URL` — must be an HTTPS URL.

Required repository secrets:

- `ANDROID_KEYSTORE_BASE64`
- `ANDROID_KEYSTORE_PASSWORD`
- `ANDROID_KEY_PASSWORD`
- `ANDROID_KEY_ALIAS`

Firebase must be configured with all four variables or left entirely unset:

- `FIREBASE_ANDROID_API_KEY`
- `FIREBASE_ANDROID_APP_ID`
- `FIREBASE_MESSAGING_SENDER_ID`
- `FIREBASE_PROJECT_ID`

The workflow validates the keystore alias, runs Flutter analysis and tests, builds split APKs and an AAB, verifies signatures, generates SHA-256 checksums, removes signing material from the runner, and uploads artifacts. A successful workflow is not a substitute for installing and testing the beta on physical Android devices.

## 4. Local validation commands

Backend:

```bash
cd BackEnd
./mvnw -B verify
```

Full PostgreSQL/Testcontainers validation requires Docker. Do not set `DOCKER_DISABLED=true` for the release validation run; that flag intentionally skips Docker-gated integration tests.

Flutter:

```bash
cd FrontEnd
flutter pub get
flutter analyze
flutter test --coverage
```

The GitHub Actions runs must be checked against the exact same branch head SHA before marking CI acceptance criteria complete.
