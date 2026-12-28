package com.civilprep.civilprep.dto;

import com.civilprep.civilprep.entity.MockTestAttempt;

import java.time.LocalDateTime;
import java.util.List;

public record MockTestAttemptDetailResponse(
        Long id,
        Long testId,
        String testTitle,
        int totalQuestions,
        int correctAnswers,
        int wrongAnswers,
        int unanswered,
        int score,
        int percentage,
        LocalDateTime submittedAt,
        List<MockAttemptAnswerReviewResponse> answers
) {

    public static MockTestAttemptDetailResponse from(
            MockTestAttempt attempt,
            List<MockAttemptAnswerReviewResponse> answers
    ) {
        return new MockTestAttemptDetailResponse(
                attempt.getId(),
                attempt.getMockTest().getId(),
                attempt.getMockTest().getTitle(),
                attempt.getTotalQuestions(),
                attempt.getCorrectAnswers(),
                attempt.getWrongAnswers(),
                attempt.getUnanswered(),
                attempt.getScore(),
                attempt.getPercentage(),
                attempt.getSubmittedAt(),
                answers
        );
    }
}
