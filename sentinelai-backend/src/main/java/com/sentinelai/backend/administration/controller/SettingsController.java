package com.sentinelai.backend.administration.controller;

import com.sentinelai.backend.administration.model.Settings;
import com.sentinelai.backend.administration.service.SettingsService;
import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/administration/settings")
@RequiredArgsConstructor
@Tag(name = "Platform Settings", description = "Endpoints for managing global platform settings")
public class SettingsController {
    private final SettingsService settingsService;

    @GetMapping
    @PreAuthorize("hasRole('SUPER_ADMIN') or hasRole('ADMIN')")
    @Operation(summary = "Get platform settings", description = "Retrieves global platform settings")
    public ResponseEntity<ApiResponse<Settings>> getSettings() {
        return ApiResponseFactory.ok(settingsService.getSettings(), "Settings retrieved successfully");
    }

    @PutMapping
    @PreAuthorize("hasRole('SUPER_ADMIN')")
    @Operation(summary = "Update platform settings", description = "Updates global platform settings")
    public ResponseEntity<ApiResponse<Settings>> updateSettings(@RequestBody Settings settings) {
        return ApiResponseFactory.ok(settingsService.updateSettings(settings), "Settings updated successfully");
    }
}