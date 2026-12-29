package com.kaamsetu.security;

import com.kaamsetu.common.ErrorCode;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

// Validates Bearer JWT tokens, checks live user existence and block status, and sets SecurityContext.
public class JwtAuthFilter extends OncePerRequestFilter {

    private static final String AUTHORIZATION_HEADER = "Authorization";
    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final SecurityErrorWriter errorWriter;

    public JwtAuthFilter(
            JwtService jwtService,
            UserRepository userRepository,
            SecurityErrorWriter errorWriter) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.errorWriter = errorWriter;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        // Skip JWT validation for CORS preflight requests.
        return HttpMethod.OPTIONS.matches(request.getMethod());
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain) throws ServletException, IOException {

        String header = request.getHeader(AUTHORIZATION_HEADER);
        if (header == null || !header.startsWith(BEARER_PREFIX)) {
            // No Bearer token: let public routes pass and protected routes hit AuthenticationEntryPoint.
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(BEARER_PREFIX.length()).trim();
        if (token.isEmpty()) {
            errorWriter.write(response, ErrorCode.UNAUTHORIZED, "Invalid or expired token");
            return;
        }

        AuthPrincipal tokenPrincipal;
        try {
            tokenPrincipal = jwtService.parseAndValidate(token);
        } catch (JwtException | IllegalArgumentException ex) {
            errorWriter.write(response, ErrorCode.UNAUTHORIZED, "Invalid or expired token");
            return;
        }

        // Load user on every request so deleted or blocked users are rejected immediately.
        User user = userRepository.findById(tokenPrincipal.id()).orElse(null);
        if (user == null) {
            errorWriter.write(response, ErrorCode.UNAUTHORIZED, "Invalid or expired token");
            return;
        }
        if (user.isBlocked()) {
            errorWriter.write(response, ErrorCode.USER_BLOCKED, "Account is blocked");
            return;
        }

        AuthPrincipal principal = new AuthPrincipal(user.getId(), user.getRole());
        SimpleGrantedAuthority authority = new SimpleGrantedAuthority("ROLE_" + user.getRole().name());
        UsernamePasswordAuthenticationToken authentication =
                UsernamePasswordAuthenticationToken.authenticated(principal, null, List.of(authority));
        authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authentication);

        filterChain.doFilter(request, response);
    }
}
