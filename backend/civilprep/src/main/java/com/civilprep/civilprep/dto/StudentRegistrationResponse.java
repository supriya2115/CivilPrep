package com.civilprep.civilprep.dto;

import java.time.LocalDateTime;

public class StudentRegistrationResponse {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String phoneNumber;
    private final LocalDateTime createdAt;
    private final String message;

    public StudentRegistrationResponse(
            Long id,
            String fullName,
            String email,
            String phoneNumber,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phoneNumber = phoneNumber;
        this.createdAt = createdAt;
        this.message = "Student registered successfully.";
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public String getMessage() {
        return message;
    }
}
