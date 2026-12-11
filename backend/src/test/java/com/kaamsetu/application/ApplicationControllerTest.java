package com.kaamsetu.application;

import com.kaamsetu.common.GlobalExceptionHandler;
import com.kaamsetu.security.CurrentUser;
import com.kaamsetu.security.JwtService;
import com.kaamsetu.security.RestAccessDeniedHandler;
import com.kaamsetu.security.RestAuthenticationEntryPoint;
import com.kaamsetu.security.SecurityConfig;
import com.kaamsetu.security.SecurityErrorWriter;
import com.kaamsetu.user.Role;
import com.kaamsetu.user.User;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ApplicationController.class)
@Import({
        SecurityConfig.class,
        JwtService.class,
        SecurityErrorWriter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class,
        CurrentUser.class,
        GlobalExceptionHandler.class
})
@TestPropertySource(properties = "app.jwt.secret=kaamsetu-test-jwt-secret-at-least-32-bytes")
class ApplicationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private ApplicationService applicationService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void applyWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/jobs/12/applications"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void applyWithEmployerTokenReturns403() throws Exception {
        String token = tokenFor(5L, Role.EMPLOYER);

        mockMvc.perform(post("/api/jobs/12/applications")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void acceptWithWorkerTokenReturns403() throws Exception {
        String token = tokenFor(1L, Role.WORKER);

        mockMvc.perform(put("/api/applications/42/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"ACCEPTED\"}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void updateStatusWithInvalidValueReturns400ValidationFailed() throws Exception {
        String token = tokenFor(5L, Role.EMPLOYER);

        mockMvc.perform(put("/api/applications/42/status")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"BANANA\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    private String tokenFor(Long userId, Role role) {
        User user = new User();
        user.setRole(role);
        user.setBlocked(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        return jwtService.generateToken(userId, role);
    }
}
