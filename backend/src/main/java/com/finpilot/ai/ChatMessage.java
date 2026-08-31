package com.finpilot.ai;

import java.util.List;

public record ChatMessage(
        ChatRole role,
        String text,
        String imageBase64,
        String imageMimeType,
        List<ToolCall> toolCalls,
        List<ToolResult> toolResults
) {

    public static ChatMessage userText(String text) {
        return new ChatMessage(ChatRole.USER, text, null, null, List.of(), List.of());
    }

    public static ChatMessage userMessageWithImage(String text, String imageBase64, String imageMimeType) {
        return new ChatMessage(ChatRole.USER, text, imageBase64, imageMimeType, List.of(), List.of());
    }

    public static ChatMessage modelText(String text) {
        return new ChatMessage(ChatRole.MODEL, text, null, null, List.of(), List.of());
    }

    public static ChatMessage modelToolCalls(List<ToolCall> calls) {
        return new ChatMessage(ChatRole.MODEL, null, null, null, calls, List.of());
    }

    public static ChatMessage toolResults(List<ToolResult> results) {
        return new ChatMessage(ChatRole.TOOL, null, null, null, List.of(), results);
    }
}
