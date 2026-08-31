package com.finpilot.ai.gemini;

public record GeminiPart(
        String text,
        GeminiInlineData inlineData,
        GeminiFunctionCall functionCall,
        GeminiFunctionResponse functionResponse,
        String thoughtSignature
) {

    public static GeminiPart ofText(String text) {
        return new GeminiPart(text, null, null, null, null);
    }

    public static GeminiPart ofInlineData(GeminiInlineData inlineData) {
        return new GeminiPart(null, inlineData, null, null, null);
    }

    public static GeminiPart ofFunctionCall(GeminiFunctionCall functionCall, String thoughtSignature) {
        return new GeminiPart(null, null, functionCall, null, thoughtSignature);
    }

    public static GeminiPart ofFunctionResponse(GeminiFunctionResponse functionResponse) {
        return new GeminiPart(null, null, null, functionResponse, null);
    }
}
