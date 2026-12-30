package com.rentwheels.auth.security;

import java.security.Principal;

public record UserPrincipal(Long userId, String email, String role, String fullName) implements Principal {
    @Override
    public String getName() {
        return email;
    }
}
