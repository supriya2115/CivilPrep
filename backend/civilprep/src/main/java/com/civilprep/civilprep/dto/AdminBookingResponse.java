package com.civilprep.civilprep.dto;

import java.time.LocalDate;

public record AdminBookingResponse(
        Long id,
        Long studentId,
        String studentName,
        String studentEmail,
        String libraryName,
        String seatNumber,
        LocalDate bookingDate,
        String timeSlot,
        String status
) {
}
