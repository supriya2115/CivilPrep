package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.LibraryRegistrationRequest;
import com.civilprep.civilprep.dto.LibrarySeatRequest;
import com.civilprep.civilprep.dto.LibrarySeatResponse;
import com.civilprep.civilprep.dto.SeatActiveRequest;
import com.civilprep.civilprep.dto.PlatformAccountResponse;
import com.civilprep.civilprep.dto.StaffAccountCreateRequest;
import com.civilprep.civilprep.dto.AccountActivationRequest;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.security.PlatformAccountPrincipal;
import com.civilprep.civilprep.service.PlatformAccountService;
import com.civilprep.civilprep.service.LibrarySeatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/owner")
public class OwnerManagementController {

    private final PlatformAccountService platformAccountService;
    private final LibrarySeatService librarySeatService;

    public OwnerManagementController(
            PlatformAccountService platformAccountService,
            LibrarySeatService librarySeatService
    ) {
        this.platformAccountService = platformAccountService;
        this.librarySeatService = librarySeatService;
    }

    @GetMapping("/me")
    public PlatformAccountResponse getCurrentOwner(
            @AuthenticationPrincipal PlatformAccountPrincipal owner
    ) {
        return platformAccountService.getAccount(owner.id());
    }

    @GetMapping("/libraries")
    public List<Library> getOwnedLibraries(
            @AuthenticationPrincipal PlatformAccountPrincipal owner
    ) {
        return platformAccountService.getOwnerLibraries(owner.id());
    }

    @PutMapping("/libraries/{libraryId}")
    public Library updateLibrary(
            @PathVariable Long libraryId,
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @Valid @RequestBody LibraryRegistrationRequest request
    ) {
        return platformAccountService.updateOwnedLibrary(owner.id(), libraryId, request);
    }

    @GetMapping("/libraries/{libraryId}/seats")
    public List<LibrarySeatResponse> getSeats(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long libraryId
    ) {
        return librarySeatService.getSeatsForOwner(owner.id(), libraryId);
    }

    @PostMapping("/libraries/{libraryId}/seats")
    public ResponseEntity<LibrarySeatResponse> addSeat(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long libraryId,
            @Valid @RequestBody LibrarySeatRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(librarySeatService.addSeatForOwner(owner.id(), libraryId, request));
    }

    @PatchMapping("/seats/{seatId}/active")
    public ResponseEntity<Void> setSeatActive(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long seatId,
            @Valid @RequestBody SeatActiveRequest request
    ) {
        librarySeatService.setSeatActiveForOwner(owner.id(), seatId, request.getActive());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/staff")
    public List<PlatformAccountResponse> getStaff(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @RequestParam Long libraryId
    ) {
        return platformAccountService.getStaff(owner.id(), libraryId);
    }

    @PostMapping("/staff")
    public ResponseEntity<PlatformAccountResponse> createStaff(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @Valid @RequestBody StaffAccountCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(platformAccountService.createStaff(owner.id(), request));
    }

    @PatchMapping("/staff/{staffId}/active")
    public ResponseEntity<Void> setStaffActive(
            @AuthenticationPrincipal PlatformAccountPrincipal owner,
            @PathVariable Long staffId,
            @Valid @RequestBody AccountActivationRequest request
    ) {
        platformAccountService.setStaffActive(owner.id(), staffId, request.getActive());
        return ResponseEntity.noContent().build();
    }
}
