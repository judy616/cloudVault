# CloudVault Deployment

CloudVault is ready for Docker-based deployment. The safest portfolio path is to deploy the Spring Boot container and use a hosted PostgreSQL database while keeping AWS S3 credentials in the provider's secret environment variables.

## Render Blueprint Deployment

This repository includes `render.yaml`, which defines:

- one Docker web service named `cloudvault`
- one managed PostgreSQL database named `cloudvault-db`
- generated `JWT_SECRET`
- prompted secret values for AWS S3 configuration

### Steps

1. Push this project to GitHub.
2. Open Render and create a new Blueprint from the GitHub repository.
3. When Render asks for secret values, enter:
   - `AWS_REGION`
   - `AWS_S3_BUCKET`
   - `AWS_ACCESS_KEY_ID`
   - `AWS_SECRET_ACCESS_KEY`
4. Deploy the Blueprint.
5. Open the generated Render URL.

Do not commit `.env` or paste AWS secrets into source files.

## Required Environment Variables

| Variable | Purpose |
| --- | --- |
| `DATABASE_URL` | Hosted PostgreSQL URL. Render supplies this automatically. |
| `JWT_SECRET` | Base64 JWT signing key. Render generates this automatically. |
| `AWS_REGION` | AWS S3 bucket region. |
| `AWS_S3_BUCKET` | S3 bucket used for file objects. |
| `AWS_ACCESS_KEY_ID` | IAM access key for S3 access. |
| `AWS_SECRET_ACCESS_KEY` | IAM secret access key for S3 access. |

## Notes

- The application supports `DATABASE_URL` values like `postgresql://user:password@host:port/database`.
- `schema.sql` runs automatically at startup and uses `IF NOT EXISTS`, so a fresh hosted database is initialized safely.
- Actual files are stored in AWS S3. PostgreSQL stores metadata only.
