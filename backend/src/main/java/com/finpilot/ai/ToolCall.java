package com.finpilot.ai;

import java.util.Map;

/**
 * id and thoughtSignature are optional, opaque provider-specific fields that
 * must be echoed back verbatim on the following request (Gemini uses id to
 * correlate parallel function calls, and thoughtSignature to preserve the
 * model's reasoning state across turns - see
 * https://ai.google.dev/gemini-api/docs/thought-signatures). Providers that
 * don't need them can leave them null.
 */
public record ToolCall(String id, String name, Map<String, Object> arguments, String thoughtSignature) {
}
