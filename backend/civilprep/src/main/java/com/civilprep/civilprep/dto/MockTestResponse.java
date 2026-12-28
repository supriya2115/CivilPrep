package com.civilprep.civilprep.dto;

public record MockTestResponse(
        Long id,
        String slug,
        String title,
        int timeLimitMinutes,
        int questionCount
) {
}
