package com.abhi.employment.ai.dto;

import com.abhi.employment.dto.EmployeeDto;
import com.abhi.employment.dto.PagedResponseDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Wraps the paged results together with the criteria the AI interpreted,
 * so the UI can show "I understood your query as: ...".
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiSearchResponseDto {

    private String originalQuery;
    private EmployeeSearchCriteriaDto interpretedCriteria;
    private PagedResponseDto<EmployeeDto> results;
}
