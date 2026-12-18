# HospitalManagement backend

Hosting: Vercel project `neo254155-4565/hospital-management-backend`.
Database: Neon PostgreSQL resource `hospital-management-db`, Free plan, Singapore.
API prefix: `/api/v1`.

## Configuration

`src/main/resources/application.properties` reads credentials from environment
variables. The hosting integration supplies `PGHOST`, `PGDATABASE`, `PGUSER`, and
`PGPASSWORD`. `JWT_SECRET_KEY` is a separate production Secret in Vercel.

The private `.env` in this project contains the provisioned database credentials
and signing key for local startup. Spring loads it when started from this folder.
Do not commit or upload `.env`; Git, Docker, and Vercel upload rules exclude it.
Use `.env.example` to see the required variable names.

The database uses TLS and a small connection pool. Schema changes use
`DB_DDL_AUTO=update` by default, so restarting the application preserves records.
The sample `data.sql` is disabled because it predates the current user relationships.
For a mature production service, use reviewed migrations and set
`DB_DDL_AUTO=validate` instead.

## Run and test

Use Java 21 or later. From this folder:

```sh
./mvnw spring-boot:run
./mvnw test
```

On Windows, use `mvnw.cmd` instead of `./mvnw`.
Tests use an isolated H2 database and never load the production `.env`.
`DeploymentSmokeTests` exercises signup, login, profile ownership, appointment
creation, role enforcement, and invalid-token handling.

## Deploy again

After signing in to the Vercel CLI, from this folder:

```sh
npx vercel deploy --prod --scope neo254155-4565
```

The included Dockerfile builds the executable Spring Boot JAR with Java 21.
`PORT=8080` is configured in Vercel. The app and database run in Singapore.
This deployment uses uploaded local source; it is not connected to automatic Git
deployments.

## API checks

- `GET /api/v1/public/doctors` is public and reads PostgreSQL.
- `POST /api/v1/auth/signup` accepts `username`, `password`, and `name`.
- `POST /api/v1/auth/login` returns the JWT and user ID.
- `GET /api/v1/patients/profile` requires `Authorization: Bearer <jwt>`.
- `POST /api/v1/patients/appointments` requires a patient JWT, `doctorId`,
  `appointmentTime`, and optionally `reason`. The authenticated patient owns
  the appointment; another patient's ID is rejected.

Public signup always creates a PATIENT. Administrative roles must be assigned
through a trusted database/admin process.

## Optional social login

Email/password login works without OAuth. To enable Google and GitHub login, set
`GOOGLE_CLIENT_ID`, `GOOGLE_CLIENT_SECRET`, `GITHUB_CLIENT_ID`, and
`GITHUB_CLIENT_SECRET` in Vercel, set `SPRING_PROFILES_ACTIVE=oauth`, and redeploy.
Register these HTTPS callbacks with the providers, using the production host:

- `/api/v1/login/oauth2/code/google`
- `/api/v1/login/oauth2/code/github`

Twitter was not implemented by the existing login handler and is not enabled.

## Current production deployment

API base: https://hospital-management-backend-beta.vercel.app/api/v1
Public database-backed check: https://hospital-management-backend-beta.vercel.app/api/v1/public/doctors
Project: https://vercel.com/neo254155-4565/hospital-management-backend
Deployment ID: dpl_8bdhFf9Vr9RCEjWKSvbeVpRgK3SQ

Verification: all 6 Maven tests and 8 live HTTP checks passed. The temporary
verification account was removed. No runtime error records were returned by the
post-deployment scan. The hosted database is new; local records were not migrated.
