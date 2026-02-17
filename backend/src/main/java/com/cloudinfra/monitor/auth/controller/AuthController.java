package com.cloudinfra.monitor.auth.controller;

import com.cloudinfra.monitor.auth.dto.LoginRequest;
import com.cloudinfra.monitor.auth.dto.LoginResponse;
import com.cloudinfra.monitor.auth.dto.RefreshTokenRequest;
import com.cloudinfra.monitor.auth.dto.RegisterUserRequest;
import com.cloudinfra.monitor.auth.dto.TokenRefreshResponse;
import com.cloudinfra.monitor.auth.dto.UserSummary;
import com.cloudinfra.monitor.auth.service.AuthService;
import jakarta.validation.Valid;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {
    private final AuthService authService;

    @PostMapping("/login")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/refresh")
    public TokenRefreshResponse refresh(@Valid @RequestBody RefreshTokenRequest request) {
        return authService.refresh(request);
    }

    @PostMapping("/register")
    @PreAuthorize("hasRole('ADMIN')")
    public UserSummary register(@Valid @RequestBody RegisterUserRequest request) {
        return authService.register(request);
    }

    @GetMapping("/users/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','ANALYST')")
    public UserSummary getUser(@PathVariable UUID id) {
        return authService.getUser(id);
    }
}
