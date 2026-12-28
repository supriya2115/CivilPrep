package com.civilprep.civilprep.dto;

import java.util.List;

public record MockQuestionResponse(
        Long id,
        String text,
        List<MockQuestionOptionResponse> options
) {
}
