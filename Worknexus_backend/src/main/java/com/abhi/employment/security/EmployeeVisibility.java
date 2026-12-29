package com.abhi.employment.security;

import com.abhi.employment.dto.EmployeeDto;
import com.abhi.employment.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Set;

/**
 * Salary and phone are visible to admins, managers and the employee they belong to.
 */
@Component
@RequiredArgsConstructor
public class EmployeeVisibility {

    // Sorting or filtering on a hidden field would reveal it indirectly
    private static final Set<String> PUBLIC_SORT_FIELDS = Set.of(
            "id", "firstName", "lastName", "email", "designation", "status",
            "joiningDate", "createdAt", "updatedAt");

    private final UserRepository userRepository;

    public boolean canSeePrivateFields() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        return authentication != null && authentication.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN") || a.getAuthority().equals("ROLE_MANAGER"));
    }

    public void requireSortAccess(String sortBy) {
        if (!canSeePrivateFields() && !PUBLIC_SORT_FIELDS.contains(sortBy)) {
            throw new AccessDeniedException("Sorting by this field is not allowed");
        }
    }

    public void hidePrivateFields(List<EmployeeDto> employees) {
        if (canSeePrivateFields()) {
            return;
        }
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        Long ownId = authentication == null ? null
                : userRepository.findEmployeeIdByUsername(authentication.getName()).orElse(null);
        employees.stream()
                .filter(employee -> !employee.getId().equals(ownId))
                .forEach(employee -> {
                    employee.setSalary(null);
                    employee.setPhone(null);
                });
    }
}
