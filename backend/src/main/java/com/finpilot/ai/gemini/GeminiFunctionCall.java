package com.finpilot.ai.gemini;

import java.util.Map;

public record GeminiFunctionCall(String id, String name, Map<String, Object> args) {
}
