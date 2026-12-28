package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public class LibraryApprovalRequest {

    @NotBlank
    @Pattern(regexp = "APPROVED|REJECTED", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String status;

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
