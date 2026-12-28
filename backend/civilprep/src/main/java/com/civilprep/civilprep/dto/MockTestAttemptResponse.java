package com.civilprep.civilprep.dto;

import com.civilprep.civilprep.entity.MockTestAttempt;

import java.time.LocalDateTime;

public record MockTestAttemptResponse(
        Long id,
        Long testId,
        String testTitle,
        int totalQuestions,
        int correctAnswers,
        int wrongAnswers,
        int unanswered,
        int score,
        int percentage,
        LocalDateTime submittedAt
) {

    public static MockTestAttemptResponse from(MockTestAttempt attempt) {
        return new MockTestAttemptResponse(
                attempt.getId(),
                attempt.getMockTest().getId(),
                attempt.getMockTest().getTitle(),
                attempt.getTotalQuestions(),
                attempt.getCorrectAnswers(),
                attempt.getWrongAnswers(),
                attempt.getUnanswered(),
                attempt.getScore(),
                attempt.getPercentage(),
                attempt.getSubmittedAt()
        );
    }
}
