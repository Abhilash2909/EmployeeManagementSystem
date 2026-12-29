package com.abhi.employment.service.impl;

import com.abhi.employment.exception.ConflictException;
import com.abhi.employment.dto.EmployeeDto;
import com.abhi.employment.dto.PagedResponseDto;
import com.abhi.employment.entity.Department;
import com.abhi.employment.entity.Employee;
import com.abhi.employment.enums.EmployeeStatus;
import com.abhi.employment.exception.ResourceNotFoundException;
import com.abhi.employment.mapper.EmployeeMapper;
import com.abhi.employment.repository.DepartmentRepository;
import com.abhi.employment.repository.EmployeeRepository;
import com.abhi.employment.repository.UserRepository;
import com.abhi.employment.security.EmployeeVisibility;
import com.abhi.employment.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final EmployeeVisibility employeeVisibility;

    @Override
    public EmployeeDto createEmployee(EmployeeDto employeeDto) {
        if (employeeRepository.existsByEmail(employeeDto.getEmail())) {
            throw new ConflictException(
                    "Employee already exists with email: " + employeeDto.getEmail());
        }
        Employee employee = EmployeeMapper.mapToEmployee(employeeDto);
        if (employeeDto.getDepartmentId() != null) {
            employee.setDepartment(resolveDepartment(employeeDto.getDepartmentId()));
        }
        Employee savedEmployee = employeeRepository.save(employee);
        return EmployeeMapper.mapToEmployeeDto(savedEmployee);
    }

    @Override
    @Transactional(readOnly = true)
    public EmployeeDto getEmployeeById(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee does not exist with the given id: " + employeeId));
        EmployeeDto employeeDto = EmployeeMapper.mapToEmployeeDto(employee);
        employeeVisibility.hidePrivateFields(List.of(employeeDto));
        return employeeDto;
    }

    @Override
    @Transactional(readOnly = true)
    public PagedResponseDto<EmployeeDto> getAllEmployees(
            int pageNo, int pageSize, String sortBy, String sortDir,
            String keyword, Long departmentId, EmployeeStatus status) {

        if (pageNo < 0 || pageSize < 1 || pageSize > 100 || (long) pageNo * pageSize > Integer.MAX_VALUE
                || !("asc".equalsIgnoreCase(sortDir) || "desc".equalsIgnoreCase(sortDir))) {
            throw new IllegalArgumentException("Invalid pagination or sort direction");
        }
        employeeVisibility.requireSortAccess(sortBy);
        Sort sort = sortDir.equalsIgnoreCase(Sort.Direction.DESC.name())
                ? Sort.by(sortBy).descending()
                : Sort.by(sortBy).ascending();
        Pageable pageable = PageRequest.of(pageNo, pageSize, sort);

        String normalizedKeyword = (keyword != null && !keyword.isBlank()) ? keyword : null;
        Page<Employee> employeePage =
                employeeRepository.searchEmployees(normalizedKeyword, departmentId, status, pageable);

        List<EmployeeDto> content = employeePage.getContent().stream()
                .map(EmployeeMapper::mapToEmployeeDto)
                .collect(Collectors.toList());
        employeeVisibility.hidePrivateFields(content);

        return PagedResponseDto.<EmployeeDto>builder()
                .content(content)
                .pageNo(employeePage.getNumber())
                .pageSize(employeePage.getSize())
                .totalElements(employeePage.getTotalElements())
                .totalPages(employeePage.getTotalPages())
                .last(employeePage.isLast())
                .build();
    }

    @Override
    public EmployeeDto updateEmployee(Long employeeId, EmployeeDto updatedEmployee) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee does not exist with the given id: " + employeeId));

        if (!employee.getEmail().equalsIgnoreCase(updatedEmployee.getEmail())
                && employeeRepository.existsByEmail(updatedEmployee.getEmail())) {
            throw new ConflictException(
                    "Email already in use: " + updatedEmployee.getEmail());
        }

        employee.setFirstName(updatedEmployee.getFirstName());
        employee.setLastName(updatedEmployee.getLastName());
        employee.setEmail(updatedEmployee.getEmail());
        employee.setPhone(updatedEmployee.getPhone());
        employee.setDesignation(updatedEmployee.getDesignation());
        employee.setSalary(updatedEmployee.getSalary());
        if (updatedEmployee.getStatus() != null) {
            employee.setStatus(updatedEmployee.getStatus());
        }
        employee.setJoiningDate(updatedEmployee.getJoiningDate());
        if (updatedEmployee.getDepartmentId() != null) {
            employee.setDepartment(resolveDepartment(updatedEmployee.getDepartmentId()));
        } else if (updatedEmployee.isClearDepartment()) {
            employee.setDepartment(null);
        }

        Employee updatedEmployeeObj = employeeRepository.save(employee);
        return EmployeeMapper.mapToEmployeeDto(updatedEmployeeObj);
    }

    @Override
    @Transactional
    public void deleteEmployee(Long employeeId) {
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Employee does not exist with the given id: " + employeeId));
        userRepository.findByEmployeeId(employeeId).ifPresent(account -> {
            account.setEmployee(null);
            account.setEnabled(false);
            userRepository.save(account);
        });
        employeeRepository.delete(employee);
    }

    private Department resolveDepartment(Long departmentId) {
        return departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department does not exist with the given id: " + departmentId));
    }
}
