package com.abhi.employment.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiSearchRequestDto {

    @NotBlank(message = "Query is required")
    @Size(max = 1000)
    private String query;

    private Integer pageNo = 0;

    private Integer pageSize = 10;
}
