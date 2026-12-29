package com.abhi.employment.dto;

import com.abhi.employment.enums.Role;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AccountDto {

    private Long id;

    private String username;

    private String email;

    private Role role;

    private boolean pending;
}
