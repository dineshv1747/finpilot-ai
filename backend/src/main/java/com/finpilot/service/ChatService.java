package com.finpilot.service;

import com.finpilot.ai.AgentService;
import com.finpilot.ai.ChatMessage;
import com.finpilot.dto.ChatMessageResponse;
import com.finpilot.dto.ChatResponse;
import com.finpilot.entity.ChatHistory;
import com.finpilot.entity.User;
import com.finpilot.repository.ChatHistoryRepository;
import com.finpilot.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ChatService {

    private final ChatHistoryRepository chatHistoryRepository;
    private final UserRepository userRepository;
    private final AgentService agentService;

    public ChatService(ChatHistoryRepository chatHistoryRepository,
                       UserRepository userRepository,
                       AgentService agentService) {
        this.chatHistoryRepository = chatHistoryRepository;
        this.userRepository = userRepository;
        this.agentService = agentService;
    }

    @Transactional(readOnly = true)
    public List<ChatMessageResponse> getHistory(Long userId) {
        return chatHistoryRepository.findAllByUserIdOrderByCreatedAtAsc(userId).stream()
                .map(this::toResponse)
                .toList();
    }

    public ChatResponse sendPrompt(Long userId, String userPrompt) {
        // 1. Load history (read-only)
        List<ChatHistory> historyEntities = chatHistoryRepository.findAllByUserIdOrderByCreatedAtAsc(userId);

        List<ChatMessage> conversation = new ArrayList<>();
        for (ChatHistory h : historyEntities) {
            if ("user".equalsIgnoreCase(h.getRole())) {
                conversation.add(ChatMessage.userText(h.getMessage()));
            } else if ("assistant".equalsIgnoreCase(h.getRole())) {
                conversation.add(ChatMessage.modelText(h.getMessage()));
            }
        }

        // 2. Append new user prompt
        conversation.add(ChatMessage.userText(userPrompt));

        // 3. Call Agent (REST call - NOT in a database transaction to avoid holding connection open)
        String assistantReply = agentService.run(userId, conversation);

        // 4. Save both prompt and reply to DB
        saveConversation(userId, userPrompt, assistantReply);

        return new ChatResponse(assistantReply);
    }

    @Transactional
    public void saveConversation(Long userId, String userPrompt, String assistantReply) {
        User user = userRepository.getReferenceById(userId);
        ChatHistory userHistory = new ChatHistory(user, "user", userPrompt);
        ChatHistory assistantHistory = new ChatHistory(user, "assistant", assistantReply);
        chatHistoryRepository.save(userHistory);
        chatHistoryRepository.save(assistantHistory);
    }

    @Transactional
    public void clearHistory(Long userId) {
        chatHistoryRepository.deleteAllByUserId(userId);
    }

    private ChatMessageResponse toResponse(ChatHistory history) {
        return new ChatMessageResponse(
                history.getId(),
                history.getRole(),
                history.getMessage(),
                history.getCreatedAt()
        );
    }
}
