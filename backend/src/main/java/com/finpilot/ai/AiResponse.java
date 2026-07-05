package com.finpilot.ai;

import java.util.List;

public record AiResponse(String text, List<ToolCall> toolCalls) {

    public boolean hasToolCalls() {
        return toolCalls != null && !toolCalls.isEmpty();
    }
}
