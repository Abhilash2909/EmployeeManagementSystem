package com.abhi.employment.service;

import com.abhi.employment.dto.EmployeeDto;
import com.abhi.employment.dto.PagedResponseDto;
import com.abhi.employment.entity.Department;
import com.abhi.employment.entity.Employee;
import com.abhi.employment.enums.EmployeeStatus;
import com.abhi.employment.exception.ResourceNotFoundException;
import com.abhi.employment.repository.DepartmentRepository;
import com.abhi.employment.repository.EmployeeRepository;
import com.abhi.employment.repository.UserRepository;
import com.abhi.employment.security.EmployeeVisibility;
import com.abhi.employment.service.impl.EmployeeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceImplTest {

    @Mock
    private EmployeeRepository employeeRepository;

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EmployeeVisibility employeeVisibility;

    @InjectMocks
    private EmployeeServiceImpl employeeService;

    private Employee employee;
    private EmployeeDto employeeDto;

    @BeforeEach
    void setUp() {
        employee = Employee.builder()
                .id(1L)
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .status(EmployeeStatus.ACTIVE)
                .build();

        employeeDto = EmployeeDto.builder()
                .firstName("John")
                .lastName("Doe")
                .email("john.doe@example.com")
                .build();
    }

    @Test
    void updateEmployee_preservesDepartmentUnlessExplicitlyCleared() {
        employee.setDepartment(Department.builder().id(7L).name("Engineering").build());
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));
        when(employeeRepository.save(employee)).thenReturn(employee);

        assertThat(employeeService.updateEmployee(1L, employeeDto).getDepartmentId()).isEqualTo(7L);
        employeeDto.setClearDepartment(true);
        assertThat(employeeService.updateEmployee(1L, employeeDto).getDepartmentId()).isNull();
    }

    @Test
    void createEmployee_shouldSaveAndReturnDto() {
        when(employeeRepository.existsByEmail(employeeDto.getEmail())).thenReturn(false);
        when(employeeRepository.save(any(Employee.class))).thenReturn(employee);

        EmployeeDto result = employeeService.createEmployee(employeeDto);

        assertThat(result).isNotNull();
        assertThat(result.getEmail()).isEqualTo("john.doe@example.com");
        verify(employeeRepository).save(any(Employee.class));
    }

    @Test
    void createEmployee_shouldThrowWhenEmailExists() {
        when(employeeRepository.existsByEmail(employeeDto.getEmail())).thenReturn(true);

        assertThatThrownBy(() -> employeeService.createEmployee(employeeDto))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("already exists");

        verify(employeeRepository, never()).save(any());
    }

    @Test
    void createEmployee_shouldResolveDepartmentWhenProvided() {
        employeeDto.setDepartmentId(5L);
        Department dept = Department.builder().id(5L).name("Engineering").build();

        when(employeeRepository.existsByEmail(anyString())).thenReturn(false);
        when(departmentRepository.findById(5L)).thenReturn(Optional.of(dept));
        when(employeeRepository.save(any(Employee.class))).thenAnswer(inv -> inv.getArgument(0));

        EmployeeDto result = employeeService.createEmployee(employeeDto);

        assertThat(result.getDepartmentName()).isEqualTo("Engineering");
        verify(departmentRepository).findById(5L);
    }

    @Test
    void getEmployeeById_shouldReturnDto() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        EmployeeDto result = employeeService.getEmployeeById(1L);

        assertThat(result.getId()).isEqualTo(1L);
    }

    @Test
    void getEmployeeById_shouldThrowWhenNotFound() {
        when(employeeRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.getEmployeeById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void getAllEmployees_shouldReturnPagedResponse() {
        Page<Employee> page = new PageImpl<>(List.of(employee));
        when(employeeRepository.searchEmployees(isNull(), isNull(), isNull(), any(Pageable.class)))
                .thenReturn(page);

        PagedResponseDto<EmployeeDto> result =
                employeeService.getAllEmployees(0, 10, "id", "asc", null, null, null);

        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        assertThat(result.isLast()).isTrue();
    }

    @Test
    void updateEmployee_shouldThrowWhenNotFound() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.updateEmployee(1L, employeeDto))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteEmployee_shouldDeleteWhenExists() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.of(employee));

        employeeService.deleteEmployee(1L);

        verify(employeeRepository).delete(employee);
    }

    @Test
    void deleteEmployee_shouldThrowWhenNotFound() {
        when(employeeRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> employeeService.deleteEmployee(1L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
