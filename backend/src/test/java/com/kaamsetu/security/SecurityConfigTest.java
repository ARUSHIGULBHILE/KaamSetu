package com.kaamsetu.security;

import com.kaamsetu.common.HealthController;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;

import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Slice test verifying JWT authentication, role rules, blocked-user rejection, and CurrentUser.
@WebMvcTest(controllers = {HealthController.class, SecurityConfigTest.DummyProtectedController.class})
@Import({
        SecurityConfig.class,
        JwtService.class,
        CurrentUser.class,
        SecurityErrorWriter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        SecurityConfigTest.DummyProtectedController.class
})
@TestPropertySource(properties = "app.jwt.secret=" + SecurityConfigTest.TEST_SECRET)
class SecurityConfigTest {

    static final String TEST_SECRET = "kaamsetu-security-slice-test-secret-32-bytes";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void healthWorksWithoutToken() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"));
    }

    @Test
    void protectedRouteWithoutTokenReturns401Json() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void forgedTokenReturns401Json() throws Exception {
        JwtService forgedIssuer = new JwtService("another-secret-key-that-is-also-32-bytes-long", 7);
        forgedIssuer.init();
        String forgedToken = forgedIssuer.generateToken(10L, Role.WORKER);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + forgedToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void expiredTokenReturns401Json() throws Exception {
        String expiredToken = Jwts.builder()
                .subject("10")
                .claim("role", "WORKER")
                .issuedAt(Date.from(Instant.now().minusSeconds(120)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(Keys.hmacShaKeyFor(TEST_SECRET.getBytes(StandardCharsets.UTF_8)), Jwts.SIG.HS256)
                .compact();

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void workerTokenOnAdminRouteReturns403ForbiddenJson() throws Exception {
        User worker = mockUser(10L, Role.WORKER, false);
        given(userRepository.findById(10L)).willReturn(Optional.of(worker));
        String token = jwtService.generateToken(10L, Role.WORKER);

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void blockedUserTokenReturns403UserBlockedJson() throws Exception {
        User blockedWorker = mockUser(11L, Role.WORKER, true);
        given(userRepository.findById(11L)).willReturn(Optional.of(blockedWorker));
        String token = jwtService.generateToken(11L, Role.WORKER);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("USER_BLOCKED"));
    }

    @Test
    void routeOrderingAllowsEmployerOnJobsMineAndAnyUserOnJobDetail() throws Exception {
        User worker = mockUser(12L, Role.WORKER, false);
        User employer = mockUser(13L, Role.EMPLOYER, false);
        given(userRepository.findById(12L)).willReturn(Optional.of(worker));
        given(userRepository.findById(13L)).willReturn(Optional.of(employer));

        String workerToken = jwtService.generateToken(12L, Role.WORKER);
        String employerToken = jwtService.generateToken(13L, Role.EMPLOYER);

        mockMvc.perform(get("/api/jobs/mine")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/jobs/mine")
                        .header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.userId").value(13))
                .andExpect(jsonPath("$.role").value("EMPLOYER"));

        mockMvc.perform(get("/api/jobs/42")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.jobId").value(42))
                .andExpect(jsonPath("$.userId").value(12));
    }

    private User mockUser(Long id, Role role, boolean blocked) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setRole(role);
        user.setBlocked(blocked);
        return user;
    }

    @RestController
    static class DummyProtectedController {

        private final CurrentUser currentUser;

        DummyProtectedController(CurrentUser currentUser) {
            this.currentUser = currentUser;
        }

        @GetMapping("/api/users/me")
        Map<String, Object> me() {
            return Map.of("userId", currentUser.id(), "role", currentUser.role().name());
        }

        @GetMapping("/api/admin/users")
        Map<String, Object> adminUsers() {
            return Map.of("ok", true);
        }

        @GetMapping("/api/jobs/mine")
        Map<String, Object> myJobs() {
            return Map.of("userId", currentUser.id(), "role", currentUser.role().name());
        }

        @GetMapping("/api/jobs/{id}")
        Map<String, Object> jobDetail(@PathVariable Long id) {
            return Map.of("jobId", id, "userId", currentUser.id());
        }
    }
}
