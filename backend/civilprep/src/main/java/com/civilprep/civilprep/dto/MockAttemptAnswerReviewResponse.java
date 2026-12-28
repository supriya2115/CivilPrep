package com.civilprep.civilprep.dto;

import java.util.List;

public record MockAttemptAnswerReviewResponse(
        Long questionId,
        String questionText,
        List<MockAttemptOptionReviewResponse> options,
        boolean unanswered
) {
}
