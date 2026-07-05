package com.finpilot.ai;

import java.util.List;

/**
 * Abstraction over the underlying AI model so a different provider (Claude,
 * OpenAI, ...) could be swapped in later without touching AgentService or
 * the tool implementations - see CLAUDE.md.
 */
public interface AiProvider {

    AiResponse chat(List<ChatMessage> conversation, List<ToolDefinition> tools);
}
