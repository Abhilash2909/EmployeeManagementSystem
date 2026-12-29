package com.abhi.employment.leave;

import com.abhi.employment.exception.ConflictException;
import com.abhi.employment.exception.InvalidRequestException;
import com.abhi.employment.exception.ResourceNotFoundException;
import com.abhi.employment.leave.LeaveStore.Requester;
import com.abhi.employment.leave.LeaveStore.Reviewer;
import com.abhi.employment.leave.LeaveStore.StoredPreview;
import com.abhi.employment.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import static com.abhi.employment.leave.LeaveModels.*;

@Service
@RequiredArgsConstructor
public class LeaveService {
    public static final int ANNUAL_DAYS = 20;
    private static final Duration PREVIEW_LIFETIME = Duration.ofMinutes(10);

    private final LeaveStore store;
    private final UserRepository users;

    @Transactional(readOnly = true)
    public Overview overview(String username, Integer year) {
        long employeeId = linkedEmployeeId(username);
        int selectedYear = leaveYear(year);
        return new Overview(selectedYear, remainingDays(employeeId, selectedYear),
                store.activeReviewer(employeeId).map(ManagerOption::name).orElse(null),
                store.ownRequests(employeeId, selectedYear));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Request submit(String username, RequestDates dates) {
        int days = workingDays(dates);
        long employeeId = linkedEmployeeId(username);
        lockEmployee(employeeId);
        validateSubmission(employeeId, dates, days);
        return saveRequest(employeeId, dates, days);
    }

    @Transactional(readOnly = true)
    public Balance balance(String username, Integer year) {
        Requester requester = requester(username);
        int selectedYear = leaveYear(year);
        return new Balance(selectedYear, remainingDays(requester.employeeId(), selectedYear));
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Preview preview(String username, RequestDates dates) {
        Requester requester = requester(username);
        int days = workingDays(dates);
        lockEmployee(requester.employeeId());
        requireCurrentRequester(username, requester);
        int balance = validateSubmission(requester.employeeId(), dates, days);
        UUID id = UUID.randomUUID();
        Instant now = Instant.now();
        Instant expiresAt = now.plus(PREVIEW_LIFETIME);
        store.createPreview(id, requester, dates, balance, now, expiresAt);
        return new Preview(id.toString(), dates.startDate(), dates.endDate(), days, balance, expiresAt);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Request confirm(String username, UUID previewId) {
        Requester requester = requester(username);
        // Scope the lookup before taking the employee lock used by manual submissions and approvals.
        storedPreview(previewId, requester);
        lockEmployee(requester.employeeId());
        requireCurrentRequester(username, requester);
        StoredPreview preview = storedPreview(previewId, requester);
        if (preview.requestId() != null) {
            return store.request(preview.requestId());
        }
        if (!Instant.now().isBefore(preview.expiresAt())) {
            throw new ConflictException("This leave preview expired. Ask for a new preview.");
        }
        RequestDates dates = preview.dates();
        int days = workingDays(dates);
        if (remainingDays(requester.employeeId(), dates.startDate().getYear()) != preview.balance()) {
            throw new ConflictException("Your leave balance changed. Ask for a new preview.");
        }
        validateSubmission(requester.employeeId(), dates, days);
        Request request = saveRequest(requester.employeeId(), dates, days);
        store.markConfirmed(previewId, requester, request.id());
        return request;
    }

    private Request saveRequest(long employeeId, RequestDates dates, int days) {
        return store.request(store.submit(employeeId, dates.startDate(), dates.endDate(), days));
    }

    private int validateSubmission(long employeeId, RequestDates dates, int days) {
        if (store.activeReviewer(employeeId).isEmpty()) {
            throw new ConflictException("Ask an administrator to assign a leave reviewer before submitting.");
        }
        if (store.overlaps(employeeId, dates.startDate(), dates.endDate())) {
            throw new ConflictException("These dates overlap a pending or approved leave request.");
        }
        return requireBalance(employeeId, dates.startDate().getYear(), days);
    }

    private StoredPreview storedPreview(UUID id, Requester requester) {
        return store.preview(id, requester)
                .orElseThrow(() -> new ResourceNotFoundException("Leave preview not found."));
    }

    private Requester requester(String username) {
        return store.requesterAccount(username).orElseThrow(
                () -> new AccessDeniedException("Your account must be active and linked to an employee record."));
    }

    private void requireCurrentRequester(String username, Requester requester) {
        if (!requester.equals(requester(username))) {
            throw new AccessDeniedException("The employee linked to your account changed.");
        }
    }

    @Transactional(readOnly = true)
    public List<Request> reviews(String username) {
        return store.reviews(reviewer(username).id());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public Request decide(String username, long requestId, Decision decision) {
        Reviewer reviewer = reviewer(username);
        long employeeId = store.employeeForReview(requestId, reviewer.id())
                .orElseThrow(() -> new ResourceNotFoundException("Leave request not found."));
        if (employeeId == reviewer.employeeId() || !store.lockEmployee(employeeId) ||
                store.assignedReviewer(employeeId).filter(id -> id == reviewer.id()).isEmpty()) {
            throw new ResourceNotFoundException("Leave request not found.");
        }

        Request request = store.request(requestId);
        if (request.status() == Status.valueOf(decision.name())) {
            return request;
        }
        if (request.status() != Status.PENDING) {
            throw new ConflictException("This request already has a different decision.");
        }
        if (decision == Decision.APPROVED) {
            int year = request.startDate().getYear();
            int remaining = requireBalance(employeeId, year, request.days());
            store.saveBalance(employeeId, year, remaining - request.days());
        }
        store.recordDecision(requestId, reviewer.id(), decision);
        return store.request(requestId);
    }

    @Transactional(readOnly = true)
    public Assignments assignments() {
        return store.assignments();
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void assign(long employeeId, long reviewerId) {
        lockEmployee(employeeId);
        if (!store.eligibleReviewer(reviewerId, employeeId)) {
            throw new InvalidRequestException("Select an active, linked manager other than the employee.");
        }
        store.assign(employeeId, reviewerId);
    }

    private void lockEmployee(long employeeId) {
        // Submissions, assignments and decisions serialize on the employee row.
        if (!store.lockEmployee(employeeId)) {
            throw new ResourceNotFoundException("Employee not found.");
        }
    }

    private long linkedEmployeeId(String username) {
        return users.findEmployeeIdByUsername(username)
                .orElseThrow(() -> new AccessDeniedException("Your account must be linked to an employee record."));
    }

    private Reviewer reviewer(String username) {
        return store.reviewerAccount(username)
                .orElseThrow(() -> new AccessDeniedException("Your account must be linked to an employee record as an active manager."));
    }

    private int remainingDays(long employeeId, int year) {
        return store.balance(employeeId, year).orElse(ANNUAL_DAYS);
    }

    private static int leaveYear(Integer year) {
        int selectedYear = year == null ? LocalDate.now().getYear() : year;
        if (selectedYear < 1000 || selectedYear > 9999) {
            throw new InvalidRequestException("Enter a four-digit leave year.");
        }
        return selectedYear;
    }

    private int requireBalance(long employeeId, int year, int days) {
        int remaining = remainingDays(employeeId, year);
        if (days > remaining) {
            throw new ConflictException("There are only " + remaining + " leave days available in " + year + ".");
        }
        return remaining;
    }

    private static int workingDays(RequestDates dates) {
        LocalDate start = dates.startDate();
        LocalDate end = dates.endDate();
        if (start == null || end == null || end.isBefore(start) || start.isBefore(LocalDate.now()) || start.getYear() > 9999) {
            throw new InvalidRequestException("Choose a start date today or later and an end date on or after it.");
        }
        if (start.getYear() != end.getYear()) {
            throw new InvalidRequestException("A leave request must stay within one calendar year.");
        }
        int days = (int) start.datesUntil(end.plusDays(1))
                .filter(date -> date.getDayOfWeek() != DayOfWeek.SATURDAY && date.getDayOfWeek() != DayOfWeek.SUNDAY)
                .count();
        if (days == 0) {
            throw new InvalidRequestException("Choose a date range with at least one working day.");
        }
        return days;
    }
}
