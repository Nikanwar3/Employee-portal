package com.enterprise.employeeportal.dto.auth;

import com.enterprise.employeeportal.entity.Role;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LoginResponse {

    private String token;
    private String tokenType;
    private Long employeeId;
    private String email;
    private Role role;
}
