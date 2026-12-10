package com.kaamsetu.common;

import com.kaamsetu.security.JwtService;
import com.kaamsetu.security.RestAccessDeniedHandler;
import com.kaamsetu.security.RestAuthenticationEntryPoint;
import com.kaamsetu.security.SecurityConfig;
import com.kaamsetu.security.SecurityErrorWriter;
import com.kaamsetu.user.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Slice test verifying GET /api/health returns 200 without a token under real SecurityConfig.
@WebMvcTest(controllers = HealthController.class)
@Import({
        SecurityConfig.class,
        JwtService.class,
        SecurityErrorWriter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
@TestPropertySource(properties = "app.jwt.secret=kaamsetu-test-jwt-secret-at-least-32-bytes")
class HealthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void healthReturnsOkAndDefaultMinAppVersion() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OK"))
                .andExpect(jsonPath("$.minAppVersion").value("1.0.0"));
    }
}
