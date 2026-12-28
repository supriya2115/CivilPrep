
package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.SeatBookingRequest;
import com.civilprep.civilprep.dto.SeatBookingResponse;
import com.civilprep.civilprep.security.StudentPrincipal;
import com.civilprep.civilprep.service.SeatBookingService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import com.civilprep.civilprep.dto.SeatBookingResponse;

@RestController
@RequestMapping("/api/bookings")
public class SeatBookingController {

    private final SeatBookingService seatBookingService;

    public SeatBookingController(SeatBookingService seatBookingService) {
        this.seatBookingService = seatBookingService;
    }

    @PostMapping
    public ResponseEntity<SeatBookingResponse> createBooking(
            @AuthenticationPrincipal StudentPrincipal student,
            @Valid @RequestBody SeatBookingRequest request) {

        SeatBookingResponse response =
                seatBookingService.createBooking(student.id(), request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
    @GetMapping
public ResponseEntity<List<String>> getBookedSeats(
        @RequestParam Long libraryId,
        @RequestParam LocalDate bookingDate,
        @RequestParam String timeSlot) {

    List<String> bookedSeats = seatBookingService.getBookedSeats(
            libraryId,
            bookingDate,
            timeSlot
    );

    return ResponseEntity.ok(bookedSeats);
}
@GetMapping("/mine")
public ResponseEntity<List<SeatBookingResponse>> getMyBookings(
        @AuthenticationPrincipal StudentPrincipal student) {

    return ResponseEntity.ok(seatBookingService.getStudentBookings(student.id()));
}

@GetMapping("/student/{studentId}")
public ResponseEntity<List<SeatBookingResponse>> getStudentBookings(
        @PathVariable Long studentId,
        @AuthenticationPrincipal StudentPrincipal student) {

    if (!studentId.equals(student.id())) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
    }

    List<SeatBookingResponse> bookings =
            seatBookingService.getStudentBookings(student.id());

    return ResponseEntity.ok(bookings);
}

@DeleteMapping("/{bookingId}")
public ResponseEntity<Void> cancelBooking(
        @PathVariable Long bookingId,
        @AuthenticationPrincipal StudentPrincipal student) {
    seatBookingService.cancelBooking(student.id(), bookingId);
    return ResponseEntity.noContent().build();
}
}

