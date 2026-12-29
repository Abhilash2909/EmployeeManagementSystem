package com.abhi.employment.leave;

import com.abhi.employment.TestEnvironment;
import com.abhi.employment.exception.ConflictException;
import com.abhi.employment.exception.ResourceNotFoundException;
import com.abhi.employment.leave.LeaveModels.RequestDates;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import javax.sql.DataSource;
import java.sql.Timestamp;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.TemporalAdjusters;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class LeaveFlowTest {
    private static final String MYSQL_URL = TestEnvironment.worknexusSetting("LEAVE_MYSQL_URL");
    private final LocalDate monday = LocalDate.now().plusYears(1).withDayOfYear(1)
            .with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY));

    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    @Autowired DataSource dataSource;
    @Autowired LeaveService leave;

    @DynamicPropertySource
    static void database(DynamicPropertyRegistry properties) {
        if (MYSQL_URL == null) {
            properties.add("spring.datasource.url", () -> "jdbc:h2:mem:leave_test;DB_CLOSE_DELAY=-1;MODE=MySQL");
            return;
        }
        if (!MYSQL_URL.matches("jdbc:mysql://127[.]0[.]0[.]1:[0-9]+/ems_leave_test(_[a-z0-9]+)?")) {
            throw new IllegalArgumentException("Use a disposable loopback MySQL schema named ems_leave_test or ems_leave_test_<suffix>.");
        }
        properties.add("spring.datasource.url", () -> MYSQL_URL);
        properties.add("spring.datasource.username", () -> TestEnvironment.worknexusSetting("LEAVE_MYSQL_USER"));
        properties.add("spring.datasource.password", () -> TestEnvironment.worknexusSetting("LEAVE_MYSQL_PASSWORD"));
        properties.add("spring.datasource.driver-class-name", () -> "com.mysql.cj.jdbc.Driver");
        properties.add("spring.jpa.properties.hibernate.dialect", () -> "org.hibernate.dialect.MySQLDialect");
        properties.add("spring.jpa.hibernate.ddl-auto", () -> "validate");
        properties.add("spring.flyway.enabled", () -> "true");
    }

    @BeforeAll
    void createLeaveTables() {
        if (MYSQL_URL == null) {
            new ResourceDatabasePopulator(new ClassPathResource("db/migration/V3__leave_requests.sql"),
                    new ClassPathResource("db/migration/V4__leave_previews.sql"))
                    .execute(dataSource);
        } else {
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM employees", Integer.class)).isZero();
            assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users", Integer.class)).isZero();
        }
    }

    @BeforeEach
    void seed() {
        jdbc.update("DELETE FROM leave_previews");
        jdbc.update("DELETE FROM leave_decisions");
        jdbc.update("DELETE FROM leave_requests");
        jdbc.update("DELETE FROM leave_balances");
        jdbc.update("DELETE FROM leave_assignments");
        jdbc.update("DELETE FROM users");
        jdbc.update("DELETE FROM employees");
        createAccount("employee", "EMPLOYEE", 1);
        createAccount("manager", "MANAGER", 2);
        createAccount("other", "MANAGER", 3);
    }

    @Test
    void assignmentAccessValidationAndRejection() throws Exception {
        submit(monday, monday).andExpect(status().isConflict());
        assign(2, 2).andExpect(status().isBadRequest());
        assign(1, 1).andExpect(status().isBadRequest());
        assign(1, 2).andExpect(status().isNoContent());
        submit(monday, monday.minusDays(1)).andExpect(status().isBadRequest());
        submit(LocalDate.now().minusDays(1), monday).andExpect(status().isBadRequest());
        submit(monday.minusDays(2).with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY)),
                monday.minusDays(1)).andExpect(status().isBadRequest());
        submit(monday.withDayOfYear(monday.lengthOfYear()), monday.plusYears(1))
                .andExpect(status().isBadRequest());
        submit(monday, monday.plusWeeks(5)).andExpect(status().isConflict());
        long id = createRequest(monday, monday.plusDays(1));
        submit(monday.plusDays(1), monday.plusDays(3)).andExpect(status().isConflict());
        mvc.perform(get("/api/leave/reviews").with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isForbidden());
        mvc.perform(get("/api/leave/reviews").with(user("other").roles("MANAGER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        decision(id, "other", "APPROVED").andExpect(status().isNotFound());
        decision(id, "manager", "REJECTED").andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("REJECTED"));
        decision(id, "manager", "APPROVED").andExpect(status().isConflict());
        overview(20);
        submit(monday, monday).andExpect(status().isCreated());
    }

    @Test
    void concurrentApprovalsChargeExactlyOnceAndAuditOnce() throws Exception {
        assign(1, 2).andExpect(status().isNoContent());
        long id = createRequest(monday, monday.plusDays(1));
        var ready = new CyclicBarrier(2);
        Callable<Integer> approve = () -> {
            ready.await(5, TimeUnit.SECONDS);
            return decision(id, "manager", "APPROVED").andReturn().getResponse().getStatus();
        };
        try (var workers = Executors.newFixedThreadPool(2)) {
            var first = workers.submit(approve);
            var second = workers.submit(approve);
            assertThat(first.get(15, TimeUnit.SECONDS)).isEqualTo(200);
            assertThat(second.get(15, TimeUnit.SECONDS)).isEqualTo(200);
        }
        overview(18);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM leave_decisions WHERE request_id = ?", Integer.class, id))
                .isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT reviewer_id FROM leave_decisions WHERE request_id = ?", Long.class, id))
                .isEqualTo(2L);
    }

    @Test
    void approvalRechecksBalanceAndRollsBackWhenAuditFails() throws Exception {
        assign(1, 2).andExpect(status().isNoContent());
        long first = createRequest(monday, monday.plusWeeks(2));
        LocalDate later = monday.plusWeeks(3);
        long second = createRequest(later, later.plusWeeks(2));
        decision(first, "manager", "APPROVED").andExpect(status().isOk());
        decision(second, "manager", "APPROVED").andExpect(status().isConflict());
        overview(9);

        long third = createRequest(monday.plusWeeks(7), monday.plusWeeks(7));
        jdbc.update("INSERT INTO leave_decisions(request_id, reviewer_id, outcome) VALUES (?, 2, 'APPROVED')", third);
        decision(third, "manager", "APPROVED").andExpect(status().isConflict());
        overview(9);
        assertThat(jdbc.queryForObject("SELECT status FROM leave_requests WHERE id = ?", String.class, third))
                .isEqualTo("PENDING");
    }

    @Test
    void employeeCanStillBeDeletedAndDecisionRemainsAuditable() throws Exception {
        assign(1, 2).andExpect(status().isNoContent());
        long id = createRequest(monday, monday);
        decision(id, "manager", "APPROVED").andExpect(status().isOk());

        mvc.perform(delete("/api/employees/1").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk());
        mvc.perform(get("/api/leave/reviews").with(user("manager").roles("MANAGER")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        decision(id, "manager", "APPROVED").andExpect(status().isNotFound());
        assertThat(jdbc.queryForObject("SELECT employee_reference FROM leave_requests WHERE id = ?", Long.class, id))
                .isEqualTo(1L);
        assertThat(jdbc.queryForObject("SELECT outcome FROM leave_decisions WHERE request_id = ?", String.class, id))
                .isEqualTo("APPROVED");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM leave_balances WHERE employee_id = 1", Integer.class))
                .isZero();
    }

    @Test
    void concurrentConfirmationsSubmitExactlyOnceWithTheOriginalDates() throws Exception {
        assign(1, 2).andExpect(status().isNoContent());
        var dates = new RequestDates(monday, monday.plusDays(1));
        var preview = leave.preview("employee", dates);
        UUID id = UUID.fromString(preview.id());
        assertThat(preview.startDate()).isEqualTo(dates.startDate());
        assertThat(preview.endDate()).isEqualTo(dates.endDate());
        assertThat(preview.days()).isEqualTo(2);
        assertThat(preview.balance()).isEqualTo(20);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM leave_requests", Integer.class)).isZero();
        assertThatThrownBy(() -> leave.confirm("manager", id))
                .isInstanceOf(ResourceNotFoundException.class);

        var ready = new CyclicBarrier(2);
        Callable<LeaveModels.Request> confirm = () -> {
            ready.await(5, TimeUnit.SECONDS);
            return leave.confirm("employee", id);
        };
        try (var workers = Executors.newFixedThreadPool(2)) {
            var first = workers.submit(confirm);
            var second = workers.submit(confirm);
            var saved = first.get(15, TimeUnit.SECONDS);
            assertThat(second.get(15, TimeUnit.SECONDS)).isEqualTo(saved);
            assertThat(saved.startDate()).isEqualTo(dates.startDate());
            assertThat(saved.endDate()).isEqualTo(dates.endDate());
            assertThat(saved.status()).isEqualTo(LeaveModels.Status.PENDING);
        }
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM leave_requests", Integer.class)).isEqualTo(1);
        assertThat(leave.balance("employee", monday.getYear()).balance()).isEqualTo(20);
    }

    @Test
    void rejectsExpiredAndStalePreviewsWithoutSubmitting() throws Exception {
        assign(1, 2).andExpect(status().isNoContent());
        var dates = new RequestDates(monday, monday.plusDays(1));
        var expired = leave.preview("employee", dates);
        jdbc.update("UPDATE leave_previews SET expires_at = ? WHERE id = ?",
                Timestamp.from(Instant.now().minusSeconds(60)), expired.id());
        assertThatThrownBy(() -> leave.confirm("employee", UUID.fromString(expired.id())))
                .isInstanceOf(ConflictException.class).hasMessageContaining("expired");

        var stale = leave.preview("employee", dates);
        long existing = createRequest(monday.plusWeeks(1), monday.plusWeeks(1));
        decision(existing, "manager", "APPROVED").andExpect(status().isOk());
        assertThatThrownBy(() -> leave.confirm("employee", UUID.fromString(stale.id())))
                .isInstanceOf(ConflictException.class).hasMessageContaining("balance changed");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM leave_requests", Integer.class)).isEqualTo(1);
    }

    @Test
    void rechecksOverlapCreatedAfterThePreview() throws Exception {
        assign(1, 2).andExpect(status().isNoContent());
        var preview = leave.preview("employee", new RequestDates(monday, monday.plusDays(1)));
        createRequest(monday, monday);

        assertThatThrownBy(() -> leave.confirm("employee", UUID.fromString(preview.id())))
                .isInstanceOf(ConflictException.class).hasMessageContaining("overlap");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM leave_requests", Integer.class)).isEqualTo(1);
    }

    private void createAccount(String username, String role, long id) {
        String email = username + "@example.test";
        jdbc.update("""
                INSERT INTO employees (id, first_name, last_name, email_id, status)
                VALUES (?, ?, 'Synthetic', ?, 'ACTIVE')
                """, id, username, email);
        jdbc.update("""
                INSERT INTO users (id, username, email, password, role, enabled, pending_approval, employee_id)
                VALUES (?, ?, ?, 'mock-session-only', ?, TRUE, FALSE, ?)
                """, id, username, email, "ROLE_" + role, id);
    }

    private ResultActions assign(long employeeId, long reviewerId) throws Exception {
        return mvc.perform(put("/api/leave/assignments/{id}", employeeId).with(user("admin").roles("ADMIN"))
                .contentType(APPLICATION_JSON).content("{\"reviewerId\":" + reviewerId + "}"));
    }

    private ResultActions submit(LocalDate start, LocalDate end) throws Exception {
        return mvc.perform(post("/api/leave/requests").with(user("employee").roles("EMPLOYEE"))
                .contentType(APPLICATION_JSON).content("""
                        {"startDate":"%s","endDate":"%s"}
                        """.formatted(start, end)));
    }

    private long createRequest(LocalDate start, LocalDate end) throws Exception {
        String json = submit(start, end).andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return com.jayway.jsonpath.JsonPath.<Number>read(json, "$.id").longValue();
    }

    private ResultActions decision(long id, String reviewer, String outcome) throws Exception {
        return mvc.perform(put("/api/leave/reviews/{id}", id).with(user(reviewer).roles("MANAGER"))
                .contentType(APPLICATION_JSON).content("{\"decision\":\"" + outcome + "\"}"));
    }

    private void overview(int balance) throws Exception {
        mvc.perform(get("/api/leave/me").param("year", String.valueOf(monday.getYear()))
                        .with(user("employee").roles("EMPLOYEE")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.balance").value(balance));
    }
}
