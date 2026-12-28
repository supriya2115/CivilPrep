package com.civilprep.civilprep.security;

import java.io.Serializable;

public record PlatformAccountPrincipal(
        Long id,
        String email,
        String fullName,
        String role,
        Long libraryId
) implements Serializable {
}
