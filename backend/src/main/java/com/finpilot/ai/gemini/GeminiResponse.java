package com.finpilot.ai.gemini;

import java.util.List;

public record GeminiResponse(List<GeminiCandidate> candidates) {
}
