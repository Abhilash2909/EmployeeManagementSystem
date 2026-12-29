package com.abhi.employment;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static org.mockito.Mockito.when;

@SpringBootTest
@AutoConfigureMockMvc
class ApiErrorContractTest {
    @Autowired MockMvc mvc;
    @MockBean com.abhi.employment.service.EmployeeService employees;

    @Test
    void malformedJsonAndInvalidQueryReturnBadRequest() throws Exception {
        mvc.perform(post("/api/auth/login").contentType(APPLICATION_JSON).content("{"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.status").value(400));
        mvc.perform(get("/api/employees").with(user("employee").roles("EMPLOYEE")).param("pageNo", "text"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.path").value("/api/employees"));
    }

    @Test
    void authenticationAndAuthorizationUseTheSameEnvelope() throws Exception {
        mvc.perform(get("/api/employees"))
                .andExpect(status().isUnauthorized()).andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.path").value("/api/employees"));
        mvc.perform(get("/api/accounts/unlinked").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isForbidden()).andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.path").value("/api/accounts/unlinked"));
    }

    @Test
    void unexpectedFailureDoesNotExposeInternalDetails() throws Exception {
        when(employees.getEmployeeById(1L)).thenThrow(new IllegalStateException("internal-data-marker"));
        mvc.perform(get("/api/employees/1").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.message").value("An unexpected server error occurred."));
    }
}
