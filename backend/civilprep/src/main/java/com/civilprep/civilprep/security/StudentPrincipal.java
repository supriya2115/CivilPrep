package com.civilprep.civilprep.security;

import java.io.Serializable;

public record StudentPrincipal(Long id, String fullName, String email) implements Serializable {
}
