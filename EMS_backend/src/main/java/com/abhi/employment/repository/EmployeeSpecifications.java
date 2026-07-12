package com.abhi.employment.repository;

import com.abhi.employment.ai.dto.EmployeeSearchCriteriaDto;
import com.abhi.employment.entity.Employee;
import com.abhi.employment.enums.EmployeeStatus;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

/**
 * Builds dynamic {@link Specification}s for Employee queries. This is the
 * Specification design pattern: each optional filter contributes a predicate,
 * and they are AND-ed together. Used by the AI natural-language search, which
 * needs flexible combinations of filters (including salary ranges) that a
 * single static @Query cannot express cleanly.
 */
public final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    public static Specification<Employee> fromCriteria(EmployeeSearchCriteriaDto criteria,
                                                       EmployeeStatus status) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (hasText(criteria.getKeyword())) {
                String like = "%" + criteria.getKeyword().toLowerCase() + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("firstName")), like),
                        cb.like(cb.lower(root.get("lastName")), like),
                        cb.like(cb.lower(root.get("email")), like)
                ));
            }

            if (hasText(criteria.getDesignation())) {
                predicates.add(cb.like(
                        cb.lower(root.get("designation")),
                        "%" + criteria.getDesignation().toLowerCase() + "%"));
            }

            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }

            if (hasText(criteria.getDepartmentName())) {
                predicates.add(cb.like(
                        cb.lower(root.join("department", JoinType.LEFT).get("name")),
                        "%" + criteria.getDepartmentName().toLowerCase() + "%"));
            }

            if (criteria.getMinSalary() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("salary"), criteria.getMinSalary()));
            }

            if (criteria.getMaxSalary() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("salary"), criteria.getMaxSalary()));
            }

            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
