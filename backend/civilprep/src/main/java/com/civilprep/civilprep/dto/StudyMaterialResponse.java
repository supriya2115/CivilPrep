package com.civilprep.civilprep.dto;

import java.time.LocalDateTime;

public record StudyMaterialResponse(
        Long id,
        String title,
        String description,
        String category,
        String subject,
        String topic,
        String originalFilename,
        long fileSize,
        boolean active,
        LocalDateTime createdAt
) {
}
