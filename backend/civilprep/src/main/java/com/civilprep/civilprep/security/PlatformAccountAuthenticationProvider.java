package com.civilprep.civilprep.security;

import com.civilprep.civilprep.entity.PlatformAccount;
import com.civilprep.civilprep.service.PlatformAccountService;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import java.util.List;

public class PlatformAccountAuthenticationProvider implements AuthenticationProvider {

    private final PlatformAccountService accountService;

    public PlatformAccountAuthenticationProvider(PlatformAccountService accountService) {
        this.accountService = accountService;
    }

    @Override
    public Authentication authenticate(Authentication authentication) {
        if (!(authentication.getCredentials() instanceof String password)) {
            return null;
        }
        PlatformAccount account = accountService.authenticate(authentication.getName(), password);
        PlatformAccountPrincipal principal = new PlatformAccountPrincipal(
                account.getId(),
                account.getEmail(),
                account.getFullName(),
                account.getRole().name(),
                account.getLibraryId()
        );

        return new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + account.getRole().name()))
        );
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }
}
