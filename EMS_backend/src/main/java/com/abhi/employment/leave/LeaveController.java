package com.abhi.employment.leave;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

import static com.abhi.employment.leave.LeaveModels.*;

@RestController
@RequestMapping("/api/leave")
@RequiredArgsConstructor
public class LeaveController {
    private final LeaveService leave;

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public Overview overview(Principal user, @RequestParam(required = false) Integer year) {
        return leave.overview(user.getName(), year);
    }

    @PostMapping("/requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('EMPLOYEE', 'MANAGER')")
    public Request submit(Principal user, @Valid @RequestBody RequestDates dates) {
        return leave.submit(user.getName(), dates);
    }

    @GetMapping("/reviews")
    @PreAuthorize("hasRole('MANAGER')")
    public List<Request> reviews(Principal user) {
        return leave.reviews(user.getName());
    }

    @PutMapping("/reviews/{id}")
    @PreAuthorize("hasRole('MANAGER')")
    public Request decide(Principal user, @PathVariable long id, @Valid @RequestBody Review review) {
        return leave.decide(user.getName(), id, review.decision());
    }

    @GetMapping("/assignments")
    @PreAuthorize("hasRole('ADMIN')")
    public Assignments assignments() {
        return leave.assignments();
    }

    @PutMapping("/assignments/{employeeId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('ADMIN')")
    public void assign(@PathVariable long employeeId, @Valid @RequestBody Assignment assignment) {
        leave.assign(employeeId, assignment.reviewerId());
    }
}
