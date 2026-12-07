package com.securevault.security;

import com.securevault.entity.User;
import com.securevault.repository.AuditLogRepository;
import com.securevault.repository.CategoryRepository;
import com.securevault.repository.CredentialRepository;
import com.securevault.repository.UserRepository;
import com.securevault.service.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigIntegrationTest {

    private static final String TOO_MANY_REQUESTS_BODY =
            "{\"status\":429,\"error\":\"Too Many Requests\","
                    + "\"message\":\"Rate limit exceeded. Maximum 100 requests per minute.\"}";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private AuditLogRepository auditLogRepository;

    @Autowired
    private CredentialRepository credentialRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @BeforeEach
    void cleanDatabase() {
        credentialRepository.deleteAll();
        categoryRepository.deleteAll();
        auditLogRepository.deleteAll();
        userRepository.deleteAll();
        userRepository.flush();
    }

    @AfterEach
    void cleanDatabaseAfterTest() {
        credentialRepository.deleteAll();
        categoryRepository.deleteAll();
        auditLogRepository.deleteAll();
        userRepository.deleteAll();
        userRepository.flush();
    }

    @Test
    void publicRegistrationWithoutJwtReturns201() throws Exception {
        String email = "register-public@example.com";

        mockMvc.perform(post("/api/auth/register")
                        .contentType("application/json")
                        .content("{\"email\":\"" + email
                                + "\",\"password\":\"Password1\"}"))
                .andExpect(status().isCreated())
                .andExpect(content().string("User registered successfully"));

        assertTrue(userRepository.findByEmail(email).isPresent());
    }

    @Test
    void publicLoginWithoutJwtReturns200() throws Exception {
        String email = "login-public@example.com";
        saveUser(email, "USER", passwordEncoder.encode("Password1"));

        mockMvc.perform(post("/api/auth/login")
                        .contentType("application/json")
                        .content("{\"email\":\"" + email
                                + "\",\"password\":\"Password1\"}"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type",
                        org.hamcrest.Matchers.containsString("application/json")
                ))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.token").exists())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$.tokenType").value("Bearer"));
    }

    @Test
    void protectedEndpointWithoutJwtReturns401() throws Exception {
        mockMvc.perform(get("/api/test"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validUserJwtAccessesTestEndpointWith200() throws Exception {
        String email = "valid-user@example.com";
        saveUser(email, "USER", passwordEncoder.encode("Password1"));
        String token = jwtService.generateToken(email, "USER");

        mockMvc.perform(get("/api/test")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(content().string("JWT Authentication is working!"));
    }

    @Test
    void validAdminJwtAccessesAdminEndpointWith200() throws Exception {
        String email = "valid-admin@example.com";
        saveUser(email, "ADMIN", passwordEncoder.encode("Password1"));
        saveUser("listed-user@example.com", "USER",
                passwordEncoder.encode("Password1"));
        String token = jwtService.generateToken(email, "ADMIN");

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$[0].email").exists())
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .jsonPath("$[?(@.email == '" + email + "')].role")
                        .value(org.hamcrest.Matchers.contains("ADMIN")));
    }

    @Test
    void validUserJwtAccessesAdminEndpointWith403() throws Exception {
        String email = "valid-user-admin-check@example.com";
        saveUser(email, "USER", passwordEncoder.encode("Password1"));
        String token = jwtService.generateToken(email, "USER");

        mockMvc.perform(get("/api/admin/users")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void malformedJwtAccessesProtectedEndpointWith401() throws Exception {
        mockMvc.perform(get("/api/test")
                        .header("Authorization", "Bearer malformed-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void swaggerAndOpenApiEndpointsAreAccessibleWithoutJwt() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers
                        .status().is3xxRedirection());

        mockMvc.perform(get("/swagger-ui/index.html"))
                .andExpect(result -> assertTrue(
                        result.getResponse().getStatus() >= 200
                                && result.getResponse().getStatus() < 400
                ));
    }

    @Test
    void realRateLimitFilterAllows100AndRejects101stRequest() throws Exception {
        String email = "rate-limit-user@example.com";
        saveUser(email, "USER", passwordEncoder.encode("Password1"));
        String token = jwtService.generateToken(email, "USER");

        for (int requestNumber = 1; requestNumber <= 100; requestNumber++) {
            MvcResult result = mockMvc.perform(get("/api/test")
                            .header("Authorization", "Bearer " + token))
                    .andExpect(status().isOk())
                    .andExpect(header().string("X-RateLimit-Limit", "100"))
                    .andExpect(header().string(
                            "X-RateLimit-Remaining",
                            String.valueOf(100 - requestNumber)
                    ))
                    .andReturn();

            assertEquals("JWT Authentication is working!",
                    result.getResponse().getContentAsString());
        }

        mockMvc.perform(get("/api/test")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().string("X-RateLimit-Limit", "100"))
                .andExpect(header().string("X-RateLimit-Remaining", "0"))
                .andExpect(header().string("Content-Type",
                        org.hamcrest.Matchers.containsString("application/json")))
                .andExpect(content().string(TOO_MANY_REQUESTS_BODY));
    }

    private User saveUser(String email, String role, String passwordHash) {
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordHash);
        user.setRole(role);
        return userRepository.saveAndFlush(user);
    }
}
