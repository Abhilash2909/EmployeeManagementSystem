# How Worknexus uses hosted AI

Read [setup and data boundaries](../../../OPENAI_SETUP.md) first.

1. The React client sends the signed-in user's request to Worknexus. Spring Boot selects the provider at startup and uses the corresponding backend credential.
2. AiController validates inputs. Spring Security limits insights to managers and administrators and personal leave actions to linked employee and manager accounts.
3. For search, OpenAiClient checks the JSON shape and types. AiService validates the normalized status and salary bounds and enforces salary visibility before EmployeeSpecifications builds the query in Java.
4. For chat, AiAssistant uses structured model output to answer a workforce question, read the caller's own balance, return the versioned policy citation, or prepare a preview. Personal leave data is read after the model call. The insights screen receives local statistics separately.
5. OpenAiClient sends one HTTPS request to the selected provider's Responses API. The default provider is Groq. It reads completed output messages and maps provider failures to AiException. GlobalExceptionHandler returns a controlled 503 response.
6. OpenAiClientTest uses a fake HTTP server to check requests, parsing and failure handling. AccountAccessTest checks the missing-key path through Spring Security and MVC.
7. To submit leave, the user confirms an account-bound preview. LeaveService rechecks the balance and eligibility and stores one request per confirmation. The direct balance, policy, date preview, and confirmation actions work during a model outage.
