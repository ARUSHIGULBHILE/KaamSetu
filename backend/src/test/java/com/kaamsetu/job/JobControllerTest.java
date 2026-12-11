package com.kaamsetu.job;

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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = JobController.class)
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
class JobControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private JobService jobService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void postJobsWithoutTokenReturns401() throws Exception {
        mockMvc.perform(post("/api/jobs")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJobJson()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void postJobsWithWorkerTokenReturns403() throws Exception {
        String token = tokenFor(1L, Role.WORKER);

        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJobJson()))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void postJobsWithEmployerTokenAndInvalidBodyReturns400ValidationFailed() throws Exception {
        String token = tokenFor(5L, Role.EMPLOYER);
        String invalidJson = """
                {
                  "title": "",
                  "description": "Need workers",
                  "category": "HARVESTING",
                  "wage": 0,
                  "wageType": "PER_DAY",
                  "district": "Pune",
                  "taluka": "Baramati",
                  "village": "Malegaon",
                  "jobDate": "2026-12-20",
                  "workersRequired": 1
                }
                """;

        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void postJobsWithEmployerTokenAndValidBodyReturns201() throws Exception {
        String token = tokenFor(5L, Role.EMPLOYER);
        JobResponse created = new JobResponse(
                12L,
                5L,
                "Suresh Deshmukh",
                "Sugarcane Harvesting",
                "Need workers for 3-acre plot",
                JobCategory.HARVESTING,
                550,
                WageType.PER_DAY,
                "Pune",
                "Baramati",
                "Malegaon",
                new BigDecimal("18.151200"),
                new BigDecimal("74.576700"),
                LocalDate.of(2026, 12, 20),
                4,
                0L,
                JobStatus.OPEN,
                LocalDateTime.of(2026, 12, 10, 10, 0)
        );
        when(jobService.create(any(JobRequest.class))).thenReturn(created);

        mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(validJobJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.status").value("OPEN"))
                .andExpect(jsonPath("$.employerId").value(5));
    }

    @Test
    void getJobByIdWithWorkerTokenReturns200() throws Exception {
        String token = tokenFor(1L, Role.WORKER);
        JobResponse job = new JobResponse(
                12L,
                5L,
                "Suresh Deshmukh",
                "Sugarcane Harvesting",
                "Need workers for 3-acre plot",
                JobCategory.HARVESTING,
                550,
                WageType.PER_DAY,
                "Pune",
                "Baramati",
                "Malegaon",
                null,
                null,
                LocalDate.of(2026, 12, 20),
                4,
                1L,
                JobStatus.OPEN,
                LocalDateTime.of(2026, 12, 10, 10, 0)
        );
        when(jobService.getById(12L)).thenReturn(job);

        mockMvc.perform(get("/api/jobs/12")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.title").value("Sugarcane Harvesting"));
    }

    @Test
    void searchJobsWithoutTokenReturns401() throws Exception {
        mockMvc.perform(get("/api/jobs"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));
    }

    @Test
    void searchJobsWithEmployerTokenReturns403() throws Exception {
        String token = tokenFor(5L, Role.EMPLOYER);

        mockMvc.perform(get("/api/jobs")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void searchJobsWithInvalidCategoryReturns400ValidationFailed() throws Exception {
        String token = tokenFor(1L, Role.WORKER);

        mockMvc.perform(get("/api/jobs")
                        .param("category", "BANANA")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("VALIDATION_FAILED"));
    }

    @Test
    void searchJobsWithWorkerTokenReturnsPagedResponse() throws Exception {
        String token = tokenFor(1L, Role.WORKER);
        PagedResponse<JobResponse> paged = new PagedResponse<>(
                List.of(sampleJobResponse()),
                0,
                20,
                1L,
                1
        );
        when(jobService.search(any(), any(), any(), any(), any(), any(), anyInt(), anyInt()))
                .thenReturn(paged);

        mockMvc.perform(get("/api/jobs")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(12))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void getMyJobsWithEmployerTokenReturnsPagedResponse() throws Exception {
        String token = tokenFor(5L, Role.EMPLOYER);
        PagedResponse<JobResponse> paged = new PagedResponse<>(
                List.of(sampleJobResponse()),
                0,
                20,
                1L,
                1
        );
        when(jobService.getMyJobs(0, 20)).thenReturn(paged);

        mockMvc.perform(get("/api/jobs/mine")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(12))
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(20))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    private JobResponse sampleJobResponse() {
        return new JobResponse(
                12L,
                5L,
                "Suresh Deshmukh",
                "Sugarcane Harvesting",
                "Need workers for 3-acre plot",
                JobCategory.HARVESTING,
                550,
                WageType.PER_DAY,
                "Pune",
                "Baramati",
                "Malegaon",
                null,
                null,
                LocalDate.of(2026, 12, 20),
                4,
                1L,
                JobStatus.OPEN,
                LocalDateTime.of(2026, 12, 10, 10, 0)
        );
    }

    private String tokenFor(Long userId, Role role) {
        User user = new User();
        user.setRole(role);
        user.setBlocked(false);
        when(userRepository.findById(userId)).thenReturn(Optional.of(user));
        return jwtService.generateToken(userId, role);
    }

    private String validJobJson() {
        return """
                {
                  "title": "Sugarcane Harvesting",
                  "description": "Need workers for 3-acre plot",
                  "category": "HARVESTING",
                  "wage": 550,
                  "wageType": "PER_DAY",
                  "district": "Pune",
                  "taluka": "Baramati",
                  "village": "Malegaon",
                  "latitude": 18.151200,
                  "longitude": 74.576700,
                  "jobDate": "2026-12-20",
                  "workersRequired": 4
                }
                """;
    }
}
