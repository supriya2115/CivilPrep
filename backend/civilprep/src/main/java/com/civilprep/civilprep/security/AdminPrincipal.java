package com.civilprep.civilprep.security;

import java.io.Serializable;

public record AdminPrincipal(String email) implements Serializable {
}
