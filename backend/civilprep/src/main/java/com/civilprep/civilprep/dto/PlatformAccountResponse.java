package com.civilprep.civilprep.dto;

import java.time.LocalDateTime;

public record PlatformAccountResponse(
        Long id,
        String email,
        String fullName,
        String role,
        Long libraryId,
        boolean active,
        LocalDateTime createdAt
) {
}
