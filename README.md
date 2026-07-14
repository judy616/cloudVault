# CloudVault

CloudVault is a production-ready Spring Boot 3 API for secure cloud file storage. Users authenticate with JWT, upload files to Amazon S3, and store only file metadata in PostgreSQL.

## Tech Stack

- Java 21
- Spring Boot 3
- Spring Security and JWT
- Spring Data JPA and Hibernate
- PostgreSQL
- AWS SDK v2 for Amazon S3
- Swagger/OpenAPI
- Lombok
- Docker and Docker Compose

## Features

- User registration and login
- BCrypt password hashing
- JWT authentication
- Role-based authorization with `USER`
- Upload, download, delete, list, and search files
- Per-user file ownership checks
- AWS S3 object storage
- PostgreSQL metadata storage
- Bean Validation
- Global exception handling
- SLF4J logging
- Swagger UI

## Project Structure

```text
src/main/java/com/cloudvault
├── config
├── controller
├── dto
├── entity
├── exception
├── repository
├── security
├── service
└── util
```

## Environment Variables

Create a `.env` file from `.env.example`.

| Variable | Description |
| --- | --- |
| `JWT_SECRET` | Base64-encoded secret at least 256 bits long |
| `AWS_REGION` | AWS region for S3 |
| `AWS_S3_BUCKET` | S3 bucket name |
| `AWS_ACCESS_KEY_ID` | AWS access key |
| `AWS_SECRET_ACCESS_KEY` | AWS secret key |
| `DB_URL` | JDBC URL, defaults to local PostgreSQL |
| `DB_USERNAME` | Database username |
| `DB_PASSWORD` | Database password |

Generate a local JWT secret:

```bash
openssl rand -base64 32
```

## Run Locally

Start PostgreSQL with Docker:

```bash
docker compose up -d postgres
```

Run the API:

```bash
mvn spring-boot:run
```

The application starts on [http://localhost:8080](http://localhost:8080).

Swagger UI is available at [http://localhost:8080/swagger-ui.html](http://localhost:8080/swagger-ui.html).

## Run With Docker Compose

```bash
cp .env.example .env
docker compose up --build
```

## API Endpoints

| Method | Endpoint | Auth | Description |
| --- | --- | --- | --- |
| POST | `/api/auth/register` | Public | Register a user |
| POST | `/api/auth/login` | Public | Login and get JWT |
| POST | `/api/files/upload` | Bearer JWT | Upload file |
| GET | `/api/files` | Bearer JWT | List files |
| GET | `/api/files/{id}` | Bearer JWT | Get metadata |
| GET | `/api/files/download/{id}` | Bearer JWT | Download file |
| DELETE | `/api/files/{id}` | Bearer JWT | Delete file |
| GET | `/api/files/search?name=` | Bearer JWT | Search files |

## Security Notes

- Passwords are stored with BCrypt only.
- All file operations query metadata by both file id and authenticated user.
- AWS credentials are read through the AWS SDK default credentials provider chain.
- The application stores file bytes only in S3. PostgreSQL stores metadata only.

## Database

The SQL schema is available at `src/main/resources/schema.sql`.

For production, use a migration tool such as Flyway or Liquibase and set `spring.jpa.hibernate.ddl-auto=validate`.
