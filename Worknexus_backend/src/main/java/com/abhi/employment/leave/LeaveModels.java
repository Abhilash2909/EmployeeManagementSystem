package com.abhi.employment.leave;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class LeaveModels {
    private LeaveModels() {}

    public enum Status { PENDING, APPROVED, REJECTED }

    public enum Decision { APPROVED, REJECTED }

    public record RequestDates(@NotNull LocalDate startDate, @NotNull LocalDate endDate) {}

    public record Review(@NotNull Decision decision) {}

    public record Assignment(@NotNull @Positive Long reviewerId) {}

    public record Request(long id, String employeeName, LocalDate startDate, LocalDate endDate,
                          int days, Status status, Instant decidedAt) {}

    public record Overview(int year, int balance, String reviewerName, List<Request> requests) {}

    public record Balance(int year, int balance) {}

    public record Preview(String id, LocalDate startDate, LocalDate endDate, int days, int balance, Instant expiresAt) {}

    public record EmployeeOption(long id, String name, Long reviewerId) {}

    public record ManagerOption(long id, String name, String username) {}

    public record Assignments(List<EmployeeOption> employees, List<ManagerOption> managers) {}
}
