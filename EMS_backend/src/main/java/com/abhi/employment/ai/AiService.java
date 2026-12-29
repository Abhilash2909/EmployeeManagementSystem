package com.abhi.employment.ai;

import com.abhi.employment.ai.dto.AiInsightsResponseDto;
import com.abhi.employment.ai.dto.AiSearchResponseDto;
import com.abhi.employment.ai.dto.EmployeeSearchCriteriaDto;
import com.abhi.employment.dto.EmployeeDto;
import com.abhi.employment.dto.PagedResponseDto;
import com.abhi.employment.entity.Employee;
import com.abhi.employment.enums.EmployeeStatus;
import com.abhi.employment.mapper.EmployeeMapper;
import com.abhi.employment.repository.EmployeeRepository;
import com.abhi.employment.repository.EmployeeSpecifications;
import com.abhi.employment.security.EmployeeVisibility;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Orchestrates the three AI features by combining database data with the
 * hosted model (via {@link OpenAiClient}):
 *  1. Natural-language employee search
 *  2. HR assistant chat
 *  3. Workforce / attrition insights
 */
@Service
@RequiredArgsConstructor
public class AiService {

    private final OpenAiClient openAiClient;
    private final EmployeeRepository employeeRepository;
    private final EmployeeVisibility employeeVisibility;

    private static final String VALID_STATUSES = "ACTIVE, INACTIVE, ON_LEAVE, TERMINATED";
    private static final BigDecimal MAX_SALARY = new BigDecimal("9999999999.99");

