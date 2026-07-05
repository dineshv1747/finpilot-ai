package com.finpilot.ai.gemini;

public record GeminiPart(
        String text,
        GeminiFunctionCall functionCall,
        GeminiFunctionResponse functionResponse,
        String thoughtSignature
) {

    public static GeminiPart ofText(String text) {
        return new GeminiPart(text, null, null, null);
    }

    public static GeminiPart ofFunctionCall(GeminiFunctionCall functionCall, String thoughtSignature) {
        return new GeminiPart(null, functionCall, null, thoughtSignature);
    }

    public static GeminiPart ofFunctionResponse(GeminiFunctionResponse functionResponse) {
        return new GeminiPart(null, null, functionResponse, null);
    }
}
