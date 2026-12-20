# Banking App

A Spring Boot exercise for local use. The API listens on 127.0.0.1 and has no authentication. Use sample data only.

## Run locally

1. Install a JDK (Java 17 or newer) and PostgreSQL.
2. Create a dedicated local database and a role that can create tables in it.
3. Copy `.env.example` to `.env` in the project root. Set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD` for that database. Spring reads the file as Java properties, so omit shell quotes. You can also set these variables in your environment.
4. Run `./mvnw spring-boot:run` from the project root. On Windows use `mvnw.cmd spring-boot:run`.

The example sets `DB_DDL_AUTO=update` to initialize a disposable development database. Without that setting, Hibernate validates the existing schema and will fail to start if tables are missing.

## Test

Run `./mvnw clean verify`. The application context test uses an in-memory H2 database in PostgreSQL compatibility mode. No local PostgreSQL instance or credentials are required for this test.
