package com.enterprise.employeeportal.service;

import com.enterprise.employeeportal.dto.auth.LoginRequest;
import com.enterprise.employeeportal.dto.auth.LoginResponse;
import com.enterprise.employeeportal.entity.Employee;
import com.enterprise.employeeportal.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final AuthenticationManager authenticationManager;
    private final EmployeeService employeeService;
    private final JwtService jwtService;

    public LoginResponse login(LoginRequest request) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.getEmail(), request.getPassword()));

        Employee employee = employeeService.findByEmail(request.getEmail());
        String token = jwtService.generateToken(employee);

        return LoginResponse.builder()
                .token(token)
                .tokenType("Bearer")
                .employeeId(employee.getId())
                .email(employee.getEmail())
                .role(employee.getRole())
                .build();
    }
}
