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

At the MySQL prompt, create a fresh local schema. If Flyway reports a nonempty schema without migration history, compare the schema against the [migration runbook](Worknexus_backend/docs/database-migrations.md) before baselining. The demo setup can use a separate `worknexus_dev` schema alongside existing databases.

```sql
CREATE DATABASE IF NOT EXISTS worknexus_dev CHARACTER SET utf8mb4;
CREATE USER 'worknexus_app'@'localhost' IDENTIFIED BY 'replace-with-a-local-password';
GRANT ALL PRIVILEGES ON worknexus_dev.* TO 'worknexus_app'@'localhost';
```

Reuse your existing local database account if it already has rights on the Worknexus schema. Flyway needs permission to create and alter tables. It applies V1 through V4 on a fresh schema.

### 2. Configure Spring Boot

Keep the real settings in the gitignored `Worknexus_backend/.env`. Use [the template](Worknexus_backend/.env.example) as the reference for variable names.

Existing local and Compose `.env` files can still use `EMS_ADMIN_PASSWORD`, `EMS_AI_PROVIDER`, `EMS_AI_TIMEOUT_SECONDS` and `CORS_ALLOWED_ORIGINS`. The corresponding `WORKNEXUS_*` setting takes precedence when present. To disable admin bootstrap after provisioning, clear both password settings or explicitly set `WORKNEXUS_ADMIN_PASSWORD=`. Existing `DB_URL` and `JWT_SECRET` values carry forward.

| Setting | Local value |
|---|---|
| `DB_URL` | `jdbc:mysql://localhost:3306/worknexus_dev`. Change the host, port, or schema to match MySQL. |
| `DB_USERNAME`, `DB_PASSWORD` | A valid MySQL account and its password. |
| `JWT_SECRET` | A private Base64 value encoding at least 32 random bytes. Keep the same value across restarts to preserve existing sessions. |
| `WORKNEXUS_ADMIN_PASSWORD` | First start only, when creating an admin. Use at least 12 characters and at most 72 UTF-8 bytes. Log in as `admin`, then clear this variable after bootstrap. |
| `SERVER_PORT`, `WORKNEXUS_CORS_ALLOWED_ORIGINS` | `8081` for this local setup and `http://localhost:3000` for the frontend. Set CORS to the frontend origin actually shown in the browser. |
| `JWT_EXPIRATION_MS` | `86400000` for a 24-hour session. |
| `WORKNEXUS_AI_PROVIDER` | Defaults to `groq`. |
| `GROQ_API_KEY` | Set the Groq key. Keep it in the backend environment. |
| `GROQ_MODEL`, `WORKNEXUS_AI_TIMEOUT_SECONDS` | Defaults are `openai/gpt-oss-20b` and 45 seconds. |

Generate a JWT secret locally and paste the output into `JWT_SECRET`.

```powershell
$worknexusJwtBytes = [byte[]]::new(32)
$worknexusJwtRandom = [Security.Cryptography.RandomNumberGenerator]::Create()
try {
  $worknexusJwtRandom.GetBytes($worknexusJwtBytes)
} finally {
  $worknexusJwtRandom.Dispose()
}
[Convert]::ToBase64String($worknexusJwtBytes)
```

### 3. Start the backend and frontend

Open two PowerShell terminals at the repository root. In the first terminal, run these commands with `JAVA_HOME` pointing at JDK 21.

```powershell
Set-Location Worknexus_backend
mvn -v
mvn spring-boot:run
```

In the second terminal, start Vite.

```powershell
Set-Location Worknexus_frontend
npm.cmd ci
npm.cmd run dev -- --strictPort
```

For this setup, set `VITE_API_BASE_URL=http://localhost:8081` in `Worknexus_frontend/.env` before starting Vite. If you change the URL later, restart Vite. Rebuild a production bundle after changing the value. The frontend defaults to port 8080 if the setting is absent.

Open [Worknexus](http://localhost:3000) and [Swagger UI](http://localhost:8081/swagger-ui.html). The backend's OpenAPI document is available at [localhost:8081/api-docs](http://localhost:8081/api-docs).

## Run with Compose

Use the root [docker-compose.yml](docker-compose.yml) with a Docker-compatible engine. Put the Compose settings in the gitignored root `.env`. Set a strong `DB_PASSWORD`, generate a `JWT_SECRET`, and set `WORKNEXUS_ADMIN_PASSWORD` for first-start bootstrap. Set `WORKNEXUS_AI_PROVIDER` and its corresponding key there if this stack should use a live model. The backend inside Compose uses the MySQL service at `mysql:3306` and port 8080. The browser uses the published host ports.

The stack publishes ports 3000, 8080, and 3306. If Windows MySQL already occupies 3306, use one database service at a time or change the MySQL host mapping to `3307:3306` in a local Compose copy. Keep the internal MySQL port at 3306. Build from a source copy without Windows `node_modules` in the frontend context.

If this checkout directory was renamed, use the original Compose project name through `COMPOSE_PROJECT_NAME` in your root `.env` or the `docker compose -p` option. Find the existing project name with `docker compose ls --all` before the first start from the renamed checkout. If the old stack was removed, `docker volume ls --filter label=com.docker.compose.volume=mysql_data` lists retained database volumes. Compose uses the project name to find its existing `mysql_data` volume. To keep the old Docker container names, leave `WORKNEXUS_CONTAINER_PREFIX` unset. New installations can set it to `worknexus`.

```powershell
docker compose config --quiet
docker compose up --build -d
docker compose ps
docker compose logs --tail 100 mysql backend frontend
curl.exe --fail --silent http://localhost:8080/api-docs -o NUL
```

Open [Worknexus](http://localhost:3000) and [Compose Swagger UI](http://localhost:8080/swagger-ui.html) once the backend responds. Compose initializes the database password only when creating a fresh MySQL volume. To stop the stack and preserve the named database volume, run `docker compose down`.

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

For more UI cases, see the [UI test guide](UI_TEST_GUIDE.md). From `Worknexus_backend` run `mvn clean verify`. From `Worknexus_frontend` run `npm.cmd run lint` and `npm.cmd run build`. The [migration runbook](Worknexus_backend/docs/database-migrations.md) lists the disposable MySQL settings needed to include the opt-in migration and leave transaction checks. See [AI provider setup](OPENAI_SETUP.md) for live model settings.

## Seed local demo data

Run the seed script from the repository root with MySQL and the Worknexus backend running on port 8081. It checks that the live backend is connected to `worknexus_dev` and creates records through the API. Keep the local demo settings file to reuse the same logins and leave dates on later runs.

```powershell
powershell.exe -NoProfile -ExecutionPolicy RemoteSigned -File .\Worknexus_backend\scripts\Seed-WorknexusDemo.ps1
```

The dataset has three departments, six employees, two managers, six reviewer assignments, and three leave requests. One request is approved and two are pending. Repeating the script reuses its saved dates and existing records. For example, sign in as `wn-demo-maya` (manager) or `wn-demo-asha` (employee). The script writes the generated password to the ignored `Worknexus_backend/.demo-seed.env` file. It uses the backend bootstrap admin credential if present, or prompts for an admin login.
