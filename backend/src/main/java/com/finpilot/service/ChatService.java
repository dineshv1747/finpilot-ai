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

    public ChatResponse sendPrompt(Long userId, String userPrompt, String imageBase64, String imageMimeType) {
        // 1. Load history (read-only)
        List<ChatHistory> historyEntities = chatHistoryRepository.findAllByUserIdOrderByCreatedAtAsc(userId);

        List<ChatMessage> conversation = new ArrayList<>();
        
        // System context
        conversation.add(ChatMessage.userText(
            "SYSTEM PRE-CONTEXT: You are a helpful financial AI assistant. " +
            "If the user attaches an image, assume it is a receipt or invoice. " +
            "Extract the amount, date, merchant, and likely category, and invoke the add_expense tool. " +
            "If the image is blurry, irrelevant, or not a receipt, politely decline without attempting to call tools. " +
            "If the user provides explicit manual instructions as text along with the image, respect them."
        ));
        conversation.add(ChatMessage.modelText("Understood. I am ready to process input."));

        for (ChatHistory h : historyEntities) {
            if ("user".equalsIgnoreCase(h.getRole())) {
                if (h.getImageBase64() != null) {
                    conversation.add(ChatMessage.userMessageWithImage(h.getMessage(), h.getImageBase64(), h.getImageMimeType()));
                } else {
                    conversation.add(ChatMessage.userText(h.getMessage()));
                }
            } else if ("assistant".equalsIgnoreCase(h.getRole())) {
                conversation.add(ChatMessage.modelText(h.getMessage()));
            }
        }

        // 2. Append new user prompt
        if (imageBase64 != null) {
            conversation.add(ChatMessage.userMessageWithImage(userPrompt, imageBase64, imageMimeType));
        } else {
            // Null coalesce message to empty string just in case, but null is okay for chatmessage
            conversation.add(ChatMessage.userText(userPrompt == null ? "" : userPrompt));
        }

        // 3. Call Agent (REST call - NOT in a database transaction to avoid holding connection open)
        String assistantReply = agentService.run(userId, conversation);

        // 4. Save both prompt and reply to DB
        saveConversation(userId, userPrompt, imageBase64, imageMimeType, assistantReply);

        return new ChatResponse(assistantReply);
    }

    @Transactional
    public void saveConversation(Long userId, String userPrompt, String imageBase64, String imageMimeType, String assistantReply) {
        User user = userRepository.getReferenceById(userId);
        ChatHistory userHistory = new ChatHistory(user, "user", userPrompt, imageBase64, imageMimeType);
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
                history.getImageBase64(),
                history.getImageMimeType(),
                history.getCreatedAt()
        );
    }
}
