package com.securevault.controller;

import com.securevault.config.SecurityConfig;
import com.securevault.dto.CredentialResponse;
import com.securevault.entity.Credential;
import com.securevault.exception.GlobalExceptionHandler;
import com.securevault.exception.ResourceNotFoundException;
import com.securevault.service.CredentialService;
import com.securevault.service.CustomUserDetailsService;
import com.securevault.service.JwtService;
import jakarta.servlet.ServletException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(CredentialController.class)
@Import({GlobalExceptionHandler.class, SecurityConfig.class})
class CredentialControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CredentialService credentialService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private CustomUserDetailsService userDetailsService;

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getUserCredentials_successReturns200() throws Exception {
        Credential credential = credential(10L);
        CredentialResponse response = credentialResponse(10L);
        when(credentialService.getUserCredentials("user@example.com"))
                .thenReturn(List.of(credential));
        when(credentialService.toResponse(credential)).thenReturn(response);

        mockMvc.perform(get("/api/credentials"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(10L))
                .andExpect(jsonPath("$[0].title").value("Gmail"));

        verify(credentialService).getUserCredentials("user@example.com");
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getCredentialsByCategory_successReturns200() throws Exception {
        Credential credential = credential(11L);
        when(credentialService.getCredentialsByCategory("user@example.com", 5L))
                .thenReturn(List.of(credential));
        when(credentialService.toResponse(credential)).thenReturn(credentialResponse(11L));

        mockMvc.perform(get("/api/credentials/by-category/5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(11L));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getCredentialById_successReturns200() throws Exception {
        Credential credential = credential(12L);
        when(credentialService.getCredentialById("user@example.com", 12L))
                .thenReturn(credential);
        when(credentialService.toResponse(credential)).thenReturn(credentialResponse(12L));

        mockMvc.perform(get("/api/credentials/12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(12L))
                .andExpect(jsonPath("$.title").value("Gmail"));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void getCredentialById_notFoundReturns404() throws Exception {
        when(credentialService.getCredentialById("user@example.com", 99L))
                .thenThrow(new ResourceNotFoundException("Credential not found"));

        mockMvc.perform(get("/api/credentials/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Credential not found"));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void searchCredentials_validParametersReturns200() throws Exception {
        Credential credential = credential(13L);
        when(credentialService.searchCredentials(
                eq("user@example.com"), eq("gmail"), eq("title"), eq("ASC"), any(Pageable.class)))
                .thenReturn(new PageImpl<>(List.of(credential)));
        when(credentialService.toResponse(credential)).thenReturn(credentialResponse(13L));

        mockMvc.perform(get("/api/credentials/search")
                        .param("searchTerm", "gmail")
                        .param("page", "0")
                        .param("size", "10")
                        .param("sortBy", "title")
                        .param("direction", "asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(13L));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void searchCredentials_negativePageReturnsServerErrorForActualUnhandledException() throws Exception {
        assertThrows(ServletException.class, () -> mockMvc.perform(get("/api/credentials/search")
                        .param("page", "-1")));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void searchCredentials_invalidSortFieldReturnsServerErrorForActualUnhandledException() throws Exception {
        assertThrows(ServletException.class, () -> mockMvc.perform(get("/api/credentials/search")
                        .param("sortBy", "websiteDomain")));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void searchCredentials_invalidDirectionReturnsServerErrorForActualUnhandledException() throws Exception {
        assertThrows(ServletException.class, () -> mockMvc.perform(get("/api/credentials/search")
                        .param("direction", "sideways")));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void cursorPagination_validParametersReturnsMap() throws Exception {
        Credential first = credential(14L);
        Credential second = credential(15L);
        when(credentialService.getNextCredentials(
                eq("user@example.com"), eq(10L), eq("mail"), any(Pageable.class)))
                .thenReturn(List.of(first, second));
        when(credentialService.toResponse(first)).thenReturn(credentialResponse(14L));
        when(credentialService.toResponse(second)).thenReturn(credentialResponse(15L));

        mockMvc.perform(get("/api/credentials/search/cursor")
                        .param("cursor", "10")
                        .param("searchTerm", "mail")
                        .param("size", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].id").value(14L))
                .andExpect(jsonPath("$.nextCursor").value(15L))
                .andExpect(jsonPath("$.hasNext").value(false));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void cursorPagination_invalidSizeReturnsServerErrorForActualUnhandledException() throws Exception {
        assertThrows(ServletException.class, () -> mockMvc.perform(get("/api/credentials/search/cursor")
                        .param("size", "101")));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void deleteCredential_successReturns204() throws Exception {
        mockMvc.perform(delete("/api/credentials/16"))
                .andExpect(status().isNoContent());

        verify(credentialService).deleteCredential("user@example.com", 16L);
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void updateCredential_successReturns200() throws Exception {
        Credential credential = credential(17L);
        when(credentialService.updateCredential(eq("user@example.com"), eq(17L), any()))
                .thenReturn(credential);
        when(credentialService.toResponse(credential)).thenReturn(credentialResponse(17L));

        mockMvc.perform(put("/api/credentials/17")
                        .contentType("application/json")
                        .content(validCredentialJson()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(17L))
                .andExpect(jsonPath("$.title").value("Gmail"));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void updateCredential_invalidBodyReturns400() throws Exception {
        mockMvc.perform(put("/api/credentials/17")
                        .contentType("application/json")
                        .content("{\"title\":\"\",\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void createCredential_successReturns201() throws Exception {
        Credential credential = credential(18L);
        when(credentialService.createCredential(eq("user@example.com"), any()))
                .thenReturn(credential);
        when(credentialService.toResponse(credential)).thenReturn(credentialResponse(18L));

        mockMvc.perform(post("/api/credentials")
                        .contentType("application/json")
                        .content(validCredentialJson()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(18L));
    }

    @Test
    @WithMockUser(username = "user@example.com", roles = "USER")
    void createCredential_invalidBodyReturns400() throws Exception {
        mockMvc.perform(post("/api/credentials")
                        .contentType("application/json")
                        .content("{\"title\":\"\",\"username\":\"\",\"password\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void credentialEndpoints_missingAuthenticationReturn401() throws Exception {
        mockMvc.perform(get("/api/credentials"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/credentials")
                        .contentType("application/json")
                        .content(validCredentialJson()))
                .andExpect(status().isUnauthorized());
    }

    private Credential credential(Long id) {
        Credential credential = new Credential();
        credential.setId(id);
        credential.setTitle("Gmail");
        credential.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        credential.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 12, 0));
        return credential;
    }

    private CredentialResponse credentialResponse(Long id) {
        CredentialResponse response = new CredentialResponse();
        response.setId(id);
        response.setTitle("Gmail");
        response.setUsername("decrypted-user");
        response.setPassword("decrypted-password");
        response.setCreatedAt(LocalDateTime.of(2026, 1, 1, 12, 0));
        response.setUpdatedAt(LocalDateTime.of(2026, 1, 2, 12, 0));
        return response;
    }

    private String validCredentialJson() {
        return "{\"title\":\"Gmail\",\"website\":\"https://mail.google.com\"," +
               "\"username\":\"user@example.com\",\"password\":\"secret-password\"," +
               "\"notes\":\"personal\",\"categoryId\":null}";
    }
}
