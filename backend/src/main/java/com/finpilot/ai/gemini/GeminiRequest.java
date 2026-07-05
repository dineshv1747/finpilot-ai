package com.finpilot.ai.gemini;

import java.util.List;

public record GeminiRequest(List<GeminiContent> contents, List<GeminiTool> tools) {
}
