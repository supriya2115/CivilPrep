package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.LibrarySeatRequest;
import com.civilprep.civilprep.dto.LibrarySeatResponse;
import com.civilprep.civilprep.dto.SeatActiveRequest;
import com.civilprep.civilprep.service.LibrarySeatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/admin/libraries")
public class AdminLibraryInventoryController {

    private final LibrarySeatService librarySeatService;

    public AdminLibraryInventoryController(LibrarySeatService librarySeatService) {
        this.librarySeatService = librarySeatService;
    }

    @GetMapping("/{libraryId}/seats")
    public List<LibrarySeatResponse> getSeats(@PathVariable Long libraryId) {
        return librarySeatService.getSeatsForAdmin(libraryId);
    }

    @PostMapping("/{libraryId}/seats")
    public ResponseEntity<LibrarySeatResponse> addSeat(
            @PathVariable Long libraryId,
            @Valid @RequestBody LibrarySeatRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(librarySeatService.addSeatForAdmin(libraryId, request));
    }

    @PatchMapping("/seats/{seatId}/active")
    public ResponseEntity<Void> setSeatActive(
            @PathVariable Long seatId,
            @Valid @RequestBody SeatActiveRequest request
    ) {
        librarySeatService.setSeatActiveForAdmin(seatId, request.getActive());
        return ResponseEntity.noContent().build();
    }
}
