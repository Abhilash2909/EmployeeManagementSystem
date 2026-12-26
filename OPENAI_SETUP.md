# EMS with OpenAI

Use the full EMS-OpenAI.zip on its own. If you already have Milestone 1, you can instead apply EMS-OpenAI.patch from that project root. Run `git apply --check ../EMS-OpenAI.patch` first, then `git apply ../EMS-OpenAI.patch` if the check succeeds. Keep your existing private configuration.

## Enable the model

1. For a local Spring Boot launch, edit EMS_backend/.env. For root Docker Compose, edit the root .env. Copy the corresponding .env.example only if no .env exists. Retain the database and JWT settings from EMS_PLAN.md.
2. Add the following settings. Enter the private key after the first equals sign on your computer. Alternatively, configure these variables in your backend IDE run configuration.

```dotenv
OPENAI_API_KEY=
OPENAI_MODEL=gpt-5.4-mini
OPENAI_TIMEOUT_SECONDS=45
```

3. Restart Spring Boot from EMS_backend using `.\mvnw.cmd spring-boot:run` on Windows or `./mvnw spring-boot:run` on Linux. For Compose, run `docker compose up -d --build backend frontend` from the root. Use the existing frontend setup for local development.
4. Sign in. Try “Show active employees in Engineering” with synthetic data, then ask “How many employees are active?” in chat. With an admin or manager account, select Generate Insights. Each request can incur API charges.

Use a model that supports the Responses API and strict structured outputs. Get a project key from [OpenAI](https://platform.openai.com/api-keys). Keep it out of chat, screenshots, Git, .env.example and all frontend settings.

## Data and cost boundaries

- Search sends the typed query and filter instructions. EMS runs the resulting filters against its own database.
- Chat sends typed text plus aggregate counts by status, department and tenure. Insights sends counts. Department names are included. Database salary aggregates and individual employee records are excluded from generated model context. Anything entered manually is still sent.
- The request sets store to false. This does not guarantee zero provider retention. Use synthetic records only. Directory salary visibility remains pending in Milestone 2.
- Keep the app local while self-registration is open. Signed-in users can run billable requests. Set usage alerts and add server-side limits before exposing the app externally.
- To disable AI, remove the key from the backend environment and restart. A missing key, denied access, quota limit or provider outage produces HTTP 503 for AI features. Check the message before retrying. Other EMS functionality remains available.

## Verification

Run the backend Maven tests and frontend lint and build. Automated provider tests use mocked responses. A real request requires your own account, API access and billing configuration.
