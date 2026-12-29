package com.abhi.employment.service.impl;

import com.abhi.employment.exception.ConflictException;
import com.abhi.employment.dto.DepartmentDto;
import com.abhi.employment.entity.Department;
import com.abhi.employment.exception.ResourceNotFoundException;
import com.abhi.employment.mapper.DepartmentMapper;
import com.abhi.employment.repository.DepartmentRepository;
import com.abhi.employment.repository.EmployeeRepository;
import com.abhi.employment.service.DepartmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DepartmentServiceImpl implements DepartmentService {

    private final DepartmentRepository departmentRepository;
    private final EmployeeRepository employeeRepository;

    @Override
    public DepartmentDto createDepartment(DepartmentDto departmentDto) {
        if (departmentRepository.existsByNameIgnoreCase(departmentDto.getName())) {
            throw new ConflictException("Department already exists with name: " + departmentDto.getName());
        }
        Department department = DepartmentMapper.mapToDepartment(departmentDto);
        Department saved = departmentRepository.save(department);
        return DepartmentMapper.mapToDepartmentDto(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public DepartmentDto getDepartmentById(Long departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department does not exist with the given id: " + departmentId));
        return DepartmentMapper.mapToDepartmentDto(department);
    }

    @Override
    @Transactional(readOnly = true)
    public List<DepartmentDto> getAllDepartments() {
        return departmentRepository.findAll().stream()
                .map(DepartmentMapper::mapToDepartmentDto)
                .collect(Collectors.toList());
    }

    @Override
    public DepartmentDto updateDepartment(Long departmentId, DepartmentDto departmentDto) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department does not exist with the given id: " + departmentId));

        department.setName(departmentDto.getName());
        department.setDescription(departmentDto.getDescription());

        Department updated = departmentRepository.save(department);
        return DepartmentMapper.mapToDepartmentDto(updated);
    }

    @Override
    public void deleteDepartment(Long departmentId) {
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Department does not exist with the given id: " + departmentId));
        if (employeeRepository.existsByDepartmentId(departmentId)) {
            throw new ConflictException(
                    "Department still has employees. Reassign or delete them first.");
        }
        departmentRepository.delete(department);
    }
}
