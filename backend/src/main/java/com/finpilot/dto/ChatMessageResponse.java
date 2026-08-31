package com.finpilot.dto;

import java.time.OffsetDateTime;

public record ChatMessageResponse(
        Long id,
        String role,
        String message,
        String imageBase64,
        String imageMimeType,
        OffsetDateTime createdAt
) {}
