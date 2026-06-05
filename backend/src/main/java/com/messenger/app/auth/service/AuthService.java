package com.messenger.app.auth.service;

import com.messenger.app.common.enums.UserRole;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;
import com.messenger.app.auth.dto.AuthResponse;
import com.messenger.app.auth.dto.LoginRequest;
import com.messenger.app.auth.dto.RegisterRequest;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    public AuthResponse register(RegisterRequest request) {
        if (userRepository.existsByUsername(request.getUsername())) {
            throw new BadRequestException("Username already taken");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new BadRequestException("Email already registered");
        }

        User user = User.builder()
                .username(request.getUsername())
                .email(request.getEmail())
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .displayName(request.getDisplayName() != null ? request.getDisplayName() : request.getUsername())
                .role(UserRole.USER)
                .blocked(false)
                .deleted(false)
                .createdAt(Instant.now())
                .updatedAt(Instant.now())
                .build();

        user = userRepository.save(user);
        return buildResponse(user);
    }

    public AuthResponse login(LoginRequest request) {
        if (isAdminLogin(request) && adminPassword.equals(request.getPassword())) {
            ensureAdmin();
        }

        User user = userRepository.findByUsername(request.getUsername())
                .or(() -> userRepository.findByEmail(request.getUsername()))
                .orElseThrow(() -> new BadRequestException("Invalid credentials"));

        if (user.isDeleted() || user.isBlocked()) {
            throw new BadRequestException("User is blocked");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BadRequestException("Invalid credentials");
        }
        return buildResponse(user);
    }

    private boolean isAdminLogin(LoginRequest request) {
        return request.getUsername() != null
                && (request.getUsername().equals(adminUsername) || request.getUsername().equals(adminEmail));
    }

    private void ensureAdmin() {
        User admin = userRepository.findByUsername(adminUsername)
                .or(() -> userRepository.findByEmail(adminEmail))
                .orElseGet(() -> User.builder().createdAt(Instant.now()).build());

        admin.setUsername(adminUsername);
        admin.setEmail(adminEmail);
        admin.setDisplayName("Administrator");
        admin.setRole(UserRole.ADMIN);
        admin.setBlocked(false);
        admin.setDeleted(false);
        admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        admin.setUpdatedAt(Instant.now());
        userRepository.save(admin);
    }

    private AuthResponse buildResponse(User user) {
        return AuthResponse.builder()
                .token(jwtService.generateToken(user.getId()))
                .userId(user.getId())
                .username(user.getUsername())
                .displayName(user.getDisplayName())
                .role(user.getRole() != null ? user.getRole().name() : UserRole.USER.name())
                .build();
    }
}
