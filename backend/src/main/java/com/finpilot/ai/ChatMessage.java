package com.finpilot.ai;

import java.util.List;

public record ChatMessage(
        ChatRole role,
        String text,
        List<ToolCall> toolCalls,
        List<ToolResult> toolResults
) {

    public static ChatMessage userText(String text) {
        return new ChatMessage(ChatRole.USER, text, List.of(), List.of());
    }

    public static ChatMessage modelText(String text) {
        return new ChatMessage(ChatRole.MODEL, text, List.of(), List.of());
    }

    public static ChatMessage modelToolCalls(List<ToolCall> calls) {
        return new ChatMessage(ChatRole.MODEL, null, calls, List.of());
    }

    public static ChatMessage toolResults(List<ToolResult> results) {
        return new ChatMessage(ChatRole.TOOL, null, List.of(), results);
    }
}
