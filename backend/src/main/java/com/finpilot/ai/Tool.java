package com.finpilot.ai;

import java.util.Map;

/**
 * A single callable tool the AI agent can invoke. Implementations live in
 * ai/tools and are auto-discovered by ToolRegistry (Spring bean scan), so
 * adding a new tool never requires touching the agent loop.
 */
public interface Tool {

    String name();

    String description();

    Map<String, Object> parametersSchema();

    /**
     * userId is always the authenticated caller's id, injected by AgentService -
     * never trust a user id coming from the AI's own arguments (ARCHITECTURE.md).
     */
    Object execute(Long userId, Map<String, Object> arguments);
}
