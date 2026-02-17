package com.cloudinfra.monitor.auth.dto;

import com.cloudinfra.monitor.auth.model.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;
import java.util.Set;

public record RegisterUserRequest(
        @NotBlank(message = "Username is required")
        @Size(min = 3, max = 64)
        String username,
        @NotBlank(message = "Email is required")
        @Email
        @Size(max = 160)
        String email,
        @NotBlank(message = "Password is required")
        @Size(min = 8, max = 64)
        String password,
        @NotEmpty(message = "At least one role is required")
        Set<Role> roles
) {}
