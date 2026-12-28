package com.civilprep.civilprep.security;

import com.civilprep.civilprep.entity.PlatformAccount;
import com.civilprep.civilprep.repository.PlatformAccountRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class PlatformAccountSessionFilter extends OncePerRequestFilter {

    private final PlatformAccountRepository accountRepository;

    public PlatformAccountSessionFilter(PlatformAccountRepository accountRepository) {
        this.accountRepository = accountRepository;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null
                && authentication.getPrincipal() instanceof PlatformAccountPrincipal principal) {
            PlatformAccount account = accountRepository.findById(principal.id()).orElse(null);
            if (account == null
                    || !account.isActive()
                    || !account.getRole().name().equals(principal.role())) {
                SecurityContextHolder.clearContext();
                var session = request.getSession(false);
                if (session != null) {
                    session.invalidate();
                }
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
        }

        filterChain.doFilter(request, response);
    }
}
