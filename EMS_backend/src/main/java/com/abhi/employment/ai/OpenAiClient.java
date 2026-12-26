package com.abhi.employment.ai;

import com.abhi.employment.ai.dto.EmployeeSearchCriteriaDto;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class OpenAiClient {
    private static final String URL = "https://api.openai.com/v1/responses";
    private final RestClient client;
    private final ObjectMapper mapper;
    private final String key;
    private final String model;

    public OpenAiClient(RestClient openAiTransport, ObjectMapper mapper,
                        @Value("${openai.api-key:}") String key,
                        @Value("${openai.model:gpt-5.4-mini}") String model) {
        this.client = openAiTransport;
        this.mapper = mapper;
        this.key = key.strip();
        this.model = model;
    }

    public EmployeeSearchCriteriaDto searchFilters(String instructions, String input) {
        String text = request(instructions, input, true);
        try {
            EmployeeSearchCriteriaDto filters = mapper.readValue(text, EmployeeSearchCriteriaDto.class);
            if (filters == null) {
                throw new AiException("AI returned no filters.");
            }
            return filters;
        } catch (JsonProcessingException ex) {
            throw new AiException("AI returned invalid search filters.");
        }
    }

    public String chat(String instructions, String input) {
        return request(instructions, input, false);
    }

    private String request(String instructions, String input, boolean search) {
        if (key.isEmpty()) {
            throw new AiException("AI is disabled. Configure OPENAI_API_KEY on the EMS backend.");
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", model);
        body.put("store", false);
        body.put("max_output_tokens", search ? 512 : 1200);
        body.put("instructions", instructions);
        body.put("input", input);
        if (search) {
            body.put("text", Map.of("format", searchFormat()));
        }
        try {
            JsonNode response = client.post().uri(URL)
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
                case 401, 403 -> "OpenAI access denied. Check the server key and model permissions.";
                case 429 -> "OpenAI rate limit or quota reached. Check usage before retrying.";
                default -> "OpenAI request failed. Check the model and provider availability.";
            });
        } catch (RestClientException ex) {
            throw new AiException("OpenAI is unavailable or returned an unreadable response.");
        }
    }

    private static Map<String, Object> searchFormat() {
        Map<String, Object> fields = new LinkedHashMap<>();
        for (String name : List.of("keyword", "departmentName", "designation", "status", "minSalary", "maxSalary")) {
            fields.put(name, Map.of("type", List.of(name.endsWith("Salary") ? "number" : "string", "null")));
        }
        return Map.of("type", "json_schema", "name", "employee_filters", "strict", true,
                "schema", Map.of("type", "object", "properties", fields,
                        "required", fields.keySet(), "additionalProperties", false));
    }
}
