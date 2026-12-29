package com.kaamsetu.security;

import com.kaamsetu.user.UserRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

// Stateless JWT security rules matching docs/api-contract.md.
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    private final JwtService jwtService;
    private final UserRepository userRepository;
    private final SecurityErrorWriter errorWriter;
    private final RestAuthenticationEntryPoint authenticationEntryPoint;
    private final RestAccessDeniedHandler accessDeniedHandler;

    public SecurityConfig(
            JwtService jwtService,
            UserRepository userRepository,
            SecurityErrorWriter errorWriter,
            RestAuthenticationEntryPoint authenticationEntryPoint,
            RestAccessDeniedHandler accessDeniedHandler) {
        this.jwtService = jwtService;
        this.userRepository = userRepository;
        this.errorWriter = errorWriter;
        this.authenticationEntryPoint = authenticationEntryPoint;
        this.accessDeniedHandler = accessDeniedHandler;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        // Instantiate filter directly so Spring Boot only runs it inside SecurityFilterChain.
        JwtAuthFilter jwtAuthFilter = new JwtAuthFilter(jwtService, userRepository, errorWriter);

        return http
                // Token-based API with no cookies or server sessions.
                .cors(Customizer.withDefaults())
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                // Return unified ApiError JSON for 401 and 403 responses.
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(authenticationEntryPoint)
                        .accessDeniedHandler(accessDeniedHandler))
                .authorizeHttpRequests(auth -> auth
                        // Allow browser CORS preflight requests on all routes.
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()

                        // Public routes: health check, register, and login.
                        .requestMatchers(HttpMethod.GET, "/api/health").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()

                        // Admin-only routes.
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")

                        // Employer-only routes (GET /api/jobs/mine comes before generic GET /api/jobs/{id}).
                        .requestMatchers(HttpMethod.POST, "/api/jobs").hasRole("EMPLOYER")
                        .requestMatchers(HttpMethod.GET, "/api/jobs/mine").hasRole("EMPLOYER")
                        .requestMatchers(HttpMethod.PUT, "/api/jobs/*").hasRole("EMPLOYER")
                        .requestMatchers(HttpMethod.POST, "/api/jobs/*/cancel", "/api/jobs/*/complete").hasRole("EMPLOYER")
                        .requestMatchers(HttpMethod.GET, "/api/jobs/*/applications").hasRole("EMPLOYER")
                        .requestMatchers(HttpMethod.PUT, "/api/applications/*/status").hasRole("EMPLOYER")

                        // Worker-only routes.
                        .requestMatchers(HttpMethod.GET, "/api/jobs").hasRole("WORKER")
                        .requestMatchers(HttpMethod.POST, "/api/jobs/*/applications").hasRole("WORKER")
                        .requestMatchers(HttpMethod.GET, "/api/applications/mine").hasRole("WORKER")
                        .requestMatchers(HttpMethod.POST, "/api/applications/*/withdraw").hasRole("WORKER")

                        // All remaining routes (including GET /api/jobs/{id}, /api/users/**, reviews, reports) require login.
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class)
                .build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("http://localhost:*", "http://127.0.0.1:*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
