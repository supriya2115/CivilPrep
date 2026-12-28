package com.civilprep.civilprep.dto;

public record MockAttemptOptionReviewResponse(
        Long id,
        String text,
        boolean selected,
        boolean correct
) {
}
