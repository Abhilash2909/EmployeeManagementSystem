package com.abhi.employment.ai.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

/**
 * The structured filter the LLM extracts from a natural-language query.
 * All fields are optional; {@code null} means "no constraint".
 * {@code status} is kept as a raw String so a slightly-off model response
 * (e.g. "active") does not break JSON deserialization; it is normalized later.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonIgnoreProperties(ignoreUnknown = true)
public class EmployeeSearchCriteriaDto {

    private String keyword;
    private String departmentName;
    private String designation;
    private String status;
    private BigDecimal minSalary;
    private BigDecimal maxSalary;
}
