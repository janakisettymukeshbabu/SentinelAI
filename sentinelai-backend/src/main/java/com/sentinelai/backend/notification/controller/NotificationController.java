package com.sentinelai.backend.notification.controller;

import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import com.sentinelai.backend.notification.dto.request.RegisterDeviceTokenRequest;
import com.sentinelai.backend.notification.dto.response.NotificationResponse;
import com.sentinelai.backend.notification.service.NotificationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/notifications")
@RequiredArgsConstructor
@Tag(name = "Notifications", description = "Endpoints for managing user notifications and device tokens")
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping
    @Operation(summary = "Get user notifications", description = "Retrieve all notifications for the authenticated user")
    public ResponseEntity<ApiResponse<java.util.List<NotificationResponse>>> getNotifications(
            @Parameter(description = "Only return unread notifications") @RequestParam(defaultValue = "false") boolean unreadOnly,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size") @RequestParam(required = false) Integer pageSize,
            Authentication authentication) {

        Pageable pageable = PageRequestUtils.of(page, pageSize, "createdAt", "desc");
        Page<NotificationResponse> result = notificationService.getUserNotifications(authentication.getName(), unreadOnly, pageable);

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/unread-count")
    @Operation(summary = "Get count of unread notifications for the authenticated user")
    public ResponseEntity<ApiResponse<Long>> getUnreadCount(Authentication authentication) {
        return ApiResponseFactory.ok(notificationService.getUnreadCount(authentication.getName()));
    }

    @PatchMapping("/{id}/read")
    @Operation(summary = "Mark notification as read")
    public ResponseEntity<ApiResponse<Void>> markAsRead(@PathVariable String id, Authentication authentication) {
        notificationService.markAsRead(id, authentication.getName());
        return ApiResponseFactory.noContent("Notification marked as read");
    }

    @PatchMapping("/read-all")
    @Operation(summary = "Mark all notifications as read")
    public ResponseEntity<ApiResponse<Void>> markAllAsRead(Authentication authentication) {
        notificationService.markAllAsRead(authentication.getName());
        return ApiResponseFactory.noContent("All notifications marked as read");
    }

    @PostMapping("/device-token")
    @Operation(summary = "Register FCM device token")
    public ResponseEntity<ApiResponse<Void>> registerDeviceToken(
            @Valid @RequestBody RegisterDeviceTokenRequest request,
            Authentication authentication) {
        notificationService.registerDeviceToken(authentication.getName(), request);
        return ApiResponseFactory.noContent("Device token registered successfully");
    }
}
