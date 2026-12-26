# How EMS uses OpenAI

Read [setup and data boundaries](../../../OPENAI_SETUP.md) first.

1. The React client sends the signed-in user's request to EMS. The provider key stays in Spring Boot.
2. AiController validates inputs and forwards them to AiService. SecurityConfig limits insights to managers and administrators.
3. For search, OpenAiClient requests strict JSON output. The model provides filter values. EmployeeSpecifications builds the database query in Java. The model has no direct database connection.
4. For chat and insights, AiService selects counts and department names for the prompt. The insights screen also receives local statistics separately.
5. OpenAiClient sends one HTTPS request to the Responses API. It reads completed output messages and maps provider failures to AiException. GlobalExceptionHandler returns a controlled 503 response.
6. OpenAiClientTest uses a fake HTTP server to check requests, parsing and failure handling. AccountAccessTest checks the missing-key path through Spring Security and MVC.
