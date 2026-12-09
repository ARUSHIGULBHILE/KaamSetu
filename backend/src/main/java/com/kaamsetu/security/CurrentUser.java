package com.kaamsetu.security;

import com.kaamsetu.user.Role;
import org.springframework.stereotype.Component;

/*
 * ============================================================================
 * STUB COMPONENT — FOR TEAM DEVELOPMENT ONLY
 * Prompt 10 replaces the inside of id() and role() to read from the
 * authenticated SecurityContext, and MUST keep these exact two method
 * signatures:
 *     public Long id()
 *     public Role role()
 * ============================================================================
 */
@Component
public class CurrentUser {

    public Long id() {
        return 1L;
    }

    public Role role() {
        return Role.EMPLOYER;
    }
}
