package com.civilprep.civilprep.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public class LibrarySeatRequest {

    @NotBlank
    @Size(max = 30)
    @Pattern(regexp = "[A-Za-z0-9-]+")
    private String seatNumber;

    @NotBlank
    @Pattern(regexp = "STANDARD|PREMIUM|ACCESSIBLE", flags = Pattern.Flag.CASE_INSENSITIVE)
    private String seatType;

    public String getSeatNumber() {
        return seatNumber;
    }

    public void setSeatNumber(String seatNumber) {
        this.seatNumber = seatNumber;
    }

    public String getSeatType() {
        return seatType;
    }

    public void setSeatType(String seatType) {
        this.seatType = seatType;
    }
}
