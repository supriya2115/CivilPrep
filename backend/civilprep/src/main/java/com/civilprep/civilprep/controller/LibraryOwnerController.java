package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.LibraryOwnerRegistrationRequest;
import com.civilprep.civilprep.dto.LibraryOwnerRegistrationResponse;
import com.civilprep.civilprep.security.PlatformAccountPrincipal;
import com.civilprep.civilprep.service.PlatformAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/library-owners")
public class LibraryOwnerController {

    private final PlatformAccountService platformAccountService;

    public LibraryOwnerController(PlatformAccountService platformAccountService) {
        this.platformAccountService = platformAccountService;
    }

    @PostMapping("/register")
    public ResponseEntity<LibraryOwnerRegistrationResponse> registerOwner(
            @Valid @RequestBody LibraryOwnerRegistrationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(platformAccountService.registerLibraryOwner(request));
    }
}
