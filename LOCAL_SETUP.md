# Run and test Worknexus locally

This guide uses Windows PowerShell, Java 21, Maven, Node.js with npm, and MySQL 8. Run the commands from the repository root unless a different directory is shown. Use synthetic data for testing.

## Run without containers

### 1. Start MySQL and prepare a database

```powershell
Get-Service MySQL80
# Run only if the service is stopped, from an elevated terminal.
Start-Service MySQL80
mysql.exe -h localhost -u root -p
```

At the MySQL prompt, create the schema. If you already have an EMS database, use a new schema for testing or follow the [migration runbook](EMS_backend/docs/database-migrations.md) before upgrading it.

```sql
CREATE DATABASE IF NOT EXISTS ems CHARACTER SET utf8mb4;
CREATE USER 'ems_app'@'localhost' IDENTIFIED BY 'replace-with-a-local-password';
GRANT ALL PRIVILEGES ON ems.* TO 'ems_app'@'localhost';
```

Reuse your existing local database account if it already has rights on the EMS schema. Flyway needs permission to create and alter tables. It applies V1 through V4 on a fresh schema.

### 2. Configure Spring Boot

Keep the real settings in the gitignored `EMS_backend/.env`. Use [the template](EMS_backend/.env.example) as the reference for variable names.

| Setting | Local value |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/ems`. Change the host, port, or schema to match MySQL. |
| `DB_USERNAME`, `DB_PASSWORD` | A valid MySQL account and its password. |
| `JWT_SECRET` | A private Base64 value encoding at least 32 random bytes. Keep the same value across restarts to preserve existing sessions. |
| `EMS_ADMIN_PASSWORD` | First start only, when creating an admin. Use at least 12 characters and at most 72 UTF-8 bytes. Log in as `admin`, then clear this variable after bootstrap. |
| `SERVER_PORT`, `CORS_ALLOWED_ORIGINS` | `8080` and `http://localhost:3000`. Set CORS to the frontend origin actually shown in the browser. |
| `JWT_EXPIRATION_MS` | `86400000` for a 24-hour session. |
| `EMS_AI_PROVIDER` | `openai` or `groq`. Defaults to `openai`. |
| `OPENAI_API_KEY`, `GROQ_API_KEY` | Set the key for the selected provider. Keep it in the backend environment. |
| `OPENAI_MODEL`, `GROQ_MODEL`, `EMS_AI_TIMEOUT_SECONDS` | Defaults are `gpt-5.4-mini`, `openai/gpt-oss-20b`, and 45 seconds. |

Generate a JWT secret locally and paste the output into `JWT_SECRET`.

```powershell
$emsJwtBytes = [byte[]]::new(32)
$emsJwtRandom = [Security.Cryptography.RandomNumberGenerator]::Create()
try {
  $emsJwtRandom.GetBytes($emsJwtBytes)
} finally {
  $emsJwtRandom.Dispose()
}
[Convert]::ToBase64String($emsJwtBytes)
```

### 3. Start the backend and frontend

Open two PowerShell terminals at the repository root. In the first terminal, run these commands with `JAVA_HOME` pointing at JDK 21.

```powershell
Set-Location EMS_backend
mvn -v
mvn spring-boot:run
```

In the second terminal, start Vite.

```powershell
Set-Location EMS_frontend
npm.cmd ci
npm.cmd run dev -- --strictPort
```

The frontend defaults to `http://localhost:8080` for API requests, so `EMS_frontend/.env` is optional. If the backend URL changes, set `VITE_API_BASE_URL` there and restart Vite. For a production bundle, rebuild after changing that value.

Open [Worknexus](http://localhost:3000) and [Swagger UI](http://localhost:8080/swagger-ui.html). The backend's OpenAPI document is available at [localhost:8080/api-docs](http://localhost:8080/api-docs).

## Run with Compose

Use the root [docker-compose.yml](docker-compose.yml) with a Docker-compatible engine. Put the Compose settings in the gitignored root `.env`. Set a strong `DB_PASSWORD`, generate a `JWT_SECRET`, and set `EMS_ADMIN_PASSWORD` for first-start bootstrap. Set `EMS_AI_PROVIDER` and its corresponding key there if this stack should use a live model. The backend inside Compose uses the MySQL service at `mysql:3306` and port 8080. The browser uses the published host ports.

The stack publishes ports 3000, 8080, and 3306. If Windows MySQL already occupies 3306, use one database service at a time or change the MySQL host mapping to `3307:3306` in a local Compose copy. Keep the internal MySQL port at 3306. Build from a source copy without Windows `node_modules` in the frontend context.

```powershell
docker compose config --quiet
docker compose up --build -d
docker compose ps
docker compose logs --tail 100 mysql backend frontend
curl.exe --fail --silent http://localhost:8080/api-docs -o NUL
```

Open the same browser and Swagger URLs once the backend responds. Compose initializes the database password only when creating a fresh MySQL volume. To stop the stack and preserve the named database volume, run `docker compose down`.

Docker Desktop alternatives:

- Run Java, React, and the installed Windows MySQL service directly for the shortest path to an end-to-end test.
- Use Rancher Desktop with the Moby engine to run the same `docker compose` commands. [Rancher Desktop containers guide](https://docs.rancherdesktop.io/tutorials/working-with-containers/)
- Use Podman with a running machine and Compose configured. Run `podman machine init` once if no machine exists, then `podman machine start` and `podman compose -f docker-compose.yml up --build -d`. [Podman Compose setup](https://podman-desktop.io/tutorial/getting-started-with-compose)
- Run Docker Engine with the Compose plugin on an authorized Linux host or CI runner. [Compose installation](https://docs.docker.com/compose/install/)

## Verify the app

1. Sign in as admin. Create synthetic employee records, then approve and link one Employee account and one Manager account.
2. In **Leave Assignments**, assign the manager. As the employee, open **HR Assistant** and ask about your balance and policy, then request a preview for two future weekdays in the same year.
3. Confirm the exact preview. Check **My Leave** for one pending request. Switch to the manager, approve it in **Leave Reviews**, and check that the employee's annual balance fell from 20 to 18.
4. With a live key, also try **AI Search** with an active-employee query and **Insights** as manager. The assistant's direct leave controls work with the key unset.

For more UI cases, see the [UI test guide](UI_TEST_GUIDE.md). From `EMS_backend` run `mvn clean verify`. From `EMS_frontend` run `npm.cmd run lint` and `npm.cmd run build`. The [migration runbook](EMS_backend/docs/database-migrations.md) lists the disposable MySQL settings needed to include the opt-in migration and leave transaction checks. See [AI provider setup](OPENAI_SETUP.md) for live model settings.
