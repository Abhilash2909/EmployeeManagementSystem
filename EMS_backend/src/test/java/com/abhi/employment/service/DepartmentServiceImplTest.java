package com.abhi.employment.service;

import com.abhi.employment.dto.DepartmentDto;
import com.abhi.employment.entity.Department;
import com.abhi.employment.exception.ResourceNotFoundException;
import com.abhi.employment.repository.DepartmentRepository;
import com.abhi.employment.repository.EmployeeRepository;
import com.abhi.employment.service.impl.DepartmentServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DepartmentServiceImplTest {

    @Mock
    private DepartmentRepository departmentRepository;

    @Mock
    private EmployeeRepository employeeRepository;

    @InjectMocks
    private DepartmentServiceImpl departmentService;

    private Department department;
    private DepartmentDto departmentDto;

    @BeforeEach
    void setUp() {
        department = Department.builder()
                .id(1L)
                .name("Engineering")
                .description("Software team")
                .build();

        departmentDto = DepartmentDto.builder()
                .name("Engineering")
                .description("Software team")
                .build();
    }

    @Test
    void createDepartment_shouldSaveWhenNameUnique() {
        when(departmentRepository.existsByNameIgnoreCase("Engineering")).thenReturn(false);
        when(departmentRepository.save(any(Department.class))).thenReturn(department);

        DepartmentDto result = departmentService.createDepartment(departmentDto);

        assertThat(result.getName()).isEqualTo("Engineering");
        verify(departmentRepository).save(any(Department.class));
    }

    @Test
    void createDepartment_shouldThrowWhenNameExists() {
        when(departmentRepository.existsByNameIgnoreCase(anyString())).thenReturn(true);

        assertThatThrownBy(() -> departmentService.createDepartment(departmentDto))
                .isInstanceOf(IllegalArgumentException.class);

        verify(departmentRepository, never()).save(any());
    }

    @Test
    void getDepartmentById_shouldThrowWhenNotFound() {
        when(departmentRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> departmentService.getDepartmentById(99L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void deleteDepartment_shouldDeleteWhenExists() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));

        departmentService.deleteDepartment(1L);

        verify(departmentRepository).delete(department);
    }

    @Test
    void deleteDepartment_shouldThrowWhenEmployeesAssigned() {
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(department));
        when(employeeRepository.existsByDepartmentId(1L)).thenReturn(true);

        assertThatThrownBy(() -> departmentService.deleteDepartment(1L))
                .isInstanceOf(IllegalArgumentException.class);

        verify(departmentRepository, never()).delete(any());
    }
}
