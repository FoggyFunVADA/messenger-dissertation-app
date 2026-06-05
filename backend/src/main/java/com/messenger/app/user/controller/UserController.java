package com.messenger.app.user.controller;

import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.file.model.FilePurpose;
import com.messenger.app.file.service.FileStorageService;
import com.messenger.app.user.dto.AdminUpdateUserRequest;
import com.messenger.app.user.dto.UpdateProfileRequest;
import com.messenger.app.user.dto.UserDto;
import com.messenger.app.user.service.AdminUserService;
import com.messenger.app.user.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final AdminUserService adminUserService;
    private final FileStorageService fileStorageService;

    @GetMapping("/me")
    public ResponseEntity<UserDto> getMe(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(userService.getDtoById(user.getUsername()));
    }

    @PatchMapping("/me")
    public ResponseEntity<UserDto> updateMe(
            @AuthenticationPrincipal UserDetails user,
            @Valid @RequestBody UpdateProfileRequest request) {
        return ResponseEntity.ok(userService.updateProfile(user.getUsername(), request));
    }

    @PostMapping(value = "/me/avatar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<UserDto> updateAvatar(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam("file") MultipartFile file) {
        var uploaded = fileStorageService.upload(user.getUsername(), file, FilePurpose.AVATAR);
        return ResponseEntity.ok(userService.updateAvatar(user.getUsername(), uploaded.getUrl()));
    }

    @GetMapping("/search")
    public ResponseEntity<PageResponse<UserDto>> search(
            @RequestParam String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(userService.search(query, page, size));
    }

    @GetMapping("/admin")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<PageResponse<UserDto>> adminList(
            @RequestParam(defaultValue = "") String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ResponseEntity.ok(adminUserService.list(query, page, size));
    }

    @GetMapping("/admin/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDto> adminGet(@PathVariable String userId) {
        return ResponseEntity.ok(adminUserService.get(userId));
    }

    @PatchMapping("/admin/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDto> adminUpdate(
            @AuthenticationPrincipal UserDetails admin,
            @PathVariable String userId,
            @RequestBody AdminUpdateUserRequest request) {
        return ResponseEntity.ok(adminUserService.update(admin.getUsername(), userId, request));
    }

    @PostMapping("/admin/{userId}/block")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDto> adminBlock(
            @AuthenticationPrincipal UserDetails admin,
            @PathVariable String userId) {
        return ResponseEntity.ok(adminUserService.block(admin.getUsername(), userId));
    }

    @PostMapping("/admin/{userId}/unblock")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<UserDto> adminUnblock(@PathVariable String userId) {
        return ResponseEntity.ok(adminUserService.unblock(userId));
    }

    @DeleteMapping("/admin/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> adminDelete(
            @AuthenticationPrincipal UserDetails admin,
            @PathVariable String userId) {
        adminUserService.delete(admin.getUsername(), userId);
        return ResponseEntity.noContent().build();
    }
}
