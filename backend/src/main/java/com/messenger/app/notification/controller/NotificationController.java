package com.messenger.app.notification.controller;

import com.messenger.app.common.dto.PageResponse;
import com.messenger.app.notification.dto.NotificationDto;
import com.messenger.app.notification.dto.UnreadCountResponse;
import com.messenger.app.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    public ResponseEntity<PageResponse<NotificationDto>> list(
            @AuthenticationPrincipal UserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "30") int size) {
        return ResponseEntity.ok(notificationService.getNotifications(user.getUsername(), page, size));
    }

    @GetMapping("/unread-count")
    public ResponseEntity<UnreadCountResponse> unreadCount(@AuthenticationPrincipal UserDetails user) {
        return ResponseEntity.ok(new UnreadCountResponse(notificationService.getUnreadCount(user.getUsername())));
    }

    @PostMapping("/{notificationId}/read")
    public ResponseEntity<NotificationDto> markRead(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String notificationId) {
        return ResponseEntity.ok(notificationService.markAsRead(user.getUsername(), notificationId));
    }

    @PostMapping("/read-all")
    public ResponseEntity<Void> markAllRead(@AuthenticationPrincipal UserDetails user) {
        notificationService.markAllAsRead(user.getUsername());
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{notificationId}")
    public ResponseEntity<Void> delete(
            @AuthenticationPrincipal UserDetails user,
            @PathVariable String notificationId) {
        notificationService.deleteNotification(user.getUsername(), notificationId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteAll(@AuthenticationPrincipal UserDetails user) {
        notificationService.deleteAll(user.getUsername());
        return ResponseEntity.noContent().build();
    }
}
