package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.NotNull;

public class StudyTaskCompletionRequest {

    @NotNull(message = "Completion status is required.")
    private Boolean completed;

    public Boolean getCompleted() {
        return completed;
    }

    public void setCompleted(Boolean completed) {
        this.completed = completed;
    }
}