    // ------------------------------------------------------------------
    // 1. Natural-language search
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public AiSearchResponseDto search(String naturalQuery, int pageNo, int pageSize) {
        String system = """
                You convert a recruiter's natural-language request into a JSON search filter
                for an employee database. Respond with ONLY a JSON object, no prose.
                The JSON must use exactly these keys (use null if not mentioned):
                  "keyword": free-text name/email term,
                  "departmentName": a department name (e.g. "Engineering"),
                  "designation": a job title (e.g. "Software Engineer", "Manager"),
                  "status": one of [%s],
                  "minSalary": number,
                  "maxSalary": number.
                Do not invent values that the user did not imply.
                """.formatted(VALID_STATUSES);

        EmployeeSearchCriteriaDto criteria = openAiClient.searchFilters(system, naturalQuery);
        if (criteria == null) {
            throw new AiException("AI returned no search filters.");
        }
        if ((criteria.getMinSalary() != null || criteria.getMaxSalary() != null)
                && !employeeVisibility.canSeePrivateFields()) {
            throw new AccessDeniedException("Filtering by salary is not allowed");
        }

        EmployeeStatus status = parseStatus(criteria.getStatus());
        BigDecimal minSalary = normalizeSalary(criteria.getMinSalary());
        BigDecimal maxSalary = normalizeSalary(criteria.getMaxSalary());
        if (minSalary != null && maxSalary != null && minSalary.compareTo(maxSalary) > 0) {
            throw new AiException("AI returned an invalid salary range.");
        }
        criteria.setMinSalary(minSalary);
        criteria.setMaxSalary(maxSalary);

        Specification<Employee> spec = EmployeeSpecifications.fromCriteria(criteria, status);
        Pageable pageable = PageRequest.of(pageNo, pageSize, Sort.by("id").ascending());
        Page<Employee> page = employeeRepository.findAll(spec, pageable);

        List<EmployeeDto> content = page.getContent().stream()
                .map(EmployeeMapper::mapToEmployeeDto)
                .collect(Collectors.toList());
        employeeVisibility.hidePrivateFields(content);

        PagedResponseDto<EmployeeDto> results = PagedResponseDto.<EmployeeDto>builder()
                .content(content)
                .pageNo(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .last(page.isLast())
                .build();

        // Reflect the normalized status back to the client.
        criteria.setStatus(status != null ? status.name() : null);

        return AiSearchResponseDto.builder()
                .originalQuery(naturalQuery)
                .interpretedCriteria(criteria)
                .results(results)
                .build();
    }

    // ------------------------------------------------------------------
    // 2. HR assistant chat
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public String assistantContext() {
        return statsToReadableString(computeStatistics());
    }

    // ------------------------------------------------------------------
    // 3. Workforce / attrition insights
    // ------------------------------------------------------------------

    @Transactional(readOnly = true)
    public AiInsightsResponseDto insights() {
        Map<String, Object> stats = computeStatistics();
        String system = """
                You are a workforce analytics assistant. Based ONLY on the aggregate statistics provided,
                write a short report (use markdown headings and bullet points) covering:
                  1. A one-paragraph summary of the workforce.
                  2. Potential attrition / retention risks you can infer (e.g. high counts of
                     ON_LEAVE or TERMINATED, departments with very few active staff).
                  3. 2-4 concrete, actionable recommendations.
                Do not invent data beyond what is given.
                """;

        String prompt = "Statistics:\n" + statsToReadableString(stats);
        String narrative = openAiClient.chat(system, prompt);

        return AiInsightsResponseDto.builder()
                .insights(narrative)
                .statistics(stats)
                .build();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private static EmployeeStatus parseStatus(String raw) {
        if (raw == null) {
            return null;
        }
        try {
            return EmployeeStatus.valueOf(raw.strip().toUpperCase(Locale.ROOT).replace(' ', '_'));
        } catch (IllegalArgumentException e) {
            throw new AiException("AI returned an invalid employee status.");
        }
    }

    private static BigDecimal normalizeSalary(BigDecimal value) {
        if (value == null) {
            return null;
        }
        if (value.signum() < 0 || value.compareTo(MAX_SALARY) > 0) {
            throw new AiException("AI returned an invalid salary range.");
        }
        BigDecimal amount = value.stripTrailingZeros();
        if (amount.scale() > 2) {
            throw new AiException("AI returned an invalid salary range.");
        }
        return amount.scale() < 0 ? amount.setScale(0) : amount;
    }

    private Map<String, Object> computeStatistics() {
        List<Employee> all = employeeRepository.findAll();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("totalEmployees", all.size());

        Map<String, Long> byStatus = all.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getStatus() != null ? e.getStatus().name() : "UNKNOWN",
                        Collectors.counting()));
        stats.put("countByStatus", byStatus);

        Map<String, Long> byDepartment = all.stream()
                .collect(Collectors.groupingBy(
                        e -> e.getDepartment() != null ? e.getDepartment().getName() : "Unassigned",
                        Collectors.counting()));
        stats.put("countByDepartment", byDepartment);

        List<BigDecimal> salaries = all.stream()
                .map(Employee::getSalary)
                .filter(s -> s != null)
                .collect(Collectors.toList());
        if (!salaries.isEmpty()) {
            BigDecimal sum = salaries.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal avg = sum.divide(BigDecimal.valueOf(salaries.size()), 2, RoundingMode.HALF_UP);
            stats.put("averageSalary", avg);
            stats.put("minSalary", salaries.stream().min(BigDecimal::compareTo).orElse(null));
            stats.put("maxSalary", salaries.stream().max(BigDecimal::compareTo).orElse(null));
        }

        // Tenure buckets based on joiningDate.
        Map<String, Integer> tenureBuckets = new LinkedHashMap<>();
        tenureBuckets.put("lessThan1Year", 0);
        tenureBuckets.put("1to3Years", 0);
        tenureBuckets.put("moreThan3Years", 0);
        LocalDate today = LocalDate.now();
        for (Employee e : all) {
            if (e.getJoiningDate() == null) {
                continue;
            }
            long months = ChronoUnit.MONTHS.between(e.getJoiningDate(), today);
            if (months < 12) {
                tenureBuckets.merge("lessThan1Year", 1, Integer::sum);
            } else if (months <= 36) {
                tenureBuckets.merge("1to3Years", 1, Integer::sum);
            } else {
                tenureBuckets.merge("moreThan3Years", 1, Integer::sum);
            }
        }
        stats.put("tenureDistribution", tenureBuckets);

        return stats;
    }

    private String statsToReadableString(Map<String, Object> stats) {
        List<String> lines = new ArrayList<>();
        // Allowlist only counts. Never include salary aggregates or employee records.
        for (String key : List.of("totalEmployees", "countByStatus", "countByDepartment", "tenureDistribution")) {
            lines.add("- " + key + ": " + stats.get(key));
        }
        return String.join("\n", lines);
    }
}
