package com.finpilot.ai.gemini;

import java.util.Map;

public record GeminiFunctionResponse(String id, String name, Map<String, Object> response) {
}
