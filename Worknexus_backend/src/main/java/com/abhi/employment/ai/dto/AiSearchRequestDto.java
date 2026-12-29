package com.abhi.employment.ai.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AiSearchRequestDto {

    @NotBlank(message = "Query is required")
    @Size(max = 1000)
    private String query;

    @Min(0)
    private Integer pageNo = 0;

    @Min(1)
    @Max(100)
    private Integer pageSize = 10;
}
