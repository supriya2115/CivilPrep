package com.civilprep.civilprep.controller;
import com.civilprep.civilprep.dto.LibraryUpdateRequest;
import com.civilprep.civilprep.dto.LibraryRegistrationRequest;
import com.civilprep.civilprep.dto.LibraryApprovalRequest;
import com.civilprep.civilprep.dto.LibrarySeatResponse;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.security.PlatformAccountPrincipal;
import com.civilprep.civilprep.service.LibraryService;
import com.civilprep.civilprep.service.LibrarySeatService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import java.util.List;
import java.time.LocalDate;
@RestController
@RequestMapping("/api/libraries")
public class LibraryController {

    private final LibraryService libraryService;
    private final LibrarySeatService librarySeatService;

    public LibraryController(LibraryService libraryService, LibrarySeatService librarySeatService) {
        this.libraryService = libraryService;
        this.librarySeatService = librarySeatService;
    }

    @PostMapping
    public ResponseEntity<Library> addLibrary(
            @Valid @RequestBody LibraryRegistrationRequest request,
            @AuthenticationPrincipal PlatformAccountPrincipal reviewer
    ) {
        Library library = libraryService.addLibrary(request, reviewer.id());
        return ResponseEntity.status(HttpStatus.CREATED).body(library);
    }
    @GetMapping
public ResponseEntity<List<Library>> getAllLibraries() {
    List<Library> libraries = libraryService.getAllLibraries();
    return ResponseEntity.ok(libraries);
}
@GetMapping("/pending")
public ResponseEntity<List<Library>> getPendingLibraries() {
    return ResponseEntity.ok(libraryService.getPendingLibraries());
}

@GetMapping("/{id}/seats/availability")
public ResponseEntity<List<LibrarySeatResponse>> getSeatAvailability(
        @PathVariable Long id,
        @RequestParam LocalDate bookingDate,
        @RequestParam String timeSlot
) {
    return ResponseEntity.ok(
            librarySeatService.getAvailability(id, bookingDate, timeSlot)
    );
}

@PatchMapping("/{id}/approval")
public ResponseEntity<Library> reviewLibrary(
        @PathVariable Long id,
        @Valid @RequestBody LibraryApprovalRequest request,
        @AuthenticationPrincipal PlatformAccountPrincipal reviewer
) {
    return ResponseEntity.ok(
            libraryService.reviewLibrary(id, request.getStatus(), reviewer.id())
    );
}

@GetMapping("/{id}")
public ResponseEntity<Library> getLibraryById(@PathVariable Long id) {

    return libraryService.getLibraryById(id)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
}
@GetMapping("/search")
public ResponseEntity<List<Library>> getLibrariesByCity(
        @RequestParam String city
) {
    List<Library> libraries = libraryService.getLibrariesByCity(city);
    return ResponseEntity.ok(libraries);
}
@PutMapping("/{id}")
public ResponseEntity<Library> updateLibrary(
        @PathVariable Long id,
        @Valid @RequestBody LibraryUpdateRequest request
) {
    return libraryService.updateLibrary(id, request)
            .map(ResponseEntity::ok)
            .orElse(ResponseEntity.notFound().build());
}
@DeleteMapping("/{id}")
public ResponseEntity<Void> deleteLibrary(@PathVariable Long id) {

    boolean deleted = libraryService.deleteLibrary(id);

    if (deleted) {
        return ResponseEntity.noContent().build();
    }

    return ResponseEntity.notFound().build();
}
}
