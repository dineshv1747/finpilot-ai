package com.finpilot.ai;

/**
 * id, when present, must match the ToolCall it answers - see ToolCall's Javadoc.
 */
public record ToolResult(String id, String name, Object result) {
}
