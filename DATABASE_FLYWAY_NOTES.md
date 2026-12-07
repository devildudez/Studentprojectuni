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
2. Add a new SQL file under `src/main/resources/db/migration/`, using the next version, for example `V3__add_student_status.sql`.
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