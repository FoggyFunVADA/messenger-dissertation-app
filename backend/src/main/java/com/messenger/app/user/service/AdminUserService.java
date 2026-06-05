package com.messenger.app.user.service;

import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.common.enums.UserRole;
import com.messenger.app.common.exception.BadRequestException;
import com.messenger.app.common.exception.ResourceNotFoundException;
import com.messenger.app.user.dto.AdminUpdateUserRequest;
import com.messenger.app.user.dto.UserDto;
import com.messenger.app.user.mapper.UserMapper;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
@RequiredArgsConstructor
public class AdminUserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;
    private final PasswordEncoder passwordEncoder;
    private final UserEmailService userEmailService;

    public PageResponse<UserDto> list(String query, int page, int size) {
        PageRequest pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        String search = query == null ? "" : query.trim();
        if (search.isBlank()) {
            return PageResponse.from(userRepository.findAll(pageable).map(userMapper::toDto));
        }
        return PageResponse.from(userRepository.adminSearch(search, pageable).map(userMapper::toDto));
    }

    public UserDto get(String userId) {
        return userMapper.toDto(getEntity(userId));
    }

    public UserDto update(String currentAdminId, String userId, AdminUpdateUserRequest request) {
        User user = getEntity(userId);
        if (request.getUsername() != null && !request.getUsername().equals(user.getUsername())) {
            userRepository.findByUsername(request.getUsername())
                    .filter(existing -> !existing.getId().equals(userId))
                    .ifPresent(existing -> { throw new BadRequestException("Username already taken"); });
            user.setUsername(request.getUsername());
        }
        if (request.getEmail() != null && !request.getEmail().equals(user.getEmail())) {
            userRepository.findByEmail(request.getEmail())
                    .filter(existing -> !existing.getId().equals(userId))
                    .ifPresent(existing -> { throw new BadRequestException("Email already registered"); });
            user.setEmail(request.getEmail());
        }
        if (request.getDisplayName() != null) {
            user.setDisplayName(request.getDisplayName());
        }
        if (request.getRole() != null) {
            UserRole role = UserRole.valueOf(request.getRole());
            if (userId.equals(currentAdminId) && role != UserRole.ADMIN) {
                throw new BadRequestException("Admin cannot remove own admin role");
            }
            user.setRole(role);
        }
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            userEmailService.notifyPasswordChanged(user.getEmail(), user.getDisplayName());
        }
        user.setUpdatedAt(Instant.now());
        return userMapper.toDto(userRepository.save(user));
    }

    public UserDto block(String currentAdminId, String userId) {
        if (currentAdminId.equals(userId)) {
            throw new BadRequestException("Admin cannot block self");
        }
        User user = getEntity(userId);
        user.setBlocked(true);
        user.setUpdatedAt(Instant.now());
        return userMapper.toDto(userRepository.save(user));
    }

    public UserDto unblock(String userId) {
        User user = getEntity(userId);
        user.setBlocked(false);
        user.setUpdatedAt(Instant.now());
        return userMapper.toDto(userRepository.save(user));
    }

    public void delete(String currentAdminId, String userId) {
        if (currentAdminId.equals(userId)) {
            throw new BadRequestException("Admin cannot delete self");
        }
        User user = getEntity(userId);
        user.setDeleted(true);
        user.setBlocked(true);
        user.setUpdatedAt(Instant.now());
        userRepository.save(user);
    }

    private User getEntity(String userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }
}
