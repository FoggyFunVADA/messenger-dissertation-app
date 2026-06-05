package com.messenger.app.user.controller;

import com.messenger.app.auth.security.JwtAuthenticationFilter;
import com.messenger.app.auth.service.CustomUserDetailsService;
import com.messenger.app.auth.service.JwtService;
import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.file.service.FileStorageService;
import com.messenger.app.user.dto.UserDto;
import com.messenger.app.user.service.AdminUserService;
import com.messenger.app.user.service.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerAdminTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private UserService userService;

    @MockBean
    private AdminUserService adminUserService;

    @MockBean
    private FileStorageService fileStorageService;

    @MockBean
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @MockBean
    private JwtService jwtService;

    @MockBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(roles = "ADMIN")
    void adminList_mapsToApiUsersAdmin() throws Exception {
        UserDto user = UserDto.builder()
                .id("user-1")
                .username("john")
                .email("john@test.com")
                .displayName("John")
                .role("USER")
                .build();
        when(adminUserService.list(anyString(), anyInt(), anyInt()))
                .thenReturn(PageResponse.from(new PageImpl<>(List.of(user))));

        mockMvc.perform(get("/api/users/admin"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].username").value("john"));
    }
}
