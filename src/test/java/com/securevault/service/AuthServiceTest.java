package com.securevault.service;

import com.securevault.dto.LoginRequest;
import com.securevault.dto.LoginResponse;
import com.securevault.dto.RegisterRequest;
import com.securevault.entity.User;
import com.securevault.exception.ConflictException;
import com.securevault.exception.UnauthorizedException;
import com.securevault.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String TEST_IP = "127.0.0.1";

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private HttpServletRequest httpServletRequest;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(
                userRepository,
                passwordEncoder,
                jwtService,
                auditLogService,
                httpServletRequest
        );
    }

    @Test
    void register_successfulUserRegistration() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("new@example.com");
        request.setPassword("plain-password");

        when(userRepository.existsByEmail("new@example.com")).thenReturn(false);
        when(passwordEncoder.encode("plain-password")).thenReturn("encoded-password");

        String result = authService.register(request);

        assertEquals("User registered successfully", result);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("new@example.com", userCaptor.getValue().getEmail());
        assertEquals("encoded-password", userCaptor.getValue().getPasswordHash());
    }

    @Test
    void register_duplicateEmailThrowsConflict() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("existing@example.com");
        request.setPassword("plain-password");

        when(userRepository.existsByEmail("existing@example.com")).thenReturn(true);

        ConflictException exception = assertThrows(
                ConflictException.class,
                () -> authService.register(request));

        assertEquals("Email already registered", exception.getMessage());
        verify(passwordEncoder, never()).encode(any());
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void login_successfulLogin() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("plain-password");

        User user = new User();
        user.setEmail("user@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole("USER");

        when(httpServletRequest.getRemoteAddr()).thenReturn(TEST_IP);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("plain-password", "encoded-password"))
                .thenReturn(true);
        when(jwtService.generateToken("user@example.com", "USER"))
                .thenReturn("test-token");

        LoginResponse response = authService.login(request);

        assertEquals("test-token", response.getToken());
        assertEquals("Bearer", response.getTokenType());
        verify(jwtService).generateToken("user@example.com", "USER");
    }

    @Test
    void login_invalidPasswordThrowsUnauthorized() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("wrong-password");

        User user = new User();
        user.setEmail("user@example.com");
        user.setPasswordHash("encoded-password");

        when(httpServletRequest.getRemoteAddr()).thenReturn(TEST_IP);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "encoded-password"))
                .thenReturn(false);

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> authService.login(request));

        assertEquals("Invalid email or password", exception.getMessage());
        verify(jwtService, never()).generateToken(any(), any());
        verify(auditLogService).logLoginAttempt(
                "user@example.com",
                "LOGIN_FAILED",
                "Invalid login credentials",
                TEST_IP
        );
    }

    @Test
    void login_nonExistingUserThrowsUnauthorized() {
        LoginRequest request = new LoginRequest();
        request.setEmail("missing@example.com");
        request.setPassword("plain-password");

        when(httpServletRequest.getRemoteAddr()).thenReturn(TEST_IP);
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        UnauthorizedException exception = assertThrows(
                UnauthorizedException.class,
                () -> authService.login(request));

        assertEquals("Invalid email or password", exception.getMessage());
        verify(passwordEncoder, never()).matches(any(), any());
        verify(jwtService, never()).generateToken(any(), any());
        verify(auditLogService).logLoginAttempt(
                "missing@example.com",
                "LOGIN_FAILED",
                "Invalid login credentials",
                TEST_IP
        );
    }

    @Test
    void register_passwordEncodingIsVerified() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("encoded@example.com");
        request.setPassword("plain-password");

        when(userRepository.existsByEmail("encoded@example.com")).thenReturn(false);
        when(passwordEncoder.encode("plain-password")).thenReturn("encoded-password");

        authService.register(request);

        verify(passwordEncoder).encode("plain-password");

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("encoded-password", userCaptor.getValue().getPasswordHash());
    }

    @Test
    void login_jwtGeneratedWithUserRole() {
        LoginRequest request = new LoginRequest();
        request.setEmail("admin@example.com");
        request.setPassword("plain-password");

        User user = new User();
        user.setEmail("admin@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole("ADMIN");

        when(httpServletRequest.getRemoteAddr()).thenReturn(TEST_IP);
        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("plain-password", "encoded-password"))
                .thenReturn(true);
        when(jwtService.generateToken("admin@example.com", "ADMIN"))
                .thenReturn("admin-token");

        LoginResponse response = authService.login(request);

        assertEquals("admin-token", response.getToken());
        verify(jwtService).generateToken("admin@example.com", "ADMIN");
    }

    @Test
    void register_savedUserUsesDefaultRole() {
        RegisterRequest request = new RegisterRequest();
        request.setEmail("role@example.com");
        request.setPassword("plain-password");

        when(userRepository.existsByEmail("role@example.com")).thenReturn(false);
        when(passwordEncoder.encode("plain-password")).thenReturn("encoded-password");

        authService.register(request);

        ArgumentCaptor<User> userCaptor = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(userCaptor.capture());
        assertEquals("USER", userCaptor.getValue().getRole());
    }

    @Test
    void login_successfulLoginLogsLoginSuccess() {
        LoginRequest request = new LoginRequest();
        request.setEmail("user@example.com");
        request.setPassword("plain-password");

        User user = new User();
        user.setEmail("user@example.com");
        user.setPasswordHash("encoded-password");
        user.setRole("USER");

        when(httpServletRequest.getRemoteAddr()).thenReturn(TEST_IP);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("plain-password", "encoded-password"))
                .thenReturn(true);
        when(jwtService.generateToken("user@example.com", "USER"))
                .thenReturn("test-token");

        authService.login(request);

        verify(auditLogService).logEvent(
                user,
                "LOGIN_SUCCESS",
                "User logged in successfully",
                "AUTHENTICATION",
                null,
                TEST_IP
        );
    }

    @Test
    void login_failedLoginLogsInvalidPasswordAndUnknownUser() {
        LoginRequest invalidPasswordRequest = new LoginRequest();
        invalidPasswordRequest.setEmail("user@example.com");
        invalidPasswordRequest.setPassword("wrong-password");

        User user = new User();
        user.setEmail("user@example.com");
        user.setPasswordHash("encoded-password");

        when(httpServletRequest.getRemoteAddr()).thenReturn(TEST_IP);
        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong-password", "encoded-password"))
                .thenReturn(false);

        assertThrows(UnauthorizedException.class,
                () -> authService.login(invalidPasswordRequest));

        verify(auditLogService).logLoginAttempt(
                "user@example.com",
                "LOGIN_FAILED",
                "Invalid login credentials",
                TEST_IP
        );

        LoginRequest unknownUserRequest = new LoginRequest();
        unknownUserRequest.setEmail("missing@example.com");
        unknownUserRequest.setPassword("plain-password");

        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        assertThrows(UnauthorizedException.class,
                () -> authService.login(unknownUserRequest));

        verify(auditLogService).logLoginAttempt(
                "missing@example.com",
                "LOGIN_FAILED",
                "Invalid login credentials",
                TEST_IP
        );
    }
}
