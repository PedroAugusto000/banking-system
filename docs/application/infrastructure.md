## Infrastructure

### 1. Overview

The **Banking System** development environment infrastructure is orchestrated using **Docker Compose** and consists of three services:

| Service | Image | Container | Purpose |
|---|---|---|---|
| `postgres` | `postgres:16` | `bankingsystem-postgres` | Application relational database |
| `pgadmin` | `dpage/pgadmin4` | `bankingsystem-pgadmin` | Web-based database administration interface |
| `mailpit` | `axllent/mailpit:latest` | `mailpit` | Test SMTP server for email capturing |

The Spring Boot application (`bankingsystem`) runs locally on the developer's machine and connects to the services above through the ports exposed on the host.

> **Current scope:** The infrastructure is configured exclusively for the **local/development** environment. No production-specific configuration is currently available.

### 2. Services

#### 2.1 PostgreSQL

- **Database:** `bankingsystem`
- **Username / password:** `postgres` / `postgres` (development only)
- **Port:** `5432` (host) → `5432` (container)
- **Persistence:** Named volume `postgres_data`, mounted at `/var/lib/postgresql/data`.
- **Initialization:** The `./schema.sql` file is mounted into `/docker-entrypoint-initdb.d/` and is automatically executed **only when the volume is first created** (when the database is empty).

#### 2.2 pgAdmin

- **Access:** http://localhost:5050
- **Login:** `admin@admin.com` / `admin` (development only)
- **Port:** `5050` (host) → `80` (container)
- **Dependency:** Starts after the `postgres` container.
- **Database connection:** When registering the server in pgAdmin, use `postgres` as the host (the service name on the Docker network), **not** `localhost`, and use port `5432`.

#### 2.3 Mailpit

Test SMTP server. Captures emails sent by the application without delivering them to actual recipients.

- **Web interface:** http://localhost:8025
- **SMTP:** `localhost:1025` (no authentication and no TLS)
- **Restart policy:** `unless-stopped`

### 3. Ports

| Service | Host Port | Container Port | Purpose |
|---|---|---|---|
| PostgreSQL | 5432 | 5432 | Database connection |
| pgAdmin | 5050 | 80 | Web interface |
| Mailpit (web) | 8025 | 8025 | Email inspection |
| Mailpit (SMTP) | 1025 | 1025 | Email delivery from the application |

### 4. Volumes

| Volume | Mounted At | Purpose |
|---|---|---|
| `postgres_data` | `/var/lib/postgresql/data` | Persists database data across restarts |
| `./schema.sql` (bind mount) | `/docker-entrypoint-initdb.d/schema.sql` | Creates the initial database schema |

### 5. Network

All services share the `bankingsystem-network` network (`bridge` driver), allowing communication between containers using their service names (e.g., `postgres`).

### 6. Application Configuration (`application.properties`)

The application is configured to connect to the local infrastructure services:

| Category | Property | Value |
|---|---|---|
| Application | `spring.application.name` | `bankingsystem` |
| Application | `spring.profiles.active` | `dev` |
| Database | `spring.datasource.url` | `jdbc:postgresql://localhost:5432/bankingsystem` |
| Database | `spring.datasource.username` / `password` | `postgres` / `postgres` |
| Database | `spring.jpa.hibernate.ddl-auto` | `validate` |
| Email | `spring.mail.host` / `port` | `localhost` / `1025` |
| Email | `spring.mail.properties.mail.smtp.auth` | `false` |
| Email | `spring.mail.properties.mail.smtp.starttls.enable` | `false` |
| Email | Timeouts (connection / read / write) | `5000 ms` |
| JWT | `jwt.access-Token.expiration-seconds` | `900` (15 minutes) |
| JWT | `jwt.refresh-Token.expiration-seconds` | `604800` (7 days) |
| JWT | `jwt.secret` | Read from the `JWT_SECRET` environment variable, with a development default value |

**Important notes:**

- `ddl-auto=validate`: Hibernate **does not create or modify tables**; it only validates whether the existing schema is compatible with the application's entities. This is why `schema.sql` is required.
- `JWT_SECRET`: The default value defined in the file is intended for development only and **must not be used in production**.
- The `DEBUG` logging level for `org.springframework.web` is enabled only in the development environment.

### 7. Environment Variables

| Variable | Service | Current Value (dev) |
|---|---|---|
| `POSTGRES_DB` | postgres | `bankingsystem` |
| `POSTGRES_USER` | postgres | `postgres` |
| `POSTGRES_PASSWORD` | postgres | `postgres` |
| `PGADMIN_DEFAULT_EMAIL` | pgadmin | `admin@admin.com` |
| `PGADMIN_DEFAULT_PASSWORD` | pgadmin | `admin` |
| `JWT_SECRET` | application | Development default value (optional) |

### 8. Running the Project (Local Environment)

**Prerequisites:** Docker and Docker Compose, JDK compatible with the project.

**1. Start the infrastructure**

```bash
docker compose up -d
```

**2. Check whether the services are running**

```bash
docker compose ps
```

**3. Start the application**

```bash
./mvnw spring-boot:run
```

> If the project uses Gradle: `./gradlew bootRun`

**4. Access points**

| Resource | URL |
|---|---|
| pgAdmin | http://localhost:5050 |
| Mailpit | http://localhost:8025 |
| PostgreSQL | `localhost:5432` |

**Useful commands**

```bash
docker compose logs -f postgres    # follow database logs
docker compose down                # stop services (preserves data)
docker compose down -v             # stop services and DELETE volumes (recreates the database from scratch)
```

> **Warning:** `schema.sql` is executed only when the `postgres_data` volume is empty. If you modify `schema.sql`, run `docker compose down -v` to recreate the database.

### 9. Current Limitations and Next Steps

- No production configuration has been defined.
- Credentials and secrets are hardcoded in `docker-compose.yml` and `application.properties`, which is acceptable only for local development.
- There is no automated process to start the entire stack (infrastructure + application). A simple startup mechanism is planned to make testing easier.
- For production, the following changes will be required: externalize credentials (`.env` / secret manager), pin image versions (avoid `latest`), remove pgAdmin and Mailpit, avoid publicly exposing the database, configure a real SMTP server, and establish a backup policy.