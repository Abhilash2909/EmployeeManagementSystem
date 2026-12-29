package com.abhi.employment.ai;

import com.abhi.employment.ai.OpenAiClient.Provider;
import com.abhi.employment.entity.Employee;
import com.abhi.employment.leave.LeaveService;
import com.abhi.employment.repository.EmployeeRepository;
import com.abhi.employment.security.EmployeeVisibility;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.*;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OpenAiClientTest {
    private final ObjectMapper mapper = new ObjectMapper();
    private final RestClient.Builder builder = RestClient.builder();
    private final MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
    private final OpenAiClient client = new OpenAiClient(builder.build(), mapper, Provider.OPENAI, "test-only", "demo-model");
    private static final String URL = "https://api.openai.com/v1/responses";

    private String response(String text) throws Exception {
        return mapper.writeValueAsString(Map.of("status","completed","output",List.of(
                Map.of("type","reasoning"), Map.of("type","message","content",List.of(
                        Map.of("type","output_text","text",text))))));
    }

    @Test
    void structuredSearch() throws Exception {
        server.expect(requestTo(URL)).andExpect(header("Authorization","Bearer test-only"))
                .andExpect(jsonPath("$.model").value("demo-model"))
                .andExpect(jsonPath("$.input").value("active employees"))
                .andExpect(jsonPath("$.store").value(false))
                .andExpect(jsonPath("$.text.format.strict").value(true))
                .andExpect(jsonPath("$.text.format.schema.additionalProperties").value(false))
                .andRespond(withSuccess(response("""
                        {"status":"ACTIVE","keyword":null,"departmentName":null,"designation":null,
                         "minSalary":null,"maxSalary":null}
                        """), APPLICATION_JSON));
        assertThat(client.searchFilters("filters", "active employees").getStatus()).isEqualTo("ACTIVE");
        server.verify();
    }

    @Test
    void chatAndInsightsSendOnlySelectedStatistics() throws Exception {
        EmployeeRepository repo = mock(EmployeeRepository.class);
        when(repo.findAll()).thenReturn(List.of(Employee.builder().firstName("PrivateName")
                .salary(new BigDecimal("87421")).build()));
        AiService service = new AiService(client, repo, mock(EmployeeVisibility.class));
        server.expect(requestTo(URL)).andExpect(content().string(containsString("totalEmployees")))
                .andExpect(content().string(not(containsString("87421"))))
                .andExpect(content().string(not(containsString("PrivateName"))))
                .andRespond(withSuccess(response("""
                        {"intent":"WORKFORCE","reply":"One employee","year":null,"startDate":null,"endDate":null}
                        """), APPLICATION_JSON));
        server.expect(requestTo(URL)).andExpect(content().string(containsString("totalEmployees")))
                .andExpect(content().string(not(containsString("87421"))))
                .andExpect(content().string(not(containsString("PrivateName"))))
                .andRespond(withSuccess(response("One employee"), APPLICATION_JSON));
        var assistant = new AiAssistant(client, service, mock(LeaveService.class));
        var user = UsernamePasswordAuthenticationToken.authenticated("employee", null, List.of());
        assertThat(assistant.chat(user, "How many?").getReply()).isEqualTo("One employee");
        assertThat(service.insights().getInsights()).isEqualTo("One employee");
        server.verify();
    }

    @Test
    void noKeyMakesNoRequest() {
        OpenAiClient disabled = new OpenAiClient(builder.build(), mapper, Provider.OPENAI, " ", "demo");
        assertThatThrownBy(() -> disabled.chat("test","hello")).isInstanceOf(AiException.class)
                .hasMessageContaining("OPENAI_API_KEY");
        server.verify();
    }

    @ParameterizedTest
    @ValueSource(ints = {401, 429, 500})
    void hidesProviderErrors(int status) {
        server.expect(requestTo(URL)).andRespond(withStatus(HttpStatus.valueOf(status)).body("test-only"));
        assertThatThrownBy(() -> client.chat("instructions","text")).isInstanceOf(AiException.class)
                .hasMessageNotContaining("test-only");
        server.verify();
    }

    @Test
    void incompleteOutputFailsClosed() {
        server.expect(requestTo(URL)).andRespond(withSuccess("{\"status\":\"incomplete\"}", APPLICATION_JSON));
        assertThatThrownBy(() -> client.chat("instructions","text")).isInstanceOf(AiException.class);
    }

    @Test
    void malformedSearchDoesNotReturnRawResponse() throws Exception {
        server.expect(requestTo(URL)).andRespond(withSuccess(response("private output"), APPLICATION_JSON));
        assertThatThrownBy(() -> client.searchFilters("instructions","text"))
                .isInstanceOf(AiException.class).hasMessageNotContaining("private output");
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{}",
            "{\"status\":\"ACTIVE\",\"keyword\":null,\"departmentName\":null,\"designation\":null,\"minSalary\":\"100\",\"maxSalary\":null}",
            "{\"status\":\"ACTIVE\",\"keyword\":null,\"departmentName\":null,\"designation\":null,\"minSalary\":null,\"admin\":true}",
            "{\"status\":\"ACTIVE\",\"status\":null,\"keyword\":null,\"departmentName\":null,\"designation\":null,\"minSalary\":null,\"maxSalary\":null}",
            "{\"status\":\"ACTIVE\",\"keyword\":null,\"departmentName\":null,\"designation\":null,\"minSalary\":null,\"maxSalary\":null} {}"
    })
    void rejectsMalformedFilterShape(String filter) throws Exception {
        server.expect(requestTo(URL)).andRespond(withSuccess(response(filter), APPLICATION_JSON));
        assertThatThrownBy(() -> client.searchFilters("filters", "employees"))
                .isInstanceOf(AiException.class).hasMessage("AI returned invalid search filters.");
    }

    @Test
    void rejectsInvalidAssistantFieldEvenWhenItIsIrrelevantToTheIntent() throws Exception {
        server.expect(requestTo(URL)).andRespond(withSuccess(response("""
                {"intent":"PREVIEW","reply":null,"year":"2030","startDate":"2030-01-07","endDate":"2030-01-08"}
                """), APPLICATION_JSON));
        assertThatThrownBy(() -> client.assistant("instructions", "preview leave"))
                .isInstanceOf(AiException.class).hasMessage("AI returned an invalid assistant response.");
    }

    @Test
    void selectsGroqEndpointAndCredentialForStructuredRequests() throws Exception {
        var groq = new OpenAiConfig().openAiClient(builder.build(), mapper, "groq",
                "openai-test-key", "openai-test-model", "groq-test-key", "openai/gpt-oss-20b");
        server.expect(requestTo("https://api.groq.com/openai/v1/responses"))
                .andExpect(header("Authorization", "Bearer groq-test-key"))
                .andExpect(jsonPath("$.model").value("openai/gpt-oss-20b"))
                .andExpect(jsonPath("$.text.format.name").value("hr_assistant"))
                .andExpect(jsonPath("$.text.format.strict").value(true))
                .andExpect(jsonPath("$.store").value(false))
                .andRespond(withSuccess(response("""
                        {"intent":"POLICY","reply":null,"year":null,"startDate":null,"endDate":null}
                        """), APPLICATION_JSON));
        assertThat(groq.assistant("Choose an intent", "What is the leave policy?").path("intent").asText())
                .isEqualTo("POLICY");
        server.verify();
    }

    @Test
    void missingGroqKeyDoesNotFallBackToOpenAi() {
        var groq = new OpenAiConfig().openAiClient(builder.build(), mapper, "groq",
                "openai-test-key", "openai-test-model", "", "openai/gpt-oss-20b");
        assertThatThrownBy(() -> groq.chat("instructions", "hello"))
                .isInstanceOf(AiException.class).hasMessageContaining("GROQ_API_KEY");
        server.verify();
    }

    @Test
    void refusesToSendAGroqCredentialToOpenAi() {
        var misconfigured = new OpenAiClient(builder.build(), mapper, Provider.OPENAI, "gsk_test", "demo");
        assertThatThrownBy(() -> misconfigured.chat("instructions", "hello"))
                .isInstanceOf(AiException.class).hasMessageContaining("OPENAI_API_KEY").hasMessageNotContaining("gsk_test");
        server.verify();
    }
}
