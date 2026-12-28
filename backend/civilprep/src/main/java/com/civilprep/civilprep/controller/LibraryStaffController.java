package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.AdminBookingResponse;
import com.civilprep.civilprep.dto.SeatActiveRequest;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.security.PlatformAccountPrincipal;
import com.civilprep.civilprep.service.LibrarySeatService;
import com.civilprep.civilprep.service.PlatformAccountService;
import com.civilprep.civilprep.service.SeatBookingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;

import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/staff")
public class LibraryStaffController {

    private final PlatformAccountService platformAccountService;
    private final SeatBookingService seatBookingService;
    private final LibrarySeatService librarySeatService;

    public LibraryStaffController(
            PlatformAccountService platformAccountService,
            SeatBookingService seatBookingService,
            LibrarySeatService librarySeatService
    ) {
        this.platformAccountService = platformAccountService;
        this.seatBookingService = seatBookingService;
        this.librarySeatService = librarySeatService;
    }

    @GetMapping("/me/library")
    public Library getAssignedLibrary(
            @AuthenticationPrincipal PlatformAccountPrincipal staff
    ) {
        return platformAccountService.getStaffLibrary(staff.id());
    }

    @GetMapping("/bookings")
    public List<AdminBookingResponse> getBookings(
            @AuthenticationPrincipal PlatformAccountPrincipal staff
    ) {
        Library library = platformAccountService.getStaffLibrary(staff.id());
        return seatBookingService.getLibraryBookings(library.getId());
    }

    @GetMapping("/seats")
    public List<com.civilprep.civilprep.dto.LibrarySeatResponse> getSeats(
            @AuthenticationPrincipal PlatformAccountPrincipal staff
    ) {
        Library library = platformAccountService.getStaffLibrary(staff.id());
        return librarySeatService.getSeatsForAdmin(library.getId());
    }

    @PostMapping("/bookings/{bookingId}/cancel")
    public ResponseEntity<Void> cancelBooking(
            @AuthenticationPrincipal PlatformAccountPrincipal staff,
            @PathVariable Long bookingId
    ) {
        Library library = platformAccountService.getStaffLibrary(staff.id());
        seatBookingService.cancelBookingAsLibraryStaff(library.getId(), bookingId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/seats/{seatId}/active")
    public ResponseEntity<Void> setSeatActive(
            @AuthenticationPrincipal PlatformAccountPrincipal staff,
            @PathVariable Long seatId,
            @Valid @RequestBody SeatActiveRequest request
    ) {
        librarySeatService.setSeatActiveForStaff(staff.id(), seatId, request.getActive());
        return ResponseEntity.noContent().build();
    }
}
