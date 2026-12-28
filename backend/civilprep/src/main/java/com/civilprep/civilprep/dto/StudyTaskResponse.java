package com.civilprep.civilprep.dto;

import com.civilprep.civilprep.entity.StudyTask;

import java.math.BigDecimal;
import java.time.LocalDate;

public record StudyTaskResponse(
        Long id,
        String title,
        String subject,
        LocalDate date,
        BigDecimal hours,
        boolean completed
) {

    public static StudyTaskResponse from(StudyTask task) {
        return new StudyTaskResponse(
                task.getId(),
                task.getTitle(),
                task.getSubject(),
                task.getDate(),
                task.getHours(),
                task.isCompleted()
        );
    }
}
