package com.abhi.employment.ai.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiSearchRequestDto {

    @NotBlank(message = "Query is required")
    private String query;

    private Integer pageNo = 0;

    private Integer pageSize = 10;
}
