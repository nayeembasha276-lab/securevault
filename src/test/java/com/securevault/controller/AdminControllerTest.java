package com.securevault.controller;

import com.securevault.config.SecurityConfig;
import com.securevault.dto.AdminUserResponse;
import com.securevault.exception.GlobalExceptionHandler;
import com.securevault.security.JwtAuthenticationFilter;
import com.securevault.security.RateLimitFilter;
import com.securevault.service.AdminUserService;
import com.securevault.service.CustomUserDetailsService;
import com.securevault.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AdminController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class AdminControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AdminUserService adminUserService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService customUserDetailsService;

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void getAllUsers_adminSuccessReturns200() throws Exception {
        AdminUserResponse response = adminResponse(1L, "user@example.com", "USER");
        when(adminUserService.getAllUsers()).thenReturn(List.of(response));

        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(1L))
                .andExpect(jsonPath("$[0].email").value("user@example.com"))
                .andExpect(jsonPath("$[0].role").value("USER"));

        verify(adminUserService).getAllUsers();
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getAllUsers_userRoleReturns403() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isForbidden());
    }

    @Test
    void getAllUsers_missingAuthenticationReturns401() throws Exception {
        mockMvc.perform(get("/api/admin/users"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void updateUserRole_successReturns200() throws Exception {
        AdminUserResponse response = adminResponse(2L, "target@example.com", "ADMIN");
        when(adminUserService.updateUserRole(eq(2L), any())).thenReturn(response);

        mockMvc.perform(patch("/api/admin/users/2/role")
                        .contentType("application/json")
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(2L))
                .andExpect(jsonPath("$.role").value("ADMIN"));
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void updateUserRole_invalidRoleReturns400() throws Exception {
        when(adminUserService.updateUserRole(eq(2L), org.mockito.ArgumentMatchers.argThat(request ->
                request != null && "SUPERADMIN".equals(request.getRole()))))
                .thenThrow(new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Role must be USER or ADMIN"));

        mockMvc.perform(patch("/api/admin/users/2/role")
                        .contentType("application/json")
                        .content("{\"role\":\"SUPERADMIN\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void updateUserRole_blankRoleReturns400() throws Exception {
        mockMvc.perform(patch("/api/admin/users/2/role")
                        .contentType("application/json")
                        .content("{\"role\":\"   \"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void updateUserRole_userNotFoundReturns404() throws Exception {
        when(adminUserService.updateUserRole(eq(99L), any()))
                .thenThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        mockMvc.perform(patch("/api/admin/users/99/role")
                        .contentType("application/json")
                        .content("{\"role\":\"USER\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void deleteUser_successReturns200() throws Exception {
        mockMvc.perform(delete("/api/admin/users/3"))
                .andExpect(status().isOk());

        verify(adminUserService).deleteUser(3L);
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void deleteUser_associatedCategoriesReturns409() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Cannot delete user because categories are associated with this account"))
                .when(adminUserService).deleteUser(3L);

        mockMvc.perform(delete("/api/admin/users/3"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message")
                        .value("Cannot delete user because categories are associated with this account"));
    }

    @Test
    @WithMockUser(username = "admin@example.com", roles = "ADMIN")
    void deleteUser_userNotFoundReturns404() throws Exception {
        org.mockito.Mockito.doThrow(new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"))
                .when(adminUserService).deleteUser(99L);

        mockMvc.perform(delete("/api/admin/users/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("User not found"));
    }

    private AdminUserResponse adminResponse(Long id, String email, String role) {
        AdminUserResponse response = new AdminUserResponse();
        response.setId(id);
        response.setEmail(email);
        response.setRole(role);
        response.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        return response;
    }
}
