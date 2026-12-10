package com.kaamsetu.admin;

import com.jayway.jsonpath.JsonPath;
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
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// MockMvc slice tests for /api/admin/** routes against docs/api-contract.md.
@WebMvcTest(controllers = AdminController.class)
@Import({
        AdminService.class,
        DefaultRatingProvider.class,
        DefaultAdminJobPort.class,
        DefaultAdminReportPort.class,
        DefaultStatsPort.class,
        SecurityConfig.class,
        JwtService.class,
        CurrentUser.class,
        SecurityErrorWriter.class,
        RestAuthenticationEntryPoint.class,
        RestAccessDeniedHandler.class
})
@TestPropertySource(properties = "app.jwt.secret=kaamsetu-admin-controller-test-secret-32-bytes")
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserRepository userRepository;

    @Test
    void nonAdminGets403ForbiddenOnAllAdminRoutes() throws Exception {
        User worker = buildUser(10L, "9811111110", Role.WORKER, false);
        User employer = buildUser(11L, "9811111111", Role.EMPLOYER, false);
        given(userRepository.findById(10L)).willReturn(Optional.of(worker));
        given(userRepository.findById(11L)).willReturn(Optional.of(employer));

        String workerToken = jwtService.generateToken(10L, Role.WORKER);
        String employerToken = jwtService.generateToken(11L, Role.EMPLOYER);

        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/admin/jobs").header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/admin/reports").header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(get("/api/admin/stats").header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(put("/api/admin/users/5/block").header("Authorization", "Bearer " + employerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(post("/api/admin/users/5/reset-password").header("Authorization", "Bearer " + workerToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void listUsersPagesAndFiltersWithoutLeakingPasswordHash() throws Exception {
        User admin = buildUser(1L, "9999999999", Role.ADMIN, false);
        User worker = buildUser(5L, "9876543210", Role.WORKER, false);
        given(userRepository.findById(1L)).willReturn(Optional.of(admin));
        given(userRepository.searchAdminUsers(eq(Role.WORKER), eq(false), eq("9876"), any(Pageable.class)))
                .willReturn(new PageImpl<>(List.of(worker), PageRequest.of(0, 10), 1));

        String adminToken = jwtService.generateToken(1L, Role.ADMIN);

        mockMvc.perform(get("/api/admin/users")
                        .param("role", "WORKER")
                        .param("blocked", "false")
                        .param("q", "9876")
                        .param("page", "0")
                        .param("size", "10")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(10))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1))
                .andExpect(jsonPath("$.content[0].id").value(5))
                .andExpect(jsonPath("$.content[0].phone").value("9876543210"))
                .andExpect(jsonPath("$.content[0].isBlocked").value(false))
                .andExpect(content().string(not(containsString("passwordHash"))))
                .andExpect(content().string(not(containsString("password_hash"))));
    }

    @Test
    void blockUnblockAndSelfOrAdminBlockProtection() throws Exception {
        User admin = buildUser(1L, "9999999999", Role.ADMIN, false);
        User otherAdmin = buildUser(2L, "9999999998", Role.ADMIN, false);
        User worker = buildUser(5L, "9876543210", Role.WORKER, false);

        given(userRepository.findById(1L)).willReturn(Optional.of(admin));
        given(userRepository.findById(2L)).willReturn(Optional.of(otherAdmin));
        given(userRepository.findById(5L)).willReturn(Optional.of(worker));
        given(userRepository.save(any(User.class))).willAnswer(inv -> inv.getArgument(0));

        String adminToken = jwtService.generateToken(1L, Role.ADMIN);

        mockMvc.perform(put("/api/admin/users/5/block")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.isBlocked").value(true));

        mockMvc.perform(put("/api/admin/users/5/unblock")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(5))
                .andExpect(jsonPath("$.isBlocked").value(false));

        mockMvc.perform(put("/api/admin/users/1/block")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));

        mockMvc.perform(put("/api/admin/users/2/block")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("FORBIDDEN"));
    }

    @Test
    void resetPasswordReturnsTemporaryPasswordSetsMustChangeAndUpdatesHash() throws Exception {
        User admin = buildUser(1L, "9999999999", Role.ADMIN, false);
        User worker = buildUser(5L, "9876543210", Role.WORKER, false);
        String oldHash = worker.getPasswordHash();

        given(userRepository.findById(1L)).willReturn(Optional.of(admin));
        given(userRepository.findById(5L)).willReturn(Optional.of(worker));
        given(userRepository.save(any(User.class))).willAnswer(inv -> inv.getArgument(0));

        String adminToken = jwtService.generateToken(1L, Role.ADMIN);

        MvcResult result = mockMvc.perform(post("/api/admin/users/5/reset-password")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.temporaryPassword").isNotEmpty())
                .andReturn();

        String tempPassword = JsonPath.read(result.getResponse().getContentAsString(), "$.temporaryPassword");
        assertThat(tempPassword.length()).isGreaterThanOrEqualTo(8);
        assertThat(worker.isMustChangePassword()).isTrue();
        assertThat(worker.getPasswordHash()).isNotEqualTo(oldHash);
        assertThat(new BCryptPasswordEncoder().matches(tempPassword, worker.getPasswordHash())).isTrue();
    }

    @Test
    void stubbedJobReportAndStatsEndpointsReturnContractShapes() throws Exception {
        User admin = buildUser(1L, "9999999999", Role.ADMIN, false);
        given(userRepository.findById(1L)).willReturn(Optional.of(admin));
        given(userRepository.countByRoleAndIsTestFalseAndDeletedAtIsNull(Role.WORKER)).willReturn(8L);
        given(userRepository.countByRoleAndIsTestFalseAndDeletedAtIsNull(Role.EMPLOYER)).willReturn(3L);

        String adminToken = jwtService.generateToken(1L, Role.ADMIN);

        mockMvc.perform(get("/api/admin/jobs")
                        .param("status", "OPEN")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.number").value(0))
                .andExpect(jsonPath("$.size").value(20));

        mockMvc.perform(post("/api/admin/jobs/12/remove")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12))
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mockMvc.perform(get("/api/admin/reports")
                        .param("status", "OPEN")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.totalElements").value(0));

        mockMvc.perform(put("/api/admin/reports/3/resolve")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.workers").value(8))
                .andExpect(jsonPath("$.employers").value(3))
                .andExpect(jsonPath("$.jobs").value(0))
                .andExpect(jsonPath("$.applications").value(0))
                .andExpect(jsonPath("$.acceptedApplications").value(0))
                .andExpect(jsonPath("$.completedJobs").value(0));
    }

    private User buildUser(Long id, String phone, Role role, boolean blocked) {
        User user = new User();
        ReflectionTestUtils.setField(user, "id", id);
        user.setName("User " + id);
        user.setPhone(phone);
        user.setPasswordHash(new BCryptPasswordEncoder().encode("Initial@123"));
        user.setRole(role);
        user.setDistrict("Pune");
        user.setTaluka("Baramati");
        user.setVillage("Malegaon");
        user.setBlocked(blocked);
        user.setAgeConfirmed(true);
        return user;
    }
}
