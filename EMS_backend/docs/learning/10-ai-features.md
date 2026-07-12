# 10. AI Features (Local LLM via Ollama)

> Personal learning notes — gitignored. This file explains the three AI features we added and exactly how they work.

## Why Ollama (and not OpenAI)?

**Ollama** runs large language models **locally** on your machine. No API key, no cost, no data leaving your computer. You run `ollama serve` (a local server on port `11434`) and pull a model once (`ollama pull llama3.1`).

We deliberately did **not** use the Spring AI library: Spring AI 1.0 requires Spring Boot 3.4+, but this project is on 3.3.1. Bumping the framework just for this would be risky. Instead we call Ollama's simple REST API directly with Spring's built-in `RestClient`. Fewer dependencies, zero version conflicts, and you see exactly what's happening.

## Prerequisites to actually run it

1. Install Ollama → https://ollama.com
2. Start it: `ollama serve` (usually auto-starts).
3. Pull a model: `ollama pull llama3.1` (or set `OLLAMA_MODEL` to one you have, e.g. `mistral`, `llama3.2`).
4. Start the backend. If Ollama isn't running, the AI endpoints return **HTTP 503** with a helpful message (the rest of the app works fine).

Config lives in `application.properties`:
```properties
ollama.base-url=${OLLAMA_BASE_URL:http://localhost:11434}
ollama.model=${OLLAMA_MODEL:llama3.1}
ollama.timeout-seconds=${OLLAMA_TIMEOUT_SECONDS:120}
```

## The shared building block: `OllamaClient`

File: `ai/OllamaClient.java`. One small class that:
- builds a `RestClient` pointed at the Ollama base URL with a configurable timeout,
- exposes `chat(system, user, jsonMode)` → posts to `/api/chat` and returns the assistant's text,
- exposes `chatForObject(system, user, Type.class)` → asks for JSON (`"format":"json"`, temperature 0) and parses it into a Java object with Jackson,
- throws `AiException` (mapped to 503) when Ollama is unreachable or returns garbage.

The Ollama `/api/chat` request looks like:
```json
{
  "model": "llama3.1",
  "stream": false,
  "messages": [
    {"role": "system", "content": "..."},
    {"role": "user", "content": "..."}
  ],
  "format": "json",
  "options": {"temperature": 0.0}
}
```
and the response we care about is `response.message.content`.

> **Prompt engineering 101:** the *system* message sets the rules/role; the *user* message is the actual request. For structured output we use `format: json` + temperature 0 so the model returns deterministic, parseable JSON.

## Feature 1 — Natural-language employee search

**Endpoint:** `POST /api/ai/search` (any authenticated user)
**Flow** (`AiService.search`):
1. Send the user's sentence (e.g. *"active engineers earning over 80000"*) to the LLM with a system prompt that says: *"Return ONLY JSON with these keys: keyword, departmentName, designation, status, minSalary, maxSalary."*
2. Parse the JSON into `EmployeeSearchCriteriaDto`.
3. Normalize `status` text into the `EmployeeStatus` enum (lenient — unknown values are ignored, not fatal).
4. Build a dynamic query with `EmployeeSpecifications.fromCriteria(...)` and run `employeeRepository.findAll(spec, pageable)`.
5. Return the matching page **plus** the interpreted criteria so the UI can show *"I understood your query as: …"*.

**Key new concept — the Specification pattern.** A static `@Query` can't easily handle *any* combination of optional filters (especially salary ranges). So we added `JpaSpecificationExecutor<Employee>` to the repository and built predicates programmatically in `EmployeeSpecifications`. Each present filter contributes one predicate; they're AND-ed together. This is the same pattern listed in `08-design-patterns.md` (B).

This feature is a great example of **LLM as a translator**: the model only converts language → structured filter; the **database** does the actual searching. The LLM never sees employee data here, and it can't return wrong people — it just picks filters.

## Feature 2 — HR assistant chatbot

**Endpoint:** `POST /api/ai/chat` (any authenticated user)
**Flow** (`AiService.chat`):
1. Compute an **aggregate** snapshot of the workforce (`computeStatistics()`): totals, counts by status, counts by department, salary min/avg/max, tenure buckets.
2. Put that snapshot into the system prompt and instruct: *"Answer ONLY from this data; if it's not here, say so. Don't invent names/numbers."*
3. Send the user's question and return the reply.

**Why only aggregates?** Two reasons:
- **Privacy** — we don't dump every employee's PII into a prompt.
- **Token limits** — a summary is compact and keeps the model focused.

This is a lightweight form of **RAG** (Retrieval-Augmented Generation): we *retrieve* relevant data from the DB and *augment* the prompt with it, so answers are grounded in real data instead of the model's imagination. (A full RAG system would embed documents into a vector store and retrieve by similarity — a natural next step.)

## Feature 3 — Workforce / attrition insights

**Endpoint:** `GET /api/ai/insights` (ADMIN or MANAGER only)
**Flow** (`AiService.insights`):
1. Compute the same statistics.
2. Ask the LLM to write a short markdown report: a summary, inferred attrition/retention risks (e.g. lots of `ON_LEAVE`/`TERMINATED`, departments with few active staff), and 2–4 recommendations.
3. Return both the narrative **and** the raw statistics (so the UI can show numbers/cards next to the text).

This shows **AI for analytics/summarization** over your own computed metrics. The numbers are deterministic (computed in Java); the LLM only narrates and advises.

## Security

In `SecurityConfig`:
```java
.requestMatchers("/api/ai/insights").hasAnyRole("ADMIN", "MANAGER")
.requestMatchers("/api/ai/**").authenticated()
```
Search and chat: any logged-in user. Insights: managers/admins only. All AI calls still require a valid JWT like every other protected endpoint.

## Error handling

`AiException` → handled in `GlobalExceptionHandler` → **503 Service Unavailable** with a clear message ("is Ollama running / is the model pulled?"). So a missing local model degrades gracefully instead of crashing requests.

## Frontend pieces (in `EMS_frontend`)

- `services/AiService.js` — `aiSearch`, `aiChat`, `aiInsights`.
- `components/AiSearchComponent.jsx` — page at `/ai-search`; shows interpreted filters + results.
- `components/AiInsightsComponent.jsx` — page at `/ai-insights`; "Generate" button, report + stat cards.
- `components/AiChatWidget.jsx` — floating chat bubble shown on every authenticated page.
- Nav links + routes added in `HeaderComponent.jsx` / `App.jsx`.

## How to demo / talk about it

> "I added three AI features backed by a **local** LLM (Ollama) called over REST with `RestClient` — no external API keys. Natural-language search uses the LLM purely as a **translator** into a JPA **Specification** query, so results stay accurate and data never leaves the box. The HR chatbot and insights endpoints use a lightweight **RAG** approach: I feed aggregate stats into the prompt so answers are grounded in real data. Failures degrade gracefully to a 503, and the AI endpoints are role-guarded like the rest of the API."

## Good next steps (learning)
- **Streaming** responses (`stream:true`) for a typing effect.
- **Vector store + embeddings** for true document RAG.
- **Conversation memory** (send prior turns) in the chatbot.
- Swap to **Spring AI** once you upgrade to Spring Boot 3.4+ to get structured-output converters and a provider-agnostic API for free.
