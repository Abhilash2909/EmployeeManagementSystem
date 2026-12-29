package com.abhi.employment.ai.dto;

import com.abhi.employment.leave.LeaveModels.Preview;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AiChatResponseDto {
    private String reply;
    private Citation citation;
    private Preview preview;

    public record Citation(String title, String url) {}
}
