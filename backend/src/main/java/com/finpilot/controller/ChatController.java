package com.finpilot.controller;

import com.finpilot.dto.ChatMessageResponse;
import com.finpilot.dto.ChatRequest;
import com.finpilot.dto.ChatResponse;
import com.finpilot.security.AuthenticatedUser;
import com.finpilot.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @GetMapping
    public List<ChatMessageResponse> getHistory(@AuthenticationPrincipal AuthenticatedUser principal) {
        return chatService.getHistory(principal.id());
    }

    @PostMapping
    public ResponseEntity<ChatResponse> chat(
            @AuthenticationPrincipal AuthenticatedUser principal,
            @Valid @RequestBody ChatRequest request) {
        ChatResponse response = chatService.sendPrompt(principal.id(), request.message(), request.imageBase64(), request.imageMimeType());
        return ResponseEntity.ok(response);
    }

    @DeleteMapping
    public ResponseEntity<Void> clearHistory(@AuthenticationPrincipal AuthenticatedUser principal) {
        chatService.clearHistory(principal.id());
        return ResponseEntity.noContent().build();
    }
}
