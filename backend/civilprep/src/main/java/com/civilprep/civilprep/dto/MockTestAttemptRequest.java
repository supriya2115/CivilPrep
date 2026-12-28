package com.civilprep.civilprep.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.List;

public record MockTestAttemptRequest(
        @NotNull(message = "Answers are required.")
        @Size(max = 100, message = "Too many answers were submitted.")
        List<@NotNull @Valid MockTestAnswerRequest> answers
) {
}
