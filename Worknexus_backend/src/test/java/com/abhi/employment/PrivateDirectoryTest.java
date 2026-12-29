package com.abhi.employment;

import com.abhi.employment.ai.OpenAiClient;
import com.abhi.employment.ai.dto.EmployeeSearchCriteriaDto;
import com.abhi.employment.entity.Employee;
import com.abhi.employment.enums.EmployeeStatus;
import com.abhi.employment.repository.EmployeeRepository;
import com.abhi.employment.repository.UserRepository;
import com.abhi.employment.security.JwtUtils;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"worknexus.bootstrap.admin-password=", "openai.api-key="})
@AutoConfigureMockMvc
@Transactional
class PrivateDirectoryTest {
    private static final String PASSWORD = "sample-pass-123";

    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired EmployeeRepository employees;
    @Autowired ObjectMapper json;
    @Autowired JwtUtils jwtUtils;
    @MockBean OpenAiClient openAiClient;

    private final RequestPostProcessor admin = user("root").roles("ADMIN");
    private Employee asha;
    private Employee ben;

    @BeforeEach
    void createEmployees() {
        asha = employee("Asha", "asha@example.org", "+911111111111", 90000);
        ben = employee("Ben", "ben@example.org", "+922222222222", 70000);
    }

    @Test
    void newAccountCannotLogInUntilApproved() throws Exception {
        register("asha");
        mvc.perform(login("asha"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value(
                        "This account is not active. New accounts need administrator approval."));
        mvc.perform(get("/api/accounts/unlinked").with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("asha"))
                .andExpect(jsonPath("$[0].pending").value(true))
                .andExpect(jsonPath("$[0].password").doesNotExist());

        approve("asha", asha, "ROLE_EMPLOYEE").andExpect(status().isOk());

        mvc.perform(login("asha")).andExpect(status().isOk());
        mvc.perform(get("/api/accounts/unlinked").with(admin)).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void approvalIsRestrictedAndValidated() throws Exception {
        register("asha");
        register("copycat");
        mvc.perform(get("/api/accounts/unlinked").with(user("m").roles("MANAGER")))
                .andExpect(status().isForbidden());
        approve("asha", asha, "ROLE_ADMIN").andExpect(status().isConflict());
        approve("asha", asha, "ROLE_EMPLOYEE").andExpect(status().isOk());
        approve("copycat", asha, "ROLE_EMPLOYEE").andExpect(status().isConflict());

        mvc.perform(delete("/api/accounts/" + userId("asha")).with(admin)).andExpect(status().isConflict());
        mvc.perform(delete("/api/accounts/" + userId("copycat")).with(admin)).andExpect(status().isOk());
        assertThat(users.existsByUsername("copycat")).isFalse();
    }

    @Test
    void employeeSeesOnlyOwnSalaryAndPhone() throws Exception {
        String token = approvedToken("asha", asha, "ROLE_EMPLOYEE");

        mvc.perform(get("/api/employees/" + asha.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.salary").exists())
                .andExpect(jsonPath("$.phone").exists());
        mvc.perform(get("/api/employees/" + ben.getId()).header("Authorization", token))
                .andExpect(jsonPath("$.firstName").value("Ben"))
                .andExpect(jsonPath("$.salary").doesNotExist())
                .andExpect(jsonPath("$.phone").doesNotExist());
        mvc.perform(get("/api/employees").header("Authorization", token))
                .andExpect(jsonPath("$.content[0].salary").exists())
                .andExpect(jsonPath("$.content[1].salary").doesNotExist())
                .andExpect(jsonPath("$.content[1].phone").doesNotExist());
        for (String field : new String[]{"salary", "Salary", "phone"}) {
            mvc.perform(get("/api/employees?sortBy=" + field).header("Authorization", token))
                    .andExpect(status().isForbidden());
        }
        mvc.perform(get("/api/employees?sortBy=firstName").header("Authorization", token))
                .andExpect(status().isOk());
    }

    @Test
    void managerSeesPrivateFields() throws Exception {
        String token = approvedToken("asha", asha, "ROLE_MANAGER");

        mvc.perform(get("/api/employees?sortBy=salary").header("Authorization", token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].firstName").value("Ben"))
                .andExpect(jsonPath("$.content[0].salary").exists())
                .andExpect(jsonPath("$.content[0].phone").exists());
    }

    @Test
    void aiSearchFollowsTheSameRules() throws Exception {
        String token = approvedToken("asha", asha, "ROLE_EMPLOYEE");
        when(openAiClient.searchFilters(any(), any()))
                .thenReturn(EmployeeSearchCriteriaDto.builder().keyword("ben").build());
        mvc.perform(aiSearch().header("Authorization", token))
                .andExpect(jsonPath("$.results.content[0].firstName").value("Ben"))
                .andExpect(jsonPath("$.results.content[0].salary").doesNotExist())
                .andExpect(jsonPath("$.results.content[0].phone").doesNotExist());

        when(openAiClient.searchFilters(any(), any()))
                .thenReturn(EmployeeSearchCriteriaDto.builder().minSalary(BigDecimal.valueOf(60000)).build());
        mvc.perform(aiSearch().header("Authorization", token)).andExpect(status().isForbidden());
        mvc.perform(aiSearch().with(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.results.content[0].salary").exists());
    }

    @Test
    void deletingAnEmployeeDisablesTheirAccount() throws Exception {
        String token = approvedToken("asha", asha, "ROLE_EMPLOYEE");

        mvc.perform(delete("/api/employees/" + asha.getId()).with(admin)).andExpect(status().isOk());

        mvc.perform(get("/api/departments").header("Authorization", token)).andExpect(status().isUnauthorized());
        mvc.perform(login("asha")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/accounts/unlinked").with(admin)).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void expiredTokenIsRejected() throws Exception {
        approvedToken("asha", asha, "ROLE_EMPLOYEE");
        Object lifetime = ReflectionTestUtils.getField(jwtUtils, "jwtExpirationMs");
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", -1000L);
        String expired = jwtUtils.generateToken(users.findByUsername("asha").orElseThrow());
        ReflectionTestUtils.setField(jwtUtils, "jwtExpirationMs", lifetime);

        mvc.perform(get("/api/departments").header("Authorization", "Bearer " + expired))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyConfiguredOriginsAreAllowed() throws Exception {
        mvc.perform(options("/api/employees").header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
        mvc.perform(options("/api/employees").header("Origin", "https://attacker.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }

    private Employee employee(String firstName, String email, String phone, int salary) {
        return employees.save(Employee.builder()
                .firstName(firstName).lastName("Rao").email(email).phone(phone)
                .salary(BigDecimal.valueOf(salary)).status(EmployeeStatus.ACTIVE).build());
    }

    private void register(String username) throws Exception {
        var request = json.createObjectNode().put("username", username)
                .put("email", username + "@example.org").put("password", PASSWORD);
        mvc.perform(post("/api/auth/register").contentType(APPLICATION_JSON).content(request.toString()))
                .andExpect(status().isCreated());
    }

    private org.springframework.test.web.servlet.ResultActions approve(
            String username, Employee employee, String role) throws Exception {
        var request = json.createObjectNode().put("employeeId", employee.getId()).put("role", role);
        return mvc.perform(put("/api/accounts/" + userId(username) + "/approve").with(admin)
                .contentType(APPLICATION_JSON).content(request.toString()));
    }

    private Long userId(String username) {
        return users.findByUsername(username).orElseThrow().getId();
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder login(String username) {
        var request = json.createObjectNode().put("username", username).put("password", PASSWORD);
        return post("/api/auth/login").contentType(APPLICATION_JSON).content(request.toString());
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder aiSearch() {
        return post("/api/ai/search").contentType(APPLICATION_JSON).content("{\"query\":\"people\"}");
    }

    private String approvedToken(String username, Employee employee, String role) throws Exception {
        register(username);
        approve(username, employee, role).andExpect(status().isOk());
        String body = mvc.perform(login(username)).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        JsonNode response = json.readTree(body);
        return "Bearer " + response.get("token").asText();
    }
}
