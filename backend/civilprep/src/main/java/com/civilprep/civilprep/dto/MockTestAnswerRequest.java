package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.NotNull;

public record MockTestAnswerRequest(
        @NotNull(message = "Question ID is required.")
        Long questionId,
        Long selectedOptionId
) {
}
