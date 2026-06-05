package com.messenger.app.auth.service;

import com.messenger.app.common.enums.UserRole;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.time.Instant;

@Component
@RequiredArgsConstructor
public class AdminBootstrapService implements ApplicationRunner {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.admin.username}")
    private String adminUsername;

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        User admin = userRepository.findByUsername(adminUsername)
                .or(() -> userRepository.findByEmail(adminEmail))
                .orElseGet(this::newAdmin);

        admin.setUsername(adminUsername);
        admin.setEmail(adminEmail);
        admin.setDisplayName("Administrator");
        admin.setRole(UserRole.ADMIN);
        admin.setUpdatedAt(Instant.now());

        if (admin.getPasswordHash() == null || !passwordEncoder.matches(adminPassword, admin.getPasswordHash())) {
            admin.setPasswordHash(passwordEncoder.encode(adminPassword));
        }

        userRepository.save(admin);
    }

    private User newAdmin() {
        Instant now = Instant.now();
        return User.builder()
                .createdAt(now)
                .updatedAt(now)
                .build();
    }
}
