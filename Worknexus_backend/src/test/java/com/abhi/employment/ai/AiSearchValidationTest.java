package com.abhi.employment.ai;

import com.abhi.employment.ai.dto.EmployeeSearchCriteriaDto;
import com.abhi.employment.entity.Employee;
import com.abhi.employment.repository.EmployeeRepository;
import com.abhi.employment.security.EmployeeVisibility;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentMatchers;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.AccessDeniedException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class AiSearchValidationTest {
    private final OpenAiClient client = mock(OpenAiClient.class);
    private final EmployeeRepository employees = mock(EmployeeRepository.class);
    private final EmployeeVisibility visibility = mock(EmployeeVisibility.class);
    private final AiService ai = new AiService(client, employees, visibility);

    @ParameterizedTest
    @ValueSource(strings = {"retired", "", " "})
    void rejectsUnknownStatusBeforeQuerying(String status) {
        when(client.searchFilters(anyString(), anyString()))
                .thenReturn(EmployeeSearchCriteriaDto.builder().status(status).build());

        assertThatThrownBy(() -> ai.search("Find staff", 0, 10))
                .isInstanceOf(AiException.class)
                .hasMessage("AI returned an invalid employee status.");
        verifyNoInteractions(employees);
    }

    @ParameterizedTest
    @ValueSource(strings = {"-1", "10000000000", "1.001", "1e-1000000"})
    void rejectsSalaryOutsideDatabasePrecision(String invalidAmount) {
        when(visibility.canSeePrivateFields()).thenReturn(true);
        when(client.searchFilters(anyString(), anyString()))
                .thenReturn(EmployeeSearchCriteriaDto.builder().maxSalary(new BigDecimal(invalidAmount)).build());

        assertThatThrownBy(() -> ai.search("Find staff", 0, 10))
                .isInstanceOf(AiException.class)
                .hasMessage("AI returned an invalid salary range.");
        verifyNoInteractions(employees);
    }

    @Test
    void rejectsInvertedSalaryRangeBeforeQuerying() {
        when(visibility.canSeePrivateFields()).thenReturn(true);
        when(client.searchFilters(anyString(), anyString()))
                .thenReturn(EmployeeSearchCriteriaDto.builder()
                        .minSalary(new BigDecimal("90000"))
                        .maxSalary(new BigDecimal("80000"))
                        .build());

        assertThatThrownBy(() -> ai.search("Find staff", 0, 10))
                .isInstanceOf(AiException.class)
                .hasMessage("AI returned an invalid salary range.");
        verifyNoInteractions(employees);
    }

    @Test
    void preservesAuthorizationForValidSalaryFilters() {
        when(client.searchFilters(anyString(), anyString()))
                .thenReturn(EmployeeSearchCriteriaDto.builder().minSalary(new BigDecimal("80000")).build());

        assertThatThrownBy(() -> ai.search("Find staff", 0, 10)).isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(employees);
    }

    @Test
    void rejectsMissingFiltersBeforeQuerying() {
        assertThatThrownBy(() -> ai.search("Find staff", 0, 10))
                .isInstanceOf(AiException.class)
                .hasMessage("AI returned no search filters.");
        verifyNoInteractions(employees);
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = "on leave")
    void acceptsValidFiltersAndNormalizesStatus(String status) {
        when(visibility.canSeePrivateFields()).thenReturn(true);
        when(client.searchFilters(anyString(), anyString()))
                .thenReturn(EmployeeSearchCriteriaDto.builder()
                        .status(status)
                        .minSalary(new BigDecimal("80000.10"))
                        .maxSalary(new BigDecimal("80000.1"))
                        .build());
        when(employees.findAll(ArgumentMatchers.<Specification<Employee>>any(), any(Pageable.class)))
                .thenReturn(Page.empty());

        var result = ai.search("Find staff", 0, 10).getInterpretedCriteria();

        assertThat(result.getStatus()).isEqualTo(status == null ? null : "ON_LEAVE");
        assertThat(result.getMinSalary()).isEqualByComparingTo("80000.10");
    }
}
