package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.AdminBookingResponse;
import com.civilprep.civilprep.dto.AdminDashboardStatsResponse;
import com.civilprep.civilprep.dto.AdminStudentResponse;
import com.civilprep.civilprep.dto.AccountActivationRequest;
import com.civilprep.civilprep.dto.PlatformAccountCreateRequest;
import com.civilprep.civilprep.dto.PlatformAccountResponse;
import com.civilprep.civilprep.entity.Library;
import com.civilprep.civilprep.dto.StudentLoginRequest;
import com.civilprep.civilprep.exception.InvalidCredentialsException;
import com.civilprep.civilprep.security.AdminPrincipal;
import com.civilprep.civilprep.security.PlatformAccountPrincipal;
import com.civilprep.civilprep.security.SecuritySessionService;
import com.civilprep.civilprep.service.PlatformAccountService;
import com.civilprep.civilprep.service.AdminDashboardService;
import com.civilprep.civilprep.service.LibraryService;
import com.civilprep.civilprep.service.SeatBookingService;
import com.civilprep.civilprep.service.StudentService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;
import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AuthenticationManager authenticationManager;
    private final SecuritySessionService securitySessionService;
    private final StudentService studentService;
    private final SeatBookingService seatBookingService;
    private final PlatformAccountService platformAccountService;
    private final AdminDashboardService adminDashboardService;
    private final LibraryService libraryService;

    public AdminController(
            @Qualifier("adminAuthenticationManager") AuthenticationManager authenticationManager,
            SecuritySessionService securitySessionService,
            StudentService studentService,
            SeatBookingService seatBookingService,
            PlatformAccountService platformAccountService,
            AdminDashboardService adminDashboardService,
            LibraryService libraryService
    ) {
        this.authenticationManager = authenticationManager;
        this.securitySessionService = securitySessionService;
        this.studentService = studentService;
        this.seatBookingService = seatBookingService;
        this.platformAccountService = platformAccountService;
        this.adminDashboardService = adminDashboardService;
        this.libraryService = libraryService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(
            @Valid @RequestBody StudentLoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        Authentication authentication;
        try {
            authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(
                            request.getEmail(),
                            request.getPassword()
                    )
            );
        } catch (AuthenticationException exception) {
            throw new InvalidCredentialsException("Invalid email or password.");
        }

        securitySessionService.establishSession(
                authentication,
                httpRequest,
                httpResponse
        );

        AdminPrincipal admin = (AdminPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(Map.of("email", admin.email(), "role", "ADMIN"));
    }

    @GetMapping("/me")
    public Map<String, Object> currentAdmin(Authentication authentication) {
        Object principal = authentication.getPrincipal();
        if (principal instanceof PlatformAccountPrincipal account) {
            return Map.of(
                    "email", account.email(),
                    "role", account.role(),
                    "databaseBacked", true
            );
        }
        AdminPrincipal admin = (AdminPrincipal) principal;
        return Map.of("email", admin.email(), "role", "ADMIN", "databaseBacked", false);
    }

    @GetMapping("/accounts")
    public List<PlatformAccountResponse> getAdmins() {
        return platformAccountService.getAdmins();
    }

    @GetMapping("/stats")
    public AdminDashboardStatsResponse getDashboardStats() {
        return adminDashboardService.getStats();
    }

    @GetMapping("/libraries")
    public List<Library> getLibraries() {
        return libraryService.getAllLibrariesForAdmin();
    }

    @PostMapping("/accounts")
    public ResponseEntity<PlatformAccountResponse> createAdmin(
            @Valid @RequestBody PlatformAccountCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(platformAccountService.createAdmin(request));
    }

    @PatchMapping("/accounts/{accountId}/active")
    public ResponseEntity<Void> setAdminActive(
            @PathVariable Long accountId,
            @Valid @RequestBody AccountActivationRequest request,
            @AuthenticationPrincipal PlatformAccountPrincipal actor
    ) {
        platformAccountService.setAdminActive(accountId, request.getActive(), actor.id());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/students")
    public List<AdminStudentResponse> getStudents() {
        return studentService.getAllStudentsForAdmin();
    }

    @GetMapping("/bookings")
    public List<AdminBookingResponse> getBookings() {
        return seatBookingService.getAllBookingsForAdmin();
    }

    @PostMapping("/bookings/{bookingId}/cancel")
    public ResponseEntity<Void> cancelBooking(@PathVariable Long bookingId) {
        seatBookingService.cancelBookingAsAdmin(bookingId);
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
