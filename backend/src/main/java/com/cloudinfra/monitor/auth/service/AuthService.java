package com.cloudinfra.monitor.auth.service;

import com.cloudinfra.monitor.auth.dto.LoginRequest;
import com.cloudinfra.monitor.auth.dto.LoginResponse;
import com.cloudinfra.monitor.auth.dto.RefreshTokenRequest;
import com.cloudinfra.monitor.auth.dto.RegisterUserRequest;
import com.cloudinfra.monitor.auth.dto.TokenRefreshResponse;
import com.cloudinfra.monitor.auth.dto.UserSummary;
import com.cloudinfra.monitor.auth.model.Role;
import com.cloudinfra.monitor.auth.model.SystemUser;
import com.cloudinfra.monitor.auth.repository.SystemUserRepository;
import com.cloudinfra.monitor.common.exception.BadRequestException;
import com.cloudinfra.monitor.common.exception.NotFoundException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthService {
    private final AuthenticationManager authenticationManager;
    private final SystemUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public LoginResponse login(LoginRequest request) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.username(), request.password()));
        String username = authentication.getName();
        SystemUser user = userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        Set<String> roles = user.getRoles().stream().map(Enum::name).collect(Collectors.toUnmodifiableSet());
        Map<String, Object> claims = Map.of("uid", user.getId().toString());
        String token = jwtService.generateAccessToken(username, roles, claims);
        String refreshToken = jwtService.generateRefreshToken(username);
        Instant expiresAt = jwtService.extractClaims(token).getExpiration().toInstant();
        return new LoginResponse(token, refreshToken, expiresAt, roles);
    }

    public TokenRefreshResponse refresh(RefreshTokenRequest request) {
        String refreshToken = request.refreshToken();
        String principal = jwtService.extractClaims(refreshToken).getSubject();
        if (jwtService.isTokenExpired(refreshToken)) {
            throw new BadRequestException("Refresh token expired");
        }
        SystemUser user = userRepository.findByUsername(principal)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
        Set<String> roles = user.getRoles().stream().map(Enum::name).collect(Collectors.toUnmodifiableSet());
        String newToken = jwtService.generateAccessToken(principal, roles, Map.of("uid", user.getId().toString()));
        Instant expiresAt = jwtService.extractClaims(newToken).getExpiration().toInstant();
        return new TokenRefreshResponse(newToken, expiresAt);
    }

    @Transactional
    public UserSummary register(RegisterUserRequest request) {
        if (userRepository.existsByUsername(request.username())) {
            throw new BadRequestException("Username already in use");
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new BadRequestException("Email already in use");
        }
        SystemUser user = SystemUser.builder()
                .username(request.username())
                .email(request.email())
                .password(passwordEncoder.encode(request.password()))
                .roles(request.roles())
                .active(true)
                .createdAt(OffsetDateTime.now())
                .build();
        SystemUser saved = userRepository.save(user);
        return toSummary(saved);
    }

    public UserSummary getUser(UUID id) {
        SystemUser user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
        return toSummary(user);
    }

    private UserSummary toSummary(SystemUser user) {
        Set<String> roles = user.getRoles().stream().map(Role::name).collect(Collectors.toUnmodifiableSet());
        return new UserSummary(user.getId(), user.getUsername(), user.getEmail(), roles, user.isActive(), user.getCreatedAt());
    }
}
