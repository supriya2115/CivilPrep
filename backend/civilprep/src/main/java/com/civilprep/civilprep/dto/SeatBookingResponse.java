
package com.civilprep.civilprep.dto;

import java.time.LocalDate;

public class SeatBookingResponse {

    private Long id;
    private Long studentId;
    private Long libraryId;
    private String libraryName;
    private String seatNumber;
    private LocalDate bookingDate;
    private String timeSlot;
    private String status;
    private String message;

    public SeatBookingResponse(
            Long id,
            Long studentId,
            Long libraryId,
            String libraryName,
            String seatNumber,
            LocalDate bookingDate,
            String timeSlot,
            String status,
            String message) {

        this.id = id;
        this.studentId = studentId;
        this.libraryId = libraryId;
        this.libraryName = libraryName;
        this.seatNumber = seatNumber;
        this.bookingDate = bookingDate;
        this.timeSlot = timeSlot;
        this.status = status;
        this.message = message;
    }

    public Long getId() { return id; }
    public Long getStudentId() { return studentId; }
    public Long getLibraryId() { return libraryId; }
    public String getLibraryName() { return libraryName; }
    public String getSeatNumber() { return seatNumber; }
    public LocalDate getBookingDate() { return bookingDate; }
    public String getTimeSlot() { return timeSlot; }
    public String getStatus() { return status; }
    public String getMessage() { return message; }
}
