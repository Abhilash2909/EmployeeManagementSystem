package com.abhi.employment.leave;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

import static com.abhi.employment.leave.LeaveModels.*;

@Repository
@RequiredArgsConstructor
class LeaveStore {
    private static final String REQUESTS = """
            SELECT r.id, COALESCE(CONCAT(e.first_name, ' ', e.last_name), r.employee_name) AS employee_name,
                   r.start_date, r.end_date, r.days, r.status, d.decided_at
            FROM leave_requests r
            LEFT JOIN employees e ON e.id = r.employee_id
            LEFT JOIN leave_decisions d ON d.request_id = r.id
            """;
    private static final String MANAGERS = """
            SELECT u.id, u.username, e.id AS employee_id, CONCAT(e.first_name, ' ', e.last_name) AS name
            FROM users u JOIN employees e ON e.id = u.employee_id
            WHERE u.role = 'ROLE_MANAGER' AND u.enabled = TRUE AND u.pending_approval = FALSE
            """;
    private static final RowMapper<Request> REQUEST_ROW = (rs, row) -> {
        Timestamp decidedAt = rs.getTimestamp("decided_at");
        return new Request(rs.getLong("id"), rs.getString("employee_name"),
                rs.getObject("start_date", LocalDate.class), rs.getObject("end_date", LocalDate.class),
                rs.getInt("days"), Status.valueOf(rs.getString("status")),
                decidedAt == null ? null : decidedAt.toInstant());
    };
    private static final RowMapper<ManagerOption> MANAGER_OPTION = (rs, row) ->
            new ManagerOption(rs.getLong("id"), rs.getString("name"), rs.getString("username"));

    private final JdbcTemplate jdbc;

    boolean lockEmployee(long employeeId) {
        return !jdbc.queryForList("SELECT id FROM employees WHERE id = ? FOR UPDATE", Long.class, employeeId).isEmpty();
    }

    Optional<Requester> requesterAccount(String username) {
        return jdbc.query("""
                SELECT id, employee_id FROM users
                WHERE username = ? AND enabled = TRUE AND pending_approval = FALSE
                  AND employee_id IS NOT NULL AND role IN ('ROLE_EMPLOYEE', 'ROLE_MANAGER')
                """, (rs, row) -> new Requester(rs.getLong("id"), rs.getLong("employee_id")), username)
                .stream().findFirst();
    }

    void createPreview(UUID id, Requester requester, RequestDates dates, int balance, Instant now, Instant expiresAt) {
        jdbc.update("""
                DELETE FROM leave_previews
                WHERE employee_id = ? AND request_id IS NULL AND expires_at <= ?
                """, requester.employeeId(), Timestamp.from(now));
        jdbc.update("""
                INSERT INTO leave_previews (id, account_id, employee_id, start_date, end_date, preview_balance, expires_at)
                VALUES (?, ?, ?, ?, ?, ?, ?)
                """, id.toString(), requester.id(), requester.employeeId(), dates.startDate(), dates.endDate(),
                balance, Timestamp.from(expiresAt));
    }

    Optional<StoredPreview> preview(UUID id, Requester requester) {
        return jdbc.query("""
                SELECT start_date, end_date, preview_balance, expires_at, request_id
                FROM leave_previews
                WHERE id = ? AND account_id = ? AND employee_id = ?
                """, (rs, row) -> new StoredPreview(
                        new RequestDates(rs.getObject("start_date", LocalDate.class),
                                rs.getObject("end_date", LocalDate.class)),
                        rs.getInt("preview_balance"), rs.getTimestamp("expires_at").toInstant(),
                        rs.getObject("request_id", Long.class)),
                id.toString(), requester.id(), requester.employeeId()).stream().findFirst();
    }

    void markConfirmed(UUID id, Requester requester, long requestId) {
        int updated = jdbc.update("""
                UPDATE leave_previews SET request_id = ?
                WHERE id = ? AND account_id = ? AND employee_id = ? AND request_id IS NULL
                """, requestId, id.toString(), requester.id(), requester.employeeId());
        if (updated != 1) {
            throw new IllegalStateException("Could not persist leave confirmation.");
        }
    }

    Optional<Long> employeeForReview(long requestId, long reviewerId) {
        return jdbc.queryForList("""
                SELECT r.employee_id FROM leave_requests r
                JOIN leave_assignments a ON a.employee_id = r.employee_id
                WHERE r.id = ? AND a.reviewer_id = ?
                """, Long.class, requestId, reviewerId)
                .stream().findFirst();
    }

    Optional<Integer> balance(long employeeId, int year) {
        return jdbc.queryForList("SELECT remaining_days FROM leave_balances WHERE employee_id = ? AND leave_year = ?",
                Integer.class, employeeId, year).stream().findFirst();
    }

