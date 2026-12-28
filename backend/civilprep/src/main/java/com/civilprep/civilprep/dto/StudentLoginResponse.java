package com.civilprep.civilprep.dto;

public class StudentLoginResponse {

    private final Long id;
    private final String fullName;
    private final String email;
    private final String message;

    public StudentLoginResponse(Long id, String fullName, String email) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.message = "Login successful.";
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

    public String getMessage() {
        return message;
    }
}
