# Database and Flyway — Short Notes

## Which database does this project use?

The app connects to PostgreSQL at `localhost:5432`, database `students_db`, as configured in `application.yml`. The database must already exist in PostgreSQL; Flyway creates the project schema and tables inside it. The database is not stored in the project folder.

```text
students_db (database)
└── students_schema (schema)
    ├── students
    ├── users
    └── user_roles
```

## What does a migration do?

A migration is a numbered SQL file that creates or changes the database structure. Flyway applies new migrations in order and records which ones have run. It normally changes structure, not student data.

This project currently has:

- **V1** — creates `students_schema`, the student/user/role tables, and the student ID sequence.
- **V2** — adds an index on `students.email`, so searching by email can be faster.

The starting point is a database without this project structure; after V1 and V2, it has the schema, tables, sequence, and email index. If the schema already exists, the actual starting state may differ.

## How to add a future migration

1. Make a database structure change necessary for the application.
2. Add a new SQL file under `migrations/`, using the next version, for example `V3__add_student_status.sql`.
3. Do not edit migrations that have already run.
4. Start the app. Flyway runs the new migration against `students_db` and records it in its history table.
5. Hibernate checks that Java entities match the tables. `ddl-auto: validate` checks only; it does not create or update tables.

## Startup and data flow

```text
App starts → Flyway applies missing migrations → Hibernate validates tables
Browser → API request → Spring controller/service/repository → PostgreSQL
Browser ← JSON response ← Spring backend ← PostgreSQL result
```

Flyway changes the database structure at startup. Normal frontend requests then read or change data in the resulting tables; they do not rerun migrations.

## Key settings

- `spring.datasource.url` selects the PostgreSQL server and database.
- `spring.datasource.hikari.schema` selects the default schema; its init SQL ensures `students_schema` exists.
- `spring.flyway.locations` tells Flyway where migration files are.
- `spring.jpa.hibernate.ddl-auto: validate` checks the entity/table structure without modifying it.

## Docker and Docker Compose — Short Notes

Docker runs the application and PostgreSQL as isolated containers. Docker Compose starts both services with one command.

```text
Host machine
├── student-app container :8080
└── student-postgres container :5432
```

The app container starts as a JAR, while the database container stores PostgreSQL data in a Docker volume. The Docker network allows the app to connect to PostgreSQL using the host name `postgres`, not `localhost`.

### Dockerfile

The project uses a multi-stage Docker build:

1. **Build stage** uses Eclipse Temurin JDK 21.
2. Maven downloads dependencies and creates the executable JAR.
3. **Runtime stage** uses the smaller Eclipse Temurin JRE 21.
4. The runtime container exposes port `8080` and runs:

```text
java -jar app.jar
```

This keeps the final application image smaller because the JDK and Maven build files are not needed in the runtime stage.

### docker-compose.yml

The Compose file contains two services:

- `postgres` — PostgreSQL 16 database
- `app` — the Spring Boot application

The database service:

- creates `students_db` automatically;
- uses `postgres` as its username and password;
- exposes PostgreSQL on host port `5432`;
- stores data in the `postgres_data` named volume;
- includes a health check so Compose knows it is ready.

The app service:

- builds from the local `Dockerfile`;
- exposes the app on host port `8080`;
- receives database settings as environment variables;
- waits for PostgreSQL's health check before starting.

### Docker data and commands

Data in `postgres_data` remains when containers stop or are recreated. Rebuilding the app image does not remove this database volume.

```bash
# Start both containers in the background
docker compose up --build -d

# Check container status
docker compose ps

# Show logs from both services
docker compose logs -f

# Show logs only from the app
docker compose logs -f app

# Stop containers without deleting the data volume
docker compose down

# Stop containers and delete database data
docker compose down -v
```

Use `docker compose down -v` carefully: it deletes all PostgreSQL data stored in the named volume.

### Swagger / OpenAPI

Springdoc generates API documentation from the Spring controllers.

- Swagger UI: `http://localhost:8080/swagger-ui.html`
- OpenAPI JSON: `http://localhost:8080/v3/api-docs`

Swagger UI permits interactive testing of endpoints. Protected endpoints require a JWT bearer token:

1. Call `POST /api/v1/auth/login`.
2. Copy the `token` value from the response.
3. Click **Authorize** in Swagger UI.
4. Enter `Bearer <token>`.

Swagger and API documentation endpoints are public in `SecurityConfiguration`. All normal protected API endpoints still require authentication and the required role.

### Application logging

`logging/logback-spring.xml` controls application log output.

- Logs are displayed in the console.
- Logs are saved to `logging/logs/student.log`.
- Archived logs go to `logging/logs/archive/`.
- Log files rotate every 10 MB.
- The project keeps 30 archived days and up to 300 MB of archive data.

Important log levels:

- `com.example.student` uses `DEBUG`.
- The rest of the application uses `INFO`.
- Spring Security uses `INFO`.

The application now uses SLF4J/Lombok `@Slf4j` in the startup initializer instead of direct `System.out.println` calls.

Typical startup log flow:

```text
Container starts
→ Flyway runs missing migrations
→ Hibernate validates the database structure
→ AppInitializer creates missing users and test students
→ Application is ready on port 8080
```

### Useful startup checks

```bash
# Validate the Compose file
docker compose config --quiet

# Start PostgreSQL and the app
docker compose up --build

# Check app health by opening Swagger
curl http://localhost:8080/v3/api-docs

# Follow only application logs
docker compose logs -f app
```
