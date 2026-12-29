package com.abhi.employment.ai.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.Map;

/**
 * AI-generated workforce insights plus the raw aggregate statistics the
 * narrative was based on (so the UI can render charts/numbers alongside text).
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AiInsightsResponseDto {

    private String insights;
    private Map<String, Object> statistics;
}
