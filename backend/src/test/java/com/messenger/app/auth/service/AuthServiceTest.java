package com.messenger.app.auth.service;

import com.messenger.app.auth.dto.AuthResponse;
import com.messenger.app.auth.dto.LoginRequest;
import com.messenger.app.auth.dto.RegisterRequest;
import com.messenger.app.common.enums.UserRole;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @InjectMocks
    private AuthService authService;

    private RegisterRequest registerRequest;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setUsername("john");
        registerRequest.setEmail("john@test.com");
        registerRequest.setPassword("secret123");
        registerRequest.setDisplayName("John");
    }

    @Test
    void register_success() {
        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@test.com")).thenReturn(false);
        when(passwordEncoder.encode("secret123")).thenReturn("hashed");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId("user-1");
            return u;
        });
        when(jwtService.generateToken("user-1")).thenReturn("jwt-token");

        AuthResponse response = authService.register(registerRequest);

        assertEquals("jwt-token", response.getToken());
        assertEquals("user-1", response.getUserId());
        assertEquals("john", response.getUsername());
        verify(userRepository).save(any(User.class));
    }

    @Test
    void register_duplicateUsername_throws() {
        when(userRepository.existsByUsername("john")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.register(registerRequest));
        verify(userRepository, never()).save(any());
    }

    @Test
    void register_duplicateEmail_throws() {
        when(userRepository.existsByUsername("john")).thenReturn(false);
        when(userRepository.existsByEmail("john@test.com")).thenReturn(true);

        assertThrows(BadRequestException.class, () -> authService.register(registerRequest));
    }

    @Test
    void login_success() {
        User user = User.builder()
                .id("user-1")
                .username("john")
                .passwordHash("hashed")
                .displayName("John")
                .build();

        LoginRequest login = new LoginRequest();
        login.setUsername("john");
        login.setPassword("secret123");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwtService.generateToken("user-1")).thenReturn("jwt-token");

        AuthResponse response = authService.login(login);

        assertEquals("jwt-token", response.getToken());
        assertEquals("John", response.getDisplayName());
    }

    @Test
    void login_adminCredentials_createsAdminIfMissing() {
        ReflectionTestUtils.setField(authService, "adminUsername", "admin");
        ReflectionTestUtils.setField(authService, "adminEmail", "admin@messenger.local");
        ReflectionTestUtils.setField(authService, "adminPassword", "admin123");

        LoginRequest login = new LoginRequest();
        login.setUsername("admin");
        login.setPassword("admin123");

        when(userRepository.findByUsername("admin"))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(User.builder()
                        .id("admin-id")
                        .username("admin")
                        .email("admin@messenger.local")
                        .displayName("Administrator")
                        .passwordHash("encoded")
                        .role(UserRole.ADMIN)
                        .build()));
        when(userRepository.findByEmail("admin@messenger.local")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("admin123")).thenReturn("encoded");
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User user = inv.getArgument(0);
            user.setId("admin-id");
            return user;
        });
        when(passwordEncoder.matches("admin123", "encoded")).thenReturn(true);
        when(jwtService.generateToken("admin-id")).thenReturn("admin-token");

        AuthResponse response = authService.login(login);

        assertEquals("admin-token", response.getToken());
        assertEquals("ADMIN", response.getRole());
        verify(userRepository).save(argThat(user -> user.getRole() == UserRole.ADMIN));
    }

    @Test
    void login_wrongPassword_throws() {
        User user = User.builder().id("user-1").username("john").passwordHash("hashed").build();
        LoginRequest login = new LoginRequest();
        login.setUsername("john");
        login.setPassword("wrong");

        when(userRepository.findByUsername("john")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches(anyString(), anyString())).thenReturn(false);

        assertThrows(BadRequestException.class, () -> authService.login(login));
    }

    @Test
    void login_unknownUser_throws() {
        LoginRequest login = new LoginRequest();
        login.setUsername("unknown");
        login.setPassword("pass");

        when(userRepository.findByUsername("unknown")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("unknown")).thenReturn(Optional.empty());

        assertThrows(BadRequestException.class, () -> authService.login(login));
    }
}
