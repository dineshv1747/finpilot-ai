package com.finpilot.ai.gemini;

import java.util.List;

public record GeminiContent(String role, List<GeminiPart> parts) {
}
