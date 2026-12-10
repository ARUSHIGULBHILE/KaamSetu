package com.kaamsetu.auth;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// End-to-end authentication & registration integration tests against MySQL (kaamsetu_test) with Flyway.
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private InviteCodeRepository inviteCodeRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void registerWithAdminOrUnknownRoleReturns400ValidationFailed() throws Exception {
        saveInviteCode("AUTH-INT-ROLE", 10, LocalDateTime.now().plusDays(10));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000001", "ADMIN", "AUTH-INT-ROLE", "v1.0", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000002", "SUPERUSER", "AUTH-INT-ROLE", "v1.0", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void registerWithDuplicatePhoneReturns409PhoneTaken() throws Exception {
        saveInviteCode("AUTH-INT-DUP", 10, LocalDateTime.now().plusDays(10));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000003", "WORKER", "AUTH-INT-DUP", "v1.0", true)))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000003", "EMPLOYER", "AUTH-INT-DUP", "v1.0", true)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("PHONE_TAKEN"));
    }

    @Test
    void registerValidatesInviteCodeAndIncrementsUsedCountInMySql() throws Exception {
        saveInviteCode("AUTH-INT-EXPIRED", 10, LocalDateTime.now().minusDays(1));
        saveInviteCode("AUTH-INT-VALID", 5, LocalDateTime.now().plusDays(10));

        // Unknown invite code.
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000004", "WORKER", "NO-SUCH-CODE", "v1.0", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INVITE"));

        // Expired invite code.
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000004", "WORKER", "AUTH-INT-EXPIRED", "v1.0", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("INVALID_INVITE"));

        // Valid invite code succeeds and increments used_count in MySQL.
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000004", "WORKER", "AUTH-INT-VALID", "v1.0", true)))
                .andExpect(status().isCreated());

        Integer usedCount = jdbcTemplate.queryForObject(
                "SELECT used_count FROM invite_codes WHERE code = ?",
                Integer.class,
                "AUTH-INT-VALID"
        );
        assertThat(usedCount).isEqualTo(1);
    }

    @Test
    void registerWithMissingConsentOrFalseAgeConfirmedFailsPerContract() throws Exception {
        saveInviteCode("AUTH-INT-CONSENT", 10, LocalDateTime.now().plusDays(10));

        // Blank consentVersion -> 400 CONSENT_REQUIRED.
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000005", "WORKER", "AUTH-INT-CONSENT", "  ", true)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("CONSENT_REQUIRED"));

        // ageConfirmed = false -> 400 VALIDATION_FAILED.
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000005", "WORKER", "AUTH-INT-CONSENT", "v1.0", false)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void wrongPasswordAndUnknownPhoneReturnIdentical401UnauthorizedResponse() throws Exception {
        saveInviteCode("AUTH-INT-LOGIN", 10, LocalDateTime.now().plusDays(10));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000006", "WORKER", "AUTH-INT-LOGIN", "v1.0", true)))
                .andExpect(status().isCreated());

        MvcResult wrongPasswordResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "9822000006", "password": "WrongPassword!"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))
                .andReturn();

        MvcResult unknownPhoneResult = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "9822000099", "password": "Password@123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))
                .andReturn();

        assertThat(wrongPasswordResult.getResponse().getContentAsString())
                .isEqualTo(unknownPhoneResult.getResponse().getContentAsString());
    }

    @Test
    void passwordHashNeverAppearsInRegisterLoginOrUserResponses() throws Exception {
        saveInviteCode("AUTH-INT-SAFE", 10, LocalDateTime.now().plusDays(10));

        MvcResult registerResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(registerPayload("9822000007", "WORKER", "AUTH-INT-SAFE", "v1.0", true)))
                .andExpect(status().isCreated())
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("password_hash"))))
                .andExpect(content().string(not(containsString("Password@123"))))
                .andReturn();

        String registerJson = registerResult.getResponse().getContentAsString();
        String token = JsonPath.read(registerJson, "$.token");
        Number userId = JsonPath.read(registerJson, "$.user.id");

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "9822000007", "password": "Password@123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("password_hash"))))
                .andExpect(content().string(not(containsString("Password@123"))));

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("password_hash"))))
                .andExpect(content().string(not(containsString("Password@123"))));

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Updated Worker",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "skills": ["HARVESTING"],
                                  "preferredLanguage": "mr"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("password_hash"))))
                .andExpect(content().string(not(containsString("Password@123"))));

        mockMvc.perform(get("/api/users/" + userId.longValue())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("password_hash"))))
                .andExpect(content().string(not(containsString("Password@123"))))
                .andExpect(jsonPath("$.phone").doesNotExist())
                .andExpect(jsonPath("$.email").doesNotExist());
    }

    private void saveInviteCode(String code, int maxUses, LocalDateTime expiresAt) {
        InviteCode invite = new InviteCode();
        invite.setCode(code);
        invite.setMaxUses(maxUses);
        invite.setUsedCount(0);
        invite.setExpiresAt(expiresAt);
        inviteCodeRepository.saveAndFlush(invite);
    }

    private String registerPayload(
            String phone,
            String role,
            String inviteCode,
            String consentVersion,
            boolean ageConfirmed) {
        return """
                {
                  "name": "Test User",
                  "phone": "%s",
                  "password": "Password@123",
                  "role": "%s",
                  "district": "Pune",
                  "taluka": "Baramati",
                  "village": "Malegaon",
                  "inviteCode": "%s",
                  "consentVersion": "%s",
                  "ageConfirmed": %s
                }
                """.formatted(phone, role, inviteCode, consentVersion, ageConfirmed);
    }
}
