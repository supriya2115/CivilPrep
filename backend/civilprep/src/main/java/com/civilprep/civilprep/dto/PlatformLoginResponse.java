package com.civilprep.civilprep.dto;

public record PlatformLoginResponse(
        Long id,
        String email,
        String fullName,
        String role,
        Long libraryId
) {
}
