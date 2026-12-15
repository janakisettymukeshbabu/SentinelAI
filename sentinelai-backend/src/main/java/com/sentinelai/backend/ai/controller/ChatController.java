package com.sentinelai.backend.ai.controller;

import com.sentinelai.backend.ai.dto.request.SendChatMessageRequest;
import com.sentinelai.backend.ai.dto.response.AICopilotStatisticsResponse;
import com.sentinelai.backend.ai.dto.response.ChatSessionResponse;
import com.sentinelai.backend.ai.dto.response.ChatSessionSummaryResponse;
import com.sentinelai.backend.ai.service.ChatService;
import com.sentinelai.backend.common.response.ApiResponse;
import com.sentinelai.backend.common.response.ApiResponseFactory;
import com.sentinelai.backend.common.util.PageRequestUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * AI Copilot - chat session management. Every session/message is real and
 * persisted regardless of provider status; only the assistant's reply text
 * depends on which {@code AIService} bean is active (today, only the
 * honest {@code NoOpAIService} scaffold - see that class's Javadoc). Reads
 * require {@code read}, mutations require {@code write}, same convention as
 * every other module; ownership is additionally enforced per-session in
 * {@code ChatServiceImpl} regardless of permission.
 */
@RestController
@RequestMapping("/api/v1/ai")
@RequiredArgsConstructor
@Tag(name = "AI Copilot", description = "AI assistant chat sessions - fully isolated from any language model provider (see AIService)")
@SecurityRequirement(name = "bearerAuth")
public class ChatController {

    private final ChatService chatService;

    @GetMapping("/sessions")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "List the caller's chat sessions", description = "Optionally filtered by free-text search over title/message content; paginated and sortable.")
    public ResponseEntity<ApiResponse<List<ChatSessionSummaryResponse>>> listSessions(
            @RequestParam(required = false) String search,
            @Parameter(description = "Zero-based page index") @RequestParam(required = false) Integer page,
            @Parameter(description = "Page size, capped at the platform maximum") @RequestParam(required = false) Integer pageSize,
            @RequestParam(required = false) String sortField,
            @RequestParam(required = false) String sortDirection,
            Authentication authentication) {

        Pageable pageable = PageRequestUtils.of(page, pageSize, sortField, sortDirection);
        Page<ChatSessionSummaryResponse> result = chatService.listSessions(authentication.getName(), search, pageable);

        return ApiResponseFactory.paged(result.getContent(), result.getNumber(), result.getSize(), result.getTotalElements());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get AI Copilot usage statistics and provider status")
    public ResponseEntity<ApiResponse<AICopilotStatisticsResponse>> getStats() {
        return ApiResponseFactory.ok(chatService.getStats());
    }

    @GetMapping("/sessions/{id}")
    @PreAuthorize("hasAuthority('read')")
    @Operation(summary = "Get a single chat session with its full message history")
    public ResponseEntity<ApiResponse<ChatSessionResponse>> getSession(@PathVariable String id, Authentication authentication) {
        return ApiResponseFactory.ok(chatService.getSession(id, authentication.getName()));
    }

    @PostMapping("/sessions")
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Start a new chat session", description = "Sends the first message, creating a new session; the title is derived from this message.")
    public ResponseEntity<ApiResponse<ChatSessionResponse>> startSession(@Valid @RequestBody SendChatMessageRequest request,
                                                                          Authentication authentication) {
        ChatSessionResponse response = chatService.sendMessage(null, request, authentication.getName());
        return ApiResponseFactory.created(response, "Chat session started successfully");
    }

    @PostMapping("/sessions/{id}/messages")
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Send a message to an existing chat session")
    public ResponseEntity<ApiResponse<ChatSessionResponse>> sendMessage(@PathVariable String id,
                                                                         @Valid @RequestBody SendChatMessageRequest request,
                                                                         Authentication authentication) {
        ChatSessionResponse response = chatService.sendMessage(id, request, authentication.getName());
        return ApiResponseFactory.ok(response, "Message sent successfully");
    }

    @DeleteMapping("/sessions/{id}")
    @PreAuthorize("hasAuthority('write')")
    @Operation(summary = "Delete a chat session", description = "Soft delete - the record is retained but excluded from all reads.")
    public ResponseEntity<ApiResponse<Void>> deleteSession(@PathVariable String id, Authentication authentication) {
        chatService.deleteSession(id, authentication.getName());
        return ApiResponseFactory.noContent("Chat session deleted successfully");
    }
}
