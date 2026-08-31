package com.finpilot.ai;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.finpilot.ai.gemini.GeminiContent;
import com.finpilot.ai.gemini.GeminiFunctionCall;
import com.finpilot.ai.gemini.GeminiFunctionDeclaration;
import com.finpilot.ai.gemini.GeminiFunctionResponse;
import com.finpilot.ai.gemini.GeminiPart;
import com.finpilot.ai.gemini.GeminiRequest;
import com.finpilot.ai.gemini.GeminiResponse;
import com.finpilot.ai.gemini.GeminiTool;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Talks to Gemini's REST generateContent endpoint directly (RestClient +
 * Jackson, both already on the classpath) rather than pulling in a Gemini
 * SDK - CLAUDE.md names "Google Gemini API" but not a specific Java client
 * library, so this keeps the dependency list unchanged and gives full
 * control over the function-calling request/response shape.
 */
@Component
public class GeminiProvider implements AiProvider {

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta";

    private final RestClient restClient;
    private final GeminiProperties properties;

    public GeminiProvider(GeminiProperties properties) {
        this.properties = properties;

        ObjectMapper objectMapper = new ObjectMapper();
        objectMapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        // Gemini's API adds fields over time (e.g. functionCall.id for parallel-call
        // correlation, added after this was first written) - don't hard-fail on them.
        objectMapper.configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

        this.restClient = RestClient.builder()
                .baseUrl(BASE_URL)
                .defaultHeader("x-goog-api-key", properties.apiKey())
                .messageConverters(converters -> {
                    converters.clear();
                    converters.add(new MappingJackson2HttpMessageConverter(objectMapper));
                })
                .build();
    }

    @Override
    public AiResponse chat(List<ChatMessage> conversation, List<ToolDefinition> tools) {
        GeminiRequest request = new GeminiRequest(toContents(conversation), toTools(tools));

        GeminiResponse response = restClient.post()
                .uri("/models/{model}:generateContent", properties.model())
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(GeminiResponse.class);

        return toAiResponse(response);
    }

    private List<GeminiContent> toContents(List<ChatMessage> conversation) {
        List<GeminiContent> contents = new ArrayList<>();
        for (ChatMessage message : conversation) {
            contents.add(switch (message.role()) {
                case USER -> {
                    List<GeminiPart> parts = new ArrayList<>();
                    if (message.imageBase64() != null) {
                        parts.add(GeminiPart.ofInlineData(new com.finpilot.ai.gemini.GeminiInlineData(message.imageMimeType(), message.imageBase64())));
                    }
                    if (message.text() != null && !message.text().isBlank()) {
                        parts.add(GeminiPart.ofText(message.text()));
                    }
                    yield new GeminiContent("user", parts);
                }
                case MODEL -> (message.toolCalls() != null && !message.toolCalls().isEmpty())
                        ? new GeminiContent("model", message.toolCalls().stream()
                        .map(call -> GeminiPart.ofFunctionCall(
                                new GeminiFunctionCall(call.id(), call.name(), call.arguments()), call.thoughtSignature()))
                        .toList())
                        : new GeminiContent("model", List.of(GeminiPart.ofText(message.text())));
                case TOOL -> new GeminiContent("function", message.toolResults().stream()
                        .map(result -> GeminiPart.ofFunctionResponse(
                                new GeminiFunctionResponse(result.id(), result.name(), asResponseMap(result.result()))))
                        .toList());
            });
        }
        return contents;
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asResponseMap(Object result) {
        if (result instanceof Map) {
            return (Map<String, Object>) result;
        }
        return Map.of("result", String.valueOf(result));
    }

    private List<GeminiTool> toTools(List<ToolDefinition> tools) {
        if (tools == null || tools.isEmpty()) {
            return List.of();
        }
        List<GeminiFunctionDeclaration> declarations = tools.stream()
                .map(t -> new GeminiFunctionDeclaration(t.name(), t.description(), t.parametersSchema()))
                .toList();
        return List.of(new GeminiTool(declarations));
    }

    private AiResponse toAiResponse(GeminiResponse response) {
        if (response == null || response.candidates() == null || response.candidates().isEmpty()) {
            throw new IllegalStateException("Gemini returned no candidates");
        }

        GeminiContent content = response.candidates().get(0).content();
        StringBuilder text = new StringBuilder();
        List<ToolCall> toolCalls = new ArrayList<>();

        if (content != null && content.parts() != null) {
            for (GeminiPart part : content.parts()) {
                if (part.text() != null) {
                    text.append(part.text());
                }
                if (part.functionCall() != null) {
                    toolCalls.add(new ToolCall(part.functionCall().id(), part.functionCall().name(),
                            part.functionCall().args(), part.thoughtSignature()));
                }
            }
        }

        return new AiResponse(text.toString(), toolCalls);
    }
}
