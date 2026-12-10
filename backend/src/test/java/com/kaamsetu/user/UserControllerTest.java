package com.kaamsetu.user;

import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.security.JwtService;
import com.kaamsetu.security.RestAccessDeniedHandler;
import com.kaamsetu.security.RestAuthenticationEntryPoint;
import com.kaamsetu.security.SecurityConfig;
import com.kaamsetu.security.SecurityErrorWriter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// MockMvc slice tests for GET/PUT /api/users/me and GET /api/users/{id}.
@WebMvcTest(controllers = UserController.class)
@Import({
        UserService.class,
        DefaultRatingProvider.class,
        SecurityConfig.class,
        JwtService.class,
        CurrentUser.class,
        SecurityErrorWriter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
@TestPropertySource(properties = "app.jwt.secret=kaamsetu-user-controller-test-secret-32-bytes")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void getMeRequiresTokenAndReturnsSelfProfileWithoutPasswordHash() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        User worker = buildWorker(5L);
        given(userRepository.findById(5L)).willReturn(Optional.of(worker));
        String token = jwtService.generateToken(5L, Role.WORKER);

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.phone").value("9876543210"))
                .andExpect(jsonPath("$.email").value("ramesh@example.com"))
                .andExpect(jsonPath("$.skills[0]").value("HARVESTING"))
                .andExpect(jsonPath("$.isAvailable").value(true))
                .andExpect(jsonPath("$.preferredLanguage").value("mr"))
                .andExpect(jsonPath("$.ratingAvg").value(0.0))
                .andExpect(jsonPath("$.ratingCount").value(0))
                .andExpect(content().string(not(containsString("passwordHash"))));
    }

    @Test
    void putMeUpdatesEditableFieldsAndIgnoresRestrictedFields() throws Exception {
        User worker = buildWorker(5L);
        given(userRepository.findById(5L)).willReturn(Optional.of(worker));
        given(userRepository.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));
        String token = jwtService.generateToken(5L, Role.WORKER);

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ramesh Updated",
                                  "email": "updated@example.com",
                                  "district": "Satara",
                                  "taluka": "Karad",
                                  "village": "Umbraj",
                                  "skills": ["HARVESTING", "SOWING"],
                                  "expectedWage": 650,
                                  "isAvailable": false,
                                  "preferredLanguage": "en",
                                  "latitude": 17.285000,
                                  "longitude": 74.181000,
                                  "role": "ADMIN",
                                  "phone": "9999999999",
                                  "isBlocked": true
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Ramesh Updated"))
                .andExpect(jsonPath("$.role").value("WORKER"))
                .andExpect(jsonPath("$.phone").value("9876543210"))
                .andExpect(jsonPath("$.isAvailable").value(false))
                .andExpect(jsonPath("$.preferredLanguage").value("en"))
                .andExpect(jsonPath("$.skills[1]").value("SOWING"))
                .andExpect(content().string(not(containsString("passwordHash"))));
    }

    @Test
    void putMeRejectsInvalidSkillsOrPreferredLanguage() throws Exception {
        User worker = buildWorker(5L);
        given(userRepository.findById(5L)).willReturn(Optional.of(worker));
        String token = jwtService.generateToken(5L, Role.WORKER);

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ramesh",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "skills": ["COOKING"],
                                  "preferredLanguage": "mr"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));

        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Ramesh",
                                  "district": "Pune",
                                  "taluka": "Baramati",
                                  "village": "Malegaon",
                                  "preferredLanguage": "hi"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void getPublicProfileOmitsSensitiveFieldsAndReturns404WhenMissing() throws Exception {
        User viewer = buildWorker(5L);
        User target = buildWorker(8L);
        target.setPhone("9111111111");
        target.setEmail("hidden@example.com");

        given(userRepository.findById(5L)).willReturn(Optional.of(viewer));
        given(userRepository.findById(8L)).willReturn(Optional.of(target));
        given(userRepository.findById(99L)).willReturn(Optional.empty());
        String token = jwtService.generateToken(5L, Role.WORKER);

        mockMvc.perform(get("/api/users/8")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(8))
                .andExpect(jsonPath("$.name").value("Ramesh Patil"))
                .andExpect(jsonPath("$.role").value("WORKER"))
                .andExpect(content().string(not(containsString("9111111111"))))
                .andExpect(content().string(not(containsString("hidden@example.com"))))
                .andExpect(content().string(not(containsString("latitude"))))
                .andExpect(content().string(not(containsString("longitude"))))
                .andExpect(content().string(not(containsString("mustChangePassword"))))
                .andExpect(content().string(not(containsString("passwordHash"))));

        mockMvc.perform(get("/api/users/99")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));

        User deletedTarget = buildWorker(12L);
        deletedTarget.setDeletedAt(LocalDateTime.now());
        given(userRepository.findById(12L)).willReturn(Optional.of(deletedTarget));

        mockMvc.perform(get("/api/users/12")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("NOT_FOUND"));
    }

    @Test
    void deleteMeRequiresTokenAndAnonymisesAccount() throws Exception {
        mockMvc.perform(delete("/api/users/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        User worker = buildWorker(5L);
        given(userRepository.findById(5L)).willReturn(Optional.of(worker));
        given(userRepository.save(any(User.class))).willAnswer(invocation -> invocation.getArgument(0));
        String token = jwtService.generateToken(5L, Role.WORKER);

        mockMvc.perform(delete("/api/users/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"));

        assertThat(worker.getName()).isEqualTo("Deleted User");
        assertThat(worker.getPhone()).isEqualTo("del_5");
        assertThat(worker.isBlocked()).isTrue();
        assertThat(worker.getDeletedAt()).isNotNull();
    }

    private User buildWorker(Long id) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setName("Ramesh Patil");
        user.setPhone("9876543210");
        user.setEmail("ramesh@example.com");
        user.setPasswordHash("$2a$10$secretHashValue");
        user.setRole(Role.WORKER);
        user.setDistrict("Pune");
        user.setTaluka("Baramati");
        user.setVillage("Malegaon");
        user.setLatitude(new BigDecimal("18.151200"));
        user.setLongitude(new BigDecimal("74.576700"));
        user.setSkills("HARVESTING");
        user.setExpectedWage(500);
        user.setAvailable(true);
        user.setPreferredLanguage("mr");
        user.setAgeConfirmed(true);
        return user;
    }
}
