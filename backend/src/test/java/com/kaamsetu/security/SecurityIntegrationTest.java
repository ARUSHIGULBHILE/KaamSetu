package com.kaamsetu.security;

import com.jayway.jsonpath.JsonPath;
import com.kaamsetu.auth.InviteCode;
import com.kaamsetu.auth.InviteCodeRepository;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.Date;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// End-to-end security integration tests against MySQL (kaamsetu_test) with Flyway.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InviteCodeRepository inviteCodeRepository;

    @Value("${app.jwt.secret}")
    private String jwtSecret;

    @Test
    void noTokenOnProtectedEndpointGives401UnauthorizedJson() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());

        mockMvc.perform(get("/api/jobs/mine"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());
    }

    @Test
    void forgedTokenGives401UnauthorizedJson() throws Exception {
        String forgedToken = Jwts.builder()
                .subject("1")
                .claim("role", Role.WORKER.name())
                .issuedAt(Date.from(Instant.now()))
                .expiration(Date.from(Instant.now().plusSeconds(3600)))
                .signWith(
                        Keys.hmacShaKeyFor("forged-secret-key-that-does-not-match-app-secret".getBytes(StandardCharsets.UTF_8)),
                        Jwts.SIG.HS256)
                .compact();

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + forgedToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());
    }

    @Test
    void expiredTokenGives401UnauthorizedJson() throws Exception {
        String expiredToken = Jwts.builder()
                .subject("1")
                .claim("role", Role.WORKER.name())
                .issuedAt(Date.from(Instant.now().minusSeconds(300)))
                .expiration(Date.from(Instant.now().minusSeconds(60)))
                .signWith(
                        Keys.hmacShaKeyFor(jwtSecret.getBytes(StandardCharsets.UTF_8)),
                        Jwts.SIG.HS256)
                .compact();

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + expiredToken))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());
    }

    @Test
    void workerTokenOnAdminAndEmployerRoutesGives403ForbiddenJson() throws Exception {
        String workerToken = registerWorkerAndGetToken("9811000001", "SEC-INT-1");

        // Admin-only routes reject WORKER with 403 FORBIDDEN.
        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());

        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());

        // Employer-only routes reject WORKER with 403 FORBIDDEN.
        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + workerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());

        mockMvc.perform(get("/api/jobs/mine")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());
    }

    @Test
    void blockedUserGets403UserBlockedOnLoginAndWithPreviousValidToken() throws Exception {
        String token = registerWorkerAndGetToken("9811000002", "SEC-INT-2");

        // Sanity check: token works before user is blocked.
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.phone").value("9811000002"));

        User user = userRepository.findByPhone("9811000002").orElseThrow();
        user.setBlocked(true);
        userRepository.saveAndFlush(user);

        // Login returns 403 USER_BLOCKED.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "9811000002", "password": "Password@123"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("USER_BLOCKED"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());

        // Previously issued valid JWT also fails with 403 USER_BLOCKED.
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("USER_BLOCKED"))
                .andExpect(jsonPath("$.error.message").isNotEmpty());
    }

    private String registerWorkerAndGetToken(String phone, String inviteCodeValue) throws Exception {
        InviteCode inviteCode = new InviteCode();
        inviteCode.setCode(inviteCodeValue);
        inviteCode.setMaxUses(10);
        inviteCode.setUsedCount(0);
        inviteCode.setExpiresAt(LocalDateTime.now().plusDays(30));
        inviteCodeRepository.saveAndFlush(inviteCode);

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Test Worker",
                                  "phone": "%s",
                                  "password": "Password@123",
                                  "role": "WORKER",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "inviteCode": "%s",
                                  "consentVersion": "v1.0",
                                  "ageConfirmed": true
                                }
                                """.formatted(phone, inviteCodeValue)))
                .andExpect(status().isCreated())
                .andReturn();

        return JsonPath.read(result.getResponse().getContentAsString(), "$.token");
    }
}
