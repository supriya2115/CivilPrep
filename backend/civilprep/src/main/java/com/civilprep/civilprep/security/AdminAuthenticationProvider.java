package com.civilprep.civilprep.security;

import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Locale;

public class AdminAuthenticationProvider implements AuthenticationProvider {

    private final String adminEmail;
    private final String adminPasswordHash;
    private final PasswordEncoder passwordEncoder;

    public AdminAuthenticationProvider(
            String adminEmail,
            String adminPasswordHash,
            PasswordEncoder passwordEncoder
    ) {
        this.adminEmail = adminEmail.trim().toLowerCase(Locale.ROOT);
        this.adminPasswordHash = adminPasswordHash;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        String email = authentication.getName().trim().toLowerCase(Locale.ROOT);
        Object credentials = authentication.getCredentials();

        if (adminEmail.isEmpty()
                || adminPasswordHash == null
                || adminPasswordHash.isBlank()
                || !adminEmail.equals(email)
                || !(credentials instanceof String password)
                || !passwordEncoder.matches(password, adminPasswordHash)) {
            throw new BadCredentialsException("Invalid email or password.");
        }

        return new UsernamePasswordAuthenticationToken(
                new AdminPrincipal(adminEmail),
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
