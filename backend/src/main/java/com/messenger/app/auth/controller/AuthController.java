package com.messenger.app.auth.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import com.messenger.app.auth.dto.AuthResponse;
import com.messenger.app.auth.dto.LoginRequest;
import com.messenger.app.auth.dto.RegisterRequest;
import com.messenger.app.auth.service.AuthService;
import com.messenger.app.user.dto.UserDto;
import com.messenger.app.user.mapper.UserMapper;
import com.messenger.app.user.service.UserService;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;
    private final UserService userService;
    private final UserMapper userMapper;

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
        return ResponseEntity.ok(authService.register(request));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@Valid @RequestBody LoginRequest request) {
        return ResponseEntity.ok(authService.login(request));
    }

    @GetMapping("/me")
    public ResponseEntity<UserDto> me(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(userMapper.toDto(userService.getById(user.getUsername())));
    }
}
