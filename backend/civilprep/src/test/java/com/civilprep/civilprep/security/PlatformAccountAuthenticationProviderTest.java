package com.civilprep.civilprep.security;

import com.civilprep.civilprep.entity.PlatformAccount;
import com.civilprep.civilprep.entity.PlatformRole;
import com.civilprep.civilprep.service.PlatformAccountService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PlatformAccountAuthenticationProviderTest {

    @Mock
    private PlatformAccountService accountService;

    @Test
    void authenticatedAccountReceivesItsDatabaseRole() {
        PlatformAccount account = new PlatformAccount();
        account.setEmail("owner@example.com");
        account.setFullName("Library Owner");
        account.setRole(PlatformRole.OWNER);
        account.setLibraryId(12L);
        when(accountService.authenticate("owner@example.com", "password"))
                .thenReturn(account);

        var result = new PlatformAccountAuthenticationProvider(accountService)
                .authenticate(new UsernamePasswordAuthenticationToken(
                        "owner@example.com",
                        "password"
                ));

        assertEquals(
                new SimpleGrantedAuthority("ROLE_OWNER"),
                result.getAuthorities().iterator().next()
        );
        assertEquals(
                12L,
                ((PlatformAccountPrincipal) result.getPrincipal()).libraryId()
        );
    }
}
