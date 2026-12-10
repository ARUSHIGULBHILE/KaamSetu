package com.kaamsetu.user;

import com.jayway.jsonpath.JsonPath;
import com.kaamsetu.auth.InviteCode;
import com.kaamsetu.auth.InviteCodeRepository;
import com.kaamsetu.security.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// End-to-end tests for Flyway V2 (deleted_at) and DELETE /api/users/me anonymisation against MySQL.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class UserIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private InviteCodeRepository inviteCodeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void deleteMeAnonymisesRowInvalidatesAccessAndExcludesFromPublicAndAdminViews() throws Exception {
        InviteCode invite = new InviteCode();
        invite.setCode("DEL-INT-1");
        invite.setMaxUses(5);
        invite.setUsedCount(0);
        invite.setExpiresAt(LocalDateTime.now().plusDays(10));
        inviteCodeRepository.saveAndFlush(invite);

        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ramesh Patil",
                                  "phone": "9833000001",
                                  "password": "Password@123",
                                  "role": "WORKER",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "inviteCode": "DEL-INT-1",
                                  "consentVersion": "v1.0",
                                  "ageConfirmed": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn();

        String workerJson = registerResult.getResponse().getContentAsString();
        String workerToken = JsonPath.read(workerJson, "$.token");
        long workerId = ((Number) JsonPath.read(workerJson, "$.user.id")).longValue();

        // Populate optional PII fields before deleting.
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + workerToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ramesh Patil",
                                  "email": "ramesh@example.com",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "skills": ["HARVESTING", "SOWING"],
                                  "expectedWage": 600,
                                  "isAvailable": true,
                                  "preferredLanguage": "mr",
                                  "latitude": 18.151200,
                                  "longitude": 74.576700
                                }
                                """))
                .andExpect(status().isOk());

        User admin = new User();
        admin.setName("Test Admin");
        admin.setPhone("9833000099");
        admin.setPasswordHash(passwordEncoder.encode("AdminPass@123"));
        admin.setRole(Role.ADMIN);
        admin.setDistrict("Pune");
        admin.setTaluka("Pune City");
        admin.setVillage("Pune");
        admin.setAgeConfirmed(true);
        User savedAdmin = userRepository.saveAndFlush(admin);
        String adminToken = jwtService.generateToken(savedAdmin.getId(), Role.ADMIN);

        long workersBefore = ((Number) JsonPath.read(
                mockMvc.perform(get("/api/admin/stats")
                                .header("Authorization", "Bearer " + adminToken))
                        .andExpect(status().isOk())
                        .andReturn().getResponse().getContentAsString(),
                "$.workers")).longValue();

        // Delete own account.
        mockMvc.perform(delete("/api/users/me")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"));

        userRepository.flush();
        User deleted = userRepository.findById(workerId).orElseThrow();
        assertThat(deleted.getName()).isEqualTo("Deleted User");
        assertThat(deleted.getPhone()).isEqualTo("del_" + workerId);
        assertThat(deleted.getEmail()).isNull();
        assertThat(deleted.getVillage()).isEmpty();
        assertThat(deleted.getSkills()).isNull();
        assertThat(deleted.getExpectedWage()).isNull();
        assertThat(deleted.getLatitude()).isNull();
        assertThat(deleted.getLongitude()).isNull();
        assertThat(deleted.isAvailable()).isFalse();
        assertThat(deleted.isBlocked()).isTrue();
        assertThat(deleted.getDeletedAt()).isNotNull();
        assertThat(passwordEncoder.matches("Password@123", deleted.getPasswordHash())).isFalse();

        // Verify deleted_at column is populated in MySQL via Flyway V2.
        Long deletedRowCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM users WHERE id = ? AND deleted_at IS NOT NULL",
                Long.class,
                workerId
        );
        assertThat(deletedRowCount).isEqualTo(1L);

        // Existing JWT is immediately rejected.
        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("USER_BLOCKED"));

        // Login with old phone fails.
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "9833000001", "password": "Password@123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        // Public profile returns 404 NOT_FOUND.
        mockMvc.perform(get("/api/users/" + workerId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        // Admin user search and stats exclude deleted user.
        mockMvc.perform(get("/api/admin/users")
                        .param("q", "del_" + workerId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workers").value(workersBefore - 1));
    }
}
