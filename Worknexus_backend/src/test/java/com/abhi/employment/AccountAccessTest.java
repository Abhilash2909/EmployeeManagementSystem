package com.abhi.employment;

import com.abhi.employment.enums.Role;
import com.abhi.employment.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {"worknexus.bootstrap.admin-password=", "openai.api-key="})
@AutoConfigureMockMvc
@Transactional
class AccountAccessTest {
    @Autowired MockMvc mvc;
    @Autowired UserRepository users;
    @Autowired ObjectMapper json;

    @Test
    void noDefaultAdministrator() {
        assertThat(users.existsByUsername("admin")).isFalse();
    }

    @Test
    void failedLoginReturnsUnauthorized() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content("{\"username\":\"unknown\",\"password\":\"incorrect\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid username or password"));
    }

    @Test
    @org.springframework.security.test.context.support.WithMockUser(roles = "ADMIN")
    void missingProviderKeyOnlyDisablesAi() throws Exception {
        mvc.perform(post("/api/ai/chat").contentType(APPLICATION_JSON).content("{\"message\":\"hello\"}"))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(post("/api/ai/search").contentType(APPLICATION_JSON).content("{\"query\":\"active\"}"))
                .andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/ai/insights")).andExpect(status().isServiceUnavailable());
        mvc.perform(get("/api/departments")).andExpect(status().isOk());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "ROLE_ADMIN", "ROLE_MANAGER"})
    void signupAlwaysCreatesEmployeeAndEnforcesPermissions(String requestedRole) throws Exception {
        var request = json.createObjectNode().put("username", "sam")
                .put("email", "sam@example.org").put("password", "sample-pass-123");
        if (!requestedRole.isEmpty()) {
            request.put("role", requestedRole);
        }
        mvc.perform(post("/api/auth/register").contentType(APPLICATION_JSON).content(request.toString()))
                .andExpect(status().isCreated());
        var user = users.findByUsername("sam").orElseThrow();
        assertThat(user.getRole()).isEqualTo(Role.ROLE_EMPLOYEE);
        assertThat(user.getPassword()).isNotEqualTo("sample-pass-123");

        mvc.perform(post("/api/auth/register").contentType(APPLICATION_JSON).content(request.toString()))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content("{\"username\":\"sam\",\"password\":\"sample-pass-123\"}"))
                .andExpect(status().isUnauthorized());
        user.setEnabled(true);
        user.setPendingApproval(false);
        users.saveAndFlush(user);
        var login = mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON)
                        .content("{\"username\":\"sam\",\"password\":\"sample-pass-123\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.role").value("ROLE_EMPLOYEE"))
                .andReturn().getResponse().getContentAsString();
        var bearer = "Bearer " + json.readTree(login).get("token").asText();
        mvc.perform(get("/api/departments").header("Authorization", bearer)).andExpect(status().isOk());
        for (String endpoint : new String[]{"/api/departments", "/api/employees"}) {
            mvc.perform(post(endpoint).header("Authorization", bearer)
                    .contentType(APPLICATION_JSON).content("{}")).andExpect(status().isForbidden());
        }
        user.setEnabled(false);
        users.saveAndFlush(user);
        mvc.perform(get("/api/departments").header("Authorization", bearer))
                .andExpect(status().isUnauthorized());
    }
}
