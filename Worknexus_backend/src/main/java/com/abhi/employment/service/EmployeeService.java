package com.abhi.employment.service;

import com.abhi.employment.dto.EmployeeDto;
import com.abhi.employment.dto.PagedResponseDto;
import com.abhi.employment.enums.EmployeeStatus;

public interface EmployeeService {
    EmployeeDto createEmployee(EmployeeDto employeeDto);

    EmployeeDto getEmployeeById(Long employeeId);

    PagedResponseDto<EmployeeDto> getAllEmployees(
            int pageNo, int pageSize, String sortBy, String sortDir,
            String keyword, Long departmentId, EmployeeStatus status);

    EmployeeDto updateEmployee(Long employeeId, EmployeeDto updatedEmployee);

    void deleteEmployee(Long employeeId);
}
