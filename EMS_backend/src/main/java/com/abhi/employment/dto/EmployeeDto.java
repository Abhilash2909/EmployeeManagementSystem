package com.abhi.employment.dto;

import com.abhi.employment.enums.EmployeeStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class EmployeeDto {

    private Long id;

    @NotBlank(message = "First name is required")
    @Size(max = 50, message = "First name cannot exceed 50 characters")
    private String firstName;

    @NotBlank(message = "Last name is required")
    @Size(max = 50, message = "Last name cannot exceed 50 characters")
    private String lastName;

    @NotBlank(message = "Email is required")
    @Email(message = "Email must be valid")
    private String email;

    @Pattern(regexp = "^[+]?[0-9]{7,15}$", message = "Phone number must be valid")
    private String phone;

    @Size(max = 100, message = "Designation cannot exceed 100 characters")
    private String designation;

    @DecimalMin(value = "0.0", inclusive = false, message = "Salary must be positive")
    private BigDecimal salary;

    private EmployeeStatus status;

    private LocalDate joiningDate;

    private Long departmentId;

    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private boolean clearDepartment;

    private String departmentName;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}

