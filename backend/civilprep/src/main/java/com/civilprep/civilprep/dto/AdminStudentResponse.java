package com.civilprep.civilprep.dto;

import java.time.LocalDateTime;

public record AdminStudentResponse(
        Long id,
        String fullName,
        String email,
        String phoneNumber,
        String city,
        String exam,
        LocalDateTime createdAt
) {
}
