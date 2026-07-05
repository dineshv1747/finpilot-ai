package com.finpilot.ai;

import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * The multi-step agentic loop: send the conversation + tool schema to the
 * AiProvider; if it comes back with tool call(s), execute them and send the
 * results back for another round; repeat until it returns plain text.
 */
@Service
public class AgentService {

    private static final int MAX_TOOL_ROUNDS = 5;

    private final AiProvider aiProvider;
    private final ToolRegistry toolRegistry;

    public AgentService(AiProvider aiProvider, ToolRegistry toolRegistry) {
        this.aiProvider = aiProvider;
        this.toolRegistry = toolRegistry;
    }

    public String run(Long userId, List<ChatMessage> conversation) {
        List<ChatMessage> messages = new ArrayList<>(conversation);
        List<ToolDefinition> tools = toolRegistry.definitions();

        for (int round = 0; round < MAX_TOOL_ROUNDS; round++) {
            AiResponse response = aiProvider.chat(messages, tools);

            if (!response.hasToolCalls()) {
                return response.text();
            }

            messages.add(ChatMessage.modelToolCalls(response.toolCalls()));

            List<ToolResult> results = new ArrayList<>();
            for (ToolCall call : response.toolCalls()) {
                Object result;
                try {
                    result = toolRegistry.execute(userId, call.name(), call.arguments());
                } catch (Exception e) {
                    result = Map.of("error", e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage());
                }
                results.add(new ToolResult(call.id(), call.name(), result));
            }
            messages.add(ChatMessage.toolResults(results));
        }

        throw new IllegalStateException("Exceeded " + MAX_TOOL_ROUNDS + " tool-call rounds without a final response");
    }
}
