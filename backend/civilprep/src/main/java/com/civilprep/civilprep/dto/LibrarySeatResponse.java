package com.civilprep.civilprep.dto;

public record LibrarySeatResponse(
        Long id,
        String seatNumber,
        String seatType,
        boolean active,
        boolean available
) {
}
