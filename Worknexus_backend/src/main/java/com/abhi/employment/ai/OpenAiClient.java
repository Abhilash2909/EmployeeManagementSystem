package com.abhi.employment.ai;

import com.abhi.employment.ai.dto.EmployeeSearchCriteriaDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public class OpenAiClient {
    private static final Set<String> SEARCH_FIELDS = Set.of(
            "keyword", "departmentName", "designation", "status", "minSalary", "maxSalary");
    private static final Set<String> ASSISTANT_FIELDS = Set.of("intent", "reply", "year", "startDate", "endDate");
    private final RestClient client;
    private final ObjectMapper mapper;
    private final Provider provider;
    private final String key;
    private final String model;

    OpenAiClient(RestClient openAiTransport, ObjectMapper mapper, Provider provider, String key, String model) {
        this.client = openAiTransport;
        this.mapper = mapper;
        this.provider = provider;
        this.key = key.strip();
        this.model = model;
    }

    public EmployeeSearchCriteriaDto searchFilters(String instructions, String input) {
        String error = "AI returned invalid search filters.";
        JsonNode filters = object(request(instructions, input, searchFormat(), 512), SEARCH_FIELDS, error);
        for (var fields = filters.fields(); fields.hasNext(); ) {
            var field = fields.next();
            JsonNode value = field.getValue();
            if (!value.isNull() && !(field.getKey().endsWith("Salary") ? value.isNumber() : value.isTextual())) {
                throw new AiException(error);
            }
        }
        try {
            return mapper.treeToValue(filters, EmployeeSearchCriteriaDto.class);
        } catch (JsonProcessingException ex) {
            throw new AiException(error);
        }
    }

    public String chat(String instructions, String input) {
        return request(instructions, input, null, 1200);
    }

    JsonNode assistant(String instructions, String input) {
        String error = "AI returned an invalid assistant response.";
        JsonNode answer = object(request(instructions, input, assistantFormat(), 1200), ASSISTANT_FIELDS, error);
        JsonNode year = answer.get("year");
        if (!answer.get("intent").isTextual() || (!year.isNull() && !year.isIntegralNumber())) {
            throw new AiException(error);
        }
        for (String field : List.of("reply", "startDate", "endDate")) {
            JsonNode value = answer.get(field);
            if (!value.isNull() && !value.isTextual()) {
                throw new AiException(error);
            }
        }
        return answer;
    }

    private JsonNode object(String text, Set<String> allowedFields, String error) {
        try {
            JsonNode node = mapper.reader()
                    .with(DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                            DeserializationFeature.FAIL_ON_READING_DUP_TREE_KEY,
                            DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS)
                    .readTree(text);
            if (!node.isObject() || node.size() != allowedFields.size()) {
                throw new AiException(error);
            }
            for (var fields = node.fieldNames(); fields.hasNext(); ) {
                if (!allowedFields.contains(fields.next())) {
                    throw new AiException(error);
                }
            }
            return node;
        } catch (JsonProcessingException ex) {
            throw new AiException(error);
        }
    }

    private String request(String instructions, String input, Map<String, Object> format, int maxTokens) {
        if (key.isEmpty()) {
            throw new AiException("AI is disabled. Configure " + provider.keyVariable + " on the Worknexus backend.");
        }
        if ((provider == Provider.OPENAI && key.startsWith("gsk_"))
                || (provider == Provider.GROQ && key.startsWith("sk-"))) {
            throw new AiException("Configure a " + provider.displayName + " key in " + provider.keyVariable + ".");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("store", false);
        body.put("max_output_tokens", maxTokens);
        body.put("instructions", instructions);
        body.put("input", input);
        if (format != null) {
            body.put("text", Map.of("format", format));
        }
        try {
            JsonNode response = client.post().uri(provider.url)
                    .headers(headers -> headers.setBearerAuth(key))
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body).retrieve().body(JsonNode.class);
            if (response != null && "completed".equals(response.path("status").asText())) {
                for (JsonNode item : response.path("output")) {
                    if (!"message".equals(item.path("type").asText())) continue;
                    for (JsonNode part : item.path("content")) {
                        String text = part.path("text").asText("").strip();
                        if ("output_text".equals(part.path("type").asText()) && !text.isEmpty()) {
                            return text;
                        }
                    }
                }
            }
            throw new AiException("AI could not complete the request. Try rephrasing it.");
        } catch (RestClientResponseException ex) {
            throw new AiException(switch (ex.getStatusCode().value()) {
                case 401, 403 -> provider.displayName + " access denied. Check the server key and model permissions.";
                case 429 -> provider.displayName + " rate limit or quota reached. Check usage before retrying.";
                default -> provider.displayName + " request failed. Check the model and provider availability.";
            });
        } catch (RestClientException ex) {
            throw new AiException(provider.displayName + " is unavailable or returned an unreadable response.");
        }
    }

    private static Map<String, Object> searchFormat() {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (String name : SEARCH_FIELDS) {
            fields.put(name, Map.of("type", List.of(name.endsWith("Salary") ? "number" : "string", "null")));
        }
        return structuredFormat("employee_filters", fields);
    }

    private static Map<String, Object> assistantFormat() {
        var nullableString = Map.of("type", List.of("string", "null"));
        return structuredFormat("hr_assistant", Map.of(
                "intent", Map.of("type", "string",
                        "enum", List.of("WORKFORCE", "BALANCE", "POLICY", "PREVIEW", "CLARIFY")),
                "reply", nullableString,
                "year", Map.of("type", List.of("integer", "null")),
                "startDate", nullableString,
                "endDate", nullableString));
    }

    private static Map<String, Object> structuredFormat(String name, Map<String, Object> fields) {
        return Map.of("type", "json_schema", "name", name, "strict", true,
                "schema", Map.of("type", "object", "properties", fields,
                        "required", fields.keySet(), "additionalProperties", false));
    }

    enum Provider {
        OPENAI("OpenAI", "https://api.openai.com/v1/responses", "OPENAI_API_KEY"),
        GROQ("Groq", "https://api.groq.com/openai/v1/responses", "GROQ_API_KEY");

        private final String displayName;
        private final String url;
        private final String keyVariable;

        Provider(String displayName, String url, String keyVariable) {
            this.displayName = displayName;
            this.url = url;
            this.keyVariable = keyVariable;
        }

        static Provider fromSetting(String value) {
            return switch (value.strip().toLowerCase(Locale.ROOT)) {
                case "openai" -> OPENAI;
                case "groq" -> GROQ;
                default -> throw new IllegalArgumentException("WORKNEXUS_AI_PROVIDER must be openai or groq.");
            };
        }
    }
}
