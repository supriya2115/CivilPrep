package com.civilprep.civilprep.dto;

import java.time.LocalDateTime;

public class StudentProfileResponse {

    private Long id;
    private String fullName;
    private String email;
    private String city;
    private String exam;
    private String phoneNumber;
    private LocalDateTime createdAt;

    public StudentProfileResponse(
            Long id,
            String fullName,
            String email,
            String city,
            String exam,
            String phoneNumber,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.city = city;
        this.exam = exam;
        this.phoneNumber = phoneNumber;
        this.createdAt = createdAt;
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

    public String getCity() {
        return city;
    }

    public String getExam() {
        return exam;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}