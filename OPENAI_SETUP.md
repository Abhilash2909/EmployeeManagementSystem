# Worknexus AI with Groq

Follow the [project setup](README.md) first. Worknexus uses the Groq Responses API by default.

## Enable the model

1. For a local Spring Boot launch, edit Worknexus_backend/.env. For root Docker Compose, edit the root .env. Copy the corresponding .env.example only if no .env exists. Retain the database and JWT settings from Worknexus_PLAN.md.
2. Set your Groq key in the backend environment:

```dotenv
WORKNEXUS_AI_PROVIDER=groq
GROQ_API_KEY=
GROQ_MODEL=openai/gpt-oss-20b
WORKNEXUS_AI_TIMEOUT_SECONDS=45
```

3. Restart Spring Boot from Worknexus_backend using `mvn spring-boot:run` on Windows or `./mvnw spring-boot:run` on Linux. For Compose, run `docker compose up -d --build backend frontend` from the root.
4. Sign in with synthetic accounts. Try “Show active employees in Engineering” in AI Search. In HR Assistant, test a policy question and a leave preview with explicit dates. As admin or manager, select Generate Insights.

Use a model that supports the Responses API and strict structured outputs. Keep your [Groq key](https://console.groq.com/keys) in the ignored backend environment. Groq applies your account quotas and billing. [Groq Responses API](https://console.groq.com/docs/responses-api)

## Data and cost boundaries

- Search sends the typed query and filter instructions. Worknexus runs the resulting filters against its own database.
- Chat sends typed text plus aggregate counts by status, department and tenure. Insights sends counts. Department names are included. Database salary aggregates, individual employee records, and personal leave balances are excluded from generated model context. Anything entered manually is still sent.
- The request sets store to false. This does not guarantee zero provider retention. Use synthetic records only. In the directory and AI search, employees see only their own salary and phone.
- Approved users can run billable requests without a per-user limit. Set usage alerts and add server-side limits before exposing the app externally.
- To disable model calls, clear the Groq key and restart. Model-backed actions show a controlled error for a missing key, access failure, quota limit, or provider outage. In HR Assistant, the direct balance, policy, dates, and confirmation actions keep working.

## Verification

Run the backend Maven tests and frontend lint and build. Automated provider tests use controlled responses. See the [browser test guide](UI_TEST_GUIDE.md#hr-assistant-and-leave-confirmation). Live requests require your own account, API access, and billing configuration.
