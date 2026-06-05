package com.messenger.app.auth.service;

import com.messenger.app.common.enums.UserRole;
import com.messenger.app.user.model.User;
import com.messenger.app.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomUserDetailsService implements UserDetailsService {

    private final UserRepository userRepository;

    @Override
    public UserDetails loadUserByUsername(String userId) throws UsernameNotFoundException {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + userId));
        return buildDetails(user);
    }

    public UserDetails loadByUsernameOrEmail(String login) {
        User user = userRepository.findByUsername(login)
                .or(() -> userRepository.findByEmail(login))
                .orElseThrow(() -> new UsernameNotFoundException("User not found: " + login));
        return buildDetails(user);
    }

    private UserRole roleOf(User user) {
        return user.getRole() != null ? user.getRole() : UserRole.USER;
    }

    private UserDetails buildDetails(User user) {
        return org.springframework.security.core.userdetails.User.builder()
                .username(user.getId())
                .password(user.getPasswordHash())
                .disabled(user.isBlocked() || user.isDeleted())
                .authorities(List.of(new SimpleGrantedAuthority("ROLE_" + roleOf(user).name())))
                .build();
    }
}
