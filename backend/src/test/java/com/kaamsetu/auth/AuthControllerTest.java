package com.kaamsetu.auth;

import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.security.JwtService;
import com.kaamsetu.security.RestAccessDeniedHandler;
import com.kaamsetu.security.RestAuthenticationEntryPoint;
import com.kaamsetu.security.SecurityConfig;
import com.kaamsetu.security.SecurityErrorWriter;
import com.kaamsetu.user.DefaultRatingProvider;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// MockMvc slice tests for POST /api/auth/register and POST /api/auth/login against docs/api-contract.md.
@WebMvcTest(controllers = AuthController.class)
@Import({
        AuthService.class,
        DefaultRatingProvider.class,
        CurrentUser.class,
        SecurityConfig.class,
        JwtService.class,
        SecurityErrorWriter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
@TestPropertySource(properties = "app.jwt.secret=kaamsetu-auth-controller-test-secret-32-bytes")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private InviteCodeRepository inviteCodeRepository;

    @Test
    void registersWorkerAndEmployerSuccessfully() throws Exception {
        given(userRepository.existsByPhone("9876543210")).willReturn(false);
        given(userRepository.existsByPhone("9876543211")).willReturn(false);
        given(inviteCodeRepository.tryConsume(eq("PILOT-TEST"), any())).willReturn(1);
        given(userRepository.save(any(User.class))).willAnswer(invocation -> {
            User u = invocation.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 1L);
            return u;
        });

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ramesh Patil",
                                  "phone": "9876543210",
                                  "password": "secret123",
                                  "role": "WORKER",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "inviteCode": "PILOT-TEST",
                                  "consentVersion": "v1.0",
                                  "ageConfirmed": true
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.id").value(1))
                .andExpect(jsonPath("$.user.phone").value("9876543210"))
                .andExpect(jsonPath("$.user.role").value("WORKER"))
                .andExpect(jsonPath("$.user.preferredLanguage").value("mr"))
                .andExpect(jsonPath("$.user.mustChangePassword").value(false))
                .andExpect(content().string(not(containsString("passwordHash"))));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Suresh Deshmukh",
                                  "phone": "9876543211",
                                  "password": "secret123",
                                  "role": "EMPLOYER",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "inviteCode": "PILOT-TEST",
                                  "consentVersion": "v1.0",
                                  "ageConfirmed": true,
                                  "preferredLanguage": "en"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("EMPLOYER"))
                .andExpect(jsonPath("$.user.preferredLanguage").value("en"));
    }

    @Test
    void rejectsDuplicatePhoneWith409PhoneTaken() throws Exception {
        given(userRepository.existsByPhone("9876543210")).willReturn(true);

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ramesh Patil",
                                  "phone": "9876543210",
                                  "password": "secret123",
                                  "role": "WORKER",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "inviteCode": "PILOT-TEST",
                                  "consentVersion": "v1.0",
                                  "ageConfirmed": true
                                }
                                """))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("PHONE_TAKEN"));
    }

    @Test
    void rejectsAdminRoleAndFalseAgeConfirmedWith400ValidationFailed() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Admin Try",
                                  "phone": "9876543210",
                                  "password": "secret123",
                                  "role": "ADMIN",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "inviteCode": "PILOT-TEST",
                                  "consentVersion": "v1.0",
                                  "ageConfirmed": true
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ramesh Patil",
                                  "phone": "9876543210",
                                  "password": "secret123",
                                  "role": "WORKER",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "inviteCode": "PILOT-TEST",
                                  "consentVersion": "v1.0",
                                  "ageConfirmed": false
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void loginSuccessWrongCredentialsAndBlockedUser() throws Exception {
        User activeUser = new User();
        ReflectionTestUtils.setField(activeUser, "id", 7L);
        activeUser.setName("Ramesh Patil");
        activeUser.setPhone("9876543210");
        activeUser.setPasswordHash(new BCryptPasswordEncoder().encode("secret123"));
        activeUser.setRole(Role.WORKER);
        activeUser.setDistrict("Pune");
        activeUser.setTaluka("Baramati");
        activeUser.setVillage("Malegaon");
        activeUser.setAgeConfirmed(true);

        given(userRepository.findByPhone("9876543210")).willReturn(Optional.of(activeUser));
        given(userRepository.findByPhone("9999999999")).willReturn(Optional.empty());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "9876543210", "password": "secret123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.id").value(7))
                .andExpect(jsonPath("$.user.phone").value("9876543210"))
                .andExpect(jsonPath("$.user.role").value("WORKER"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "9876543210", "password": "wrongpassword"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "9999999999", "password": "secret123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        activeUser.setBlocked(true);
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"phone": "9876543210", "password": "secret123"}
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("USER_BLOCKED"));
    }

    @Test
    void changePasswordRequiresAuthAndValidatesOldAndNewPasswords() throws Exception {
        mockMvc.perform(post("/api/auth/change-password")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"oldPassword": "tempPassword1", "newPassword": "newSecret123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
        String originalHash = encoder.encode("tempPassword1");
        User user = new User();
        ReflectionTestUtils.setField(user, "id", 7L);
        user.setName("Ramesh Patil");
        user.setPhone("9876543210");
        user.setPasswordHash(originalHash);
        user.setRole(Role.WORKER);
        user.setDistrict("Pune");
        user.setTaluka("Baramati");
        user.setVillage("Malegaon");
        user.setMustChangePassword(true);
        user.setAgeConfirmed(true);

        given(userRepository.findById(7L)).willReturn(Optional.of(user));
        given(userRepository.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));
        String token = jwtService.generateToken(7L, Role.WORKER);

        // Wrong old password returns 401 and leaves hash unchanged.
        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"oldPassword": "wrongPassword", "newPassword": "newSecret123"}
                                """))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
        org.assertj.core.api.Assertions.assertThat(user.getPasswordHash()).isEqualTo(originalHash);
        org.assertj.core.api.Assertions.assertThat(user.isMustChangePassword()).isTrue();

        // Short new password returns 400 VALIDATION_FAILED.
        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"oldPassword": "tempPassword1", "newPassword": "short"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

        // Valid request updates hash and clears mustChangePassword.
        mockMvc.perform(post("/api/auth/change-password")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"oldPassword": "tempPassword1", "newPassword": "newSecret123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"));
        org.assertj.core.api.Assertions.assertThat(user.isMustChangePassword()).isFalse();
        org.assertj.core.api.Assertions.assertThat(encoder.matches("newSecret123", user.getPasswordHash())).isTrue();
    }
}
