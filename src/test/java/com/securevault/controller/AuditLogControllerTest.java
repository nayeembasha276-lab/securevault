package com.securevault.controller;

import com.securevault.config.SecurityConfig;
import com.securevault.entity.AuditLog;
import com.securevault.entity.User;
import com.securevault.exception.GlobalExceptionHandler;
import com.securevault.repository.UserRepository;
import com.securevault.service.AuditLogService;
import com.securevault.service.CustomUserDetailsService;
import com.securevault.service.JwtService;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AuditLogController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class AuditLogControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuditLogService auditLogService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getMyAuditLogs_successReturns200() throws Exception {
        User user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");

        AuditLog log = new AuditLog();
        log.setId(50L);
        log.setAction("LOGIN_SUCCESS");
        log.setDescription("User logged in successfully");
        log.setResourceType("AUTHENTICATION");
        log.setResourceId(null);
        log.setIpAddress("127.0.0.1");
        log.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));

        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(auditLogService.getUserAuditLogs(1L, "user@example.com"))
                .thenReturn(List.of(log));

        mockMvc.perform(get("/api/audit-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(50L))
                .andExpect(jsonPath("$[0].action").value("LOGIN_SUCCESS"))
                .andExpect(jsonPath("$[0].resourceType").value("AUTHENTICATION"))
                .andExpect(jsonPath("$[0].resourceId").doesNotExist())
                .andExpect(jsonPath("$[0].ipAddress").value("127.0.0.1"));

        verify(auditLogService).getUserAuditLogs(1L, "user@example.com");
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getMyAuditLogs_emptyListReturns200() throws Exception {
        User user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");
        when(userRepository.findByEmail("user@example.com")).thenReturn(Optional.of(user));
        when(auditLogService.getUserAuditLogs(1L, "user@example.com"))
                .thenReturn(List.of());

        mockMvc.perform(get("/api/audit-logs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    @WithMockUser(username = "missing@example.com", roles = "USER")
    void getMyAuditLogs_userNotFoundReturnsServerErrorForActualUnhandledException() throws Exception {
        when(userRepository.findByEmail("missing@example.com")).thenReturn(Optional.empty());

            assertThrows(ServletException.class,
                () -> mockMvc.perform(get("/api/audit-logs")));
    }

    @Test
    void getMyAuditLogs_missingAuthenticationReturns401() throws Exception {
        mockMvc.perform(get("/api/audit-logs"))
                .andExpect(status().isUnauthorized());
    }
}
