# HospitalManagement

Spring Boot 3.5 application using Java 21, Maven, Spring Security, and PostgreSQL.

## Open in IntelliJ IDEA

Open this folder's `pom.xml` with **File → Open → Open as Project**. The project
root is `/home/aditya/myproject/HospitalManagement`. The source files and Maven
build are directly inside this folder.

IntelliJ module settings are included locally so the Project view recognizes
`src/main/java`, `src/main/resources`, `src/test/java`, and `src/test/resources`.
Let Maven finish syncing to resolve dependencies. Use the WSL JDK named `21` for the project and Maven importer.
Its home is `/usr/lib/jvm/java-21-openjdk-amd64`. Docker and Maven also target Java 21. If the IDE was already open before the files were restored,
close the project and reopen this folder's `pom.xml`.

## Verify

```sh
./mvnw test
./mvnw package
```

Tests use an isolated in-memory H2 database. They do not load the local `.env`.
On Windows, use `mvnw.cmd` instead of `./mvnw`.

## Run

Use `.env.example` as the template for a `.env` in this directory. Supply your
PostgreSQL connection settings and a `JWT_SECRET_KEY` of at least 32 bytes.
The local `.env` is ignored by Git and excluded from deployment uploads.

```sh
./mvnw spring-boot:run
```

The default API base URL is `http://localhost:8080/api/v1`.
OAuth is optional: configure Google and GitHub credentials and activate the
`oauth` Spring profile to enable social login. See `DEPLOYMENT.md` for hosting
configuration.
