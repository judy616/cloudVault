package com.cloudvault.dto;

import java.time.Instant;

public record FileResponse(
        Long id,
        String fileName,
        String originalName,
        String contentType,
        Long fileSize,
        Instant uploadedAt
) {
}
