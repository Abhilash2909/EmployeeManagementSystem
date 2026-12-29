package com.abhi.employment.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class JwtResponseDto {
    private String token;
    @Builder.Default
    private String type = "Bearer";
    private String username;
    private String role;
}