    void saveBalance(long employeeId, int year, int remaining) {
        int updated = jdbc.update("UPDATE leave_balances SET remaining_days = ? WHERE employee_id = ? AND leave_year = ?",
                remaining, employeeId, year);
        if (updated == 0) {
            jdbc.update("INSERT INTO leave_balances (employee_id, leave_year, remaining_days) VALUES (?, ?, ?)",
                    employeeId, year, remaining);
        }
    }

    boolean overlaps(long employeeId, LocalDate start, LocalDate end) {
        return !jdbc.queryForList("""
                SELECT id FROM leave_requests
                WHERE employee_id = ? AND status IN ('PENDING', 'APPROVED')
                  AND start_date <= ? AND end_date >= ?
                """, Long.class, employeeId, end, start).isEmpty();
    }

    long submit(long employeeId, LocalDate start, LocalDate end, int days) {
        var key = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement("""
                    INSERT INTO leave_requests
                        (employee_id, employee_reference, employee_name, start_date, end_date, days, status)
                    SELECT id, id, CONCAT(first_name, ' ', last_name), ?, ?, ?, 'PENDING'
                    FROM employees WHERE id = ?
                    """, Statement.RETURN_GENERATED_KEYS);
            statement.setObject(1, start);
            statement.setObject(2, end);
            statement.setInt(3, days);
            statement.setLong(4, employeeId);
            return statement;
        }, key);
        return Objects.requireNonNull(key.getKey()).longValue();
    }

    Request request(long id) {
        return jdbc.queryForObject(REQUESTS + " WHERE r.id = ?", REQUEST_ROW, id);
    }

    List<Request> ownRequests(long employeeId, int year) {
        return jdbc.query(REQUESTS + " WHERE r.employee_id = ? AND r.start_date BETWEEN ? AND ? ORDER BY r.id DESC",
                REQUEST_ROW, employeeId, LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
    }

    List<Request> reviews(long reviewerId) {
        return jdbc.query(REQUESTS + """
                JOIN leave_assignments a ON a.employee_id = r.employee_id
                WHERE a.reviewer_id = ?
                ORDER BY CASE WHEN r.status = 'PENDING' THEN 0 ELSE 1 END, r.id DESC
                """, REQUEST_ROW, reviewerId);
    }

    void recordDecision(long requestId, long reviewerId, Decision decision) {
        jdbc.update("UPDATE leave_requests SET status = ? WHERE id = ?", decision.name(), requestId);
        jdbc.update("INSERT INTO leave_decisions (request_id, reviewer_id, outcome) VALUES (?, ?, ?)",
                requestId, reviewerId, decision.name());
    }

    Optional<Long> assignedReviewer(long employeeId) {
        return jdbc.queryForList("SELECT reviewer_id FROM leave_assignments WHERE employee_id = ?",
                Long.class, employeeId).stream().findFirst();
    }

    Optional<ManagerOption> activeReviewer(long employeeId) {
        return jdbc.query(MANAGERS + """
                 AND EXISTS (SELECT 1 FROM leave_assignments a WHERE a.employee_id = ? AND a.reviewer_id = u.id)
                """, MANAGER_OPTION, employeeId)
                .stream().findFirst();
    }

    Optional<Reviewer> reviewerAccount(String username) {
        return jdbc.query(MANAGERS + " AND u.username = ?",
                (rs, row) -> new Reviewer(rs.getLong("id"), rs.getLong("employee_id")), username)
                .stream().findFirst();
    }

    boolean eligibleReviewer(long reviewerId, long employeeId) {
        return !jdbc.queryForList(MANAGERS + " AND u.id = ? AND e.id <> ?", reviewerId, employeeId).isEmpty();
    }

    void assign(long employeeId, long reviewerId) {
        if (assignedReviewer(employeeId).isPresent()) {
            jdbc.update("UPDATE leave_assignments SET reviewer_id = ? WHERE employee_id = ?", reviewerId, employeeId);
        } else {
            jdbc.update("INSERT INTO leave_assignments (employee_id, reviewer_id) VALUES (?, ?)", employeeId, reviewerId);
        }
    }

    Assignments assignments() {
        var employees = jdbc.query("""
                SELECT e.id, CONCAT(e.first_name, ' ', e.last_name, ' (', e.email_id, ')') AS name, a.reviewer_id
                FROM employees e LEFT JOIN leave_assignments a ON a.employee_id = e.id
                ORDER BY e.first_name, e.last_name, e.id
                """, (rs, row) -> new EmployeeOption(rs.getLong("id"), rs.getString("name"),
                rs.getObject("reviewer_id", Long.class)));
        var managers = jdbc.query(MANAGERS + " ORDER BY e.first_name, e.last_name, e.id", MANAGER_OPTION);
        return new Assignments(employees, managers);
    }

    record Reviewer(long id, long employeeId) {}

    record Requester(long id, long employeeId) {}

    record StoredPreview(RequestDates dates, int balance, Instant expiresAt, Long requestId) {}
}
