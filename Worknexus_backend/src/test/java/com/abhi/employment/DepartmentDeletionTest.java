package com.abhi.employment;

import com.abhi.employment.entity.Department;
import com.abhi.employment.entity.Employee;
import com.abhi.employment.enums.EmployeeStatus;
import com.abhi.employment.repository.DepartmentRepository;
import com.abhi.employment.repository.EmployeeRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {"worknexus.bootstrap.admin-password=", "openai.api-key="})
@AutoConfigureMockMvc
@Transactional
@WithMockUser(roles = "ADMIN")
class DepartmentDeletionTest {
    @Autowired MockMvc mvc;
    @Autowired DepartmentRepository departments;
    @Autowired EmployeeRepository employees;
    @Autowired EntityManager entityManager;

    @Test
    void departmentWithEmployeesCannotBeDeleted() throws Exception {
        Department department = departments.save(Department.builder().name("Payroll").build());
        Employee employee = employees.save(Employee.builder()
                .firstName("Asha").lastName("Rao").email("asha@example.org")
                .status(EmployeeStatus.ACTIVE).department(department).build());
        entityManager.flush();
        entityManager.clear();

        mvc.perform(delete("/api/departments/" + department.getId())).andExpect(status().isConflict());

        entityManager.flush();
        entityManager.clear();
        assertThat(employees.findById(employee.getId())).isPresent();
        assertThat(departments.findById(department.getId())).isPresent();
    }

    @Test
    void emptyDepartmentCanBeDeleted() throws Exception {
        Department department = departments.save(Department.builder().name("Archive").build());
        entityManager.flush();
        entityManager.clear();

        mvc.perform(delete("/api/departments/" + department.getId())).andExpect(status().isOk());

        assertThat(departments.findById(department.getId())).isEmpty();
    }
}
