package com.finpilot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        // Allow blank message ONLY if an image is provided. We'll handle full verification in the controller or service.
        @Size(max = 1000, message = "Message must not exceed 1000 characters")
        String message,
        
        String imageBase64,
        String imageMimeType
) {}
