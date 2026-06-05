package com.messenger.app.user.service;

import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.common.exception.ResourceNotFoundException;
import com.messenger.app.user.dto.UpdateProfileRequest;
import com.messenger.app.user.dto.UserDto;
import com.messenger.app.user.mapper.UserMapper;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    public User getById(String id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    public UserDto getDtoById(String id) {
        return userMapper.toDto(getById(id));
    }

    public UserDto updateProfile(String userId, UpdateProfileRequest request) {
        User user = getById(userId);
        if (request.getDisplayName() != null) user.setDisplayName(request.getDisplayName());
        if (request.getAvatarUrl() != null) user.setAvatarUrl(request.getAvatarUrl());
        user.setUpdatedAt(Instant.now());
        return userMapper.toDto(userRepository.save(user));
    }

    public UserDto updateAvatar(String userId, String avatarUrl) {
        User user = getById(userId);
        user.setAvatarUrl(avatarUrl);
        user.setUpdatedAt(Instant.now());
        return userMapper.toDto(userRepository.save(user));
    }

    public List<UserDto> search(String query) {
        return userRepository.findByUsernameContainingIgnoreCaseOrDisplayNameContainingIgnoreCase(query, query)
                .stream().map(userMapper::toDto).toList();
    }

    public PageResponse<UserDto> search(String query, int page, int size) {
        return PageResponse.from(userRepository
                .findByUsernameContainingIgnoreCaseOrDisplayNameContainingIgnoreCase(
                        query, query, PageRequest.of(page, size))
                .map(userMapper::toDto));
    }
}
