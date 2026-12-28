package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public class StudyTaskRequest {

    @NotBlank(message = "Task title is required.")
    @Size(max = 100, message = "Task title must be 100 characters or fewer.")
    private String title;

    @Size(max = 100, message = "Subject must be 100 characters or fewer.")
    private String subject;

    @NotNull(message = "Task date is required.")
    private LocalDate date;

    @NotNull(message = "Estimated hours are required.")
    @DecimalMin(value = "0.25", message = "Estimated hours must be at least 0.25.")
    @DecimalMax(value = "12.00", message = "Estimated hours cannot exceed 12.")
    @Digits(integer = 2, fraction = 2, message = "Estimated hours must use at most two decimal places.")
    private BigDecimal hours;

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public BigDecimal getHours() {
        return hours;
    }

    public void setHours(BigDecimal hours) {
        this.hours = hours;
    }
}
