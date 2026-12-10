package com.kaamsetu.security;

import com.kaamsetu.user.Role;

// Authenticated user identity stored inside SecurityContextHolder by JwtAuthFilter.
public record AuthPrincipal(Long id, Role role) {
}
