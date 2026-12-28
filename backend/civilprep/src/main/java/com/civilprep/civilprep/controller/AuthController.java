package com.civilprep.civilprep.controller;

import com.civilprep.civilprep.dto.PasswordResetCompletionRequest;
import com.civilprep.civilprep.dto.PasswordResetRequest;
import com.civilprep.civilprep.dto.PlatformLoginRequest;
import com.civilprep.civilprep.dto.PlatformLoginResponse;
import com.civilprep.civilprep.exception.InvalidCredentialsException;
import com.civilprep.civilprep.security.PlatformAccountPrincipal;
import com.civilprep.civilprep.security.SecuritySessionService;
import com.civilprep.civilprep.service.PasswordRecoveryService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final PasswordRecoveryService passwordRecoveryService;
    private final AuthenticationManager platformAuthenticationManager;
    private final SecuritySessionService securitySessionService;

    public AuthController(
            PasswordRecoveryService passwordRecoveryService,
            @Qualifier("platformAccountAuthenticationManager")
            AuthenticationManager platformAuthenticationManager,
            SecuritySessionService securitySessionService
    ) {
        this.passwordRecoveryService = passwordRecoveryService;
        this.platformAuthenticationManager = platformAuthenticationManager;
        this.securitySessionService = securitySessionService;
    }

    @PostMapping("/platform-login")
    public ResponseEntity<PlatformLoginResponse> platformLogin(
            @Valid @RequestBody PlatformLoginRequest request,
            HttpServletRequest httpRequest,
            HttpServletResponse httpResponse
    ) {
        Authentication authentication;
        try {
            authentication = platformAuthenticationManager.authenticate(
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
        PlatformAccountPrincipal account =
                (PlatformAccountPrincipal) authentication.getPrincipal();
        return ResponseEntity.ok(new PlatformLoginResponse(
                account.id(),
                account.email(),
                account.fullName(),
                account.role(),
                account.libraryId()
        ));
    }

    @GetMapping("/csrf")
    public Map<String, String> csrfToken(CsrfToken csrfToken) {
        return Map.of("token", csrfToken.getToken());
    }

    @PostMapping("/password-reset-requests")
    public ResponseEntity<Map<String, String>> requestPasswordReset(
            @Valid @RequestBody PasswordResetRequest request
    ) {
        passwordRecoveryService.requestPasswordReset(request.getEmail());
        return ResponseEntity.accepted().body(Map.of(
                "message",
                "If an account exists for that email, a reset link will be sent."
        ));
    }

    @PostMapping("/password-resets")
    public ResponseEntity<Map<String, String>> completePasswordReset(
            @Valid @RequestBody PasswordResetCompletionRequest request
    ) {
        passwordRecoveryService.completePasswordReset(
                request.getToken(),
                request.getNewPassword()
        );
        return ResponseEntity.ok(Map.of("message", "Password reset successfully."));
    }
}
