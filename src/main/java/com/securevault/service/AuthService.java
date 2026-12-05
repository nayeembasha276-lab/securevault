package com.securevault.service;

import com.securevault.dto.RegisterRequest;
import com.securevault.entity.User;
import com.securevault.repository.UserRepository;
import com.securevault.dto.LoginRequest;
import com.securevault.dto.LoginResponse;
import com.securevault.exception.ConflictException;
import com.securevault.exception.UnauthorizedException;

import jakarta.servlet.http.HttpServletRequest;

import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditLogService auditLogService;
    private final HttpServletRequest httpServletRequest;

    public String register(RegisterRequest request) {

        if (userRepository.existsByEmail(request.getEmail())) {
            throw new ConflictException("Email already registered");
        }

        User user = new User();
        user.setEmail(request.getEmail());
        user.setPasswordHash(
                passwordEncoder.encode(request.getPassword())
        );

        userRepository.save(user);

        return "User registered successfully";
    }

    public LoginResponse login(LoginRequest request) {

        String email = request.getEmail();
        String ipAddress = httpServletRequest.getRemoteAddr();

        User user = userRepository.findByEmail(email)
                .orElse(null);

        if (user == null) {
            auditLogService.logLoginAttempt(
                    email,
                    "LOGIN_FAILED",
                    "Invalid login credentials",
                    ipAddress
            );

            throw new UnauthorizedException(
                    "Invalid email or password"
            );
        }

        if (!passwordEncoder.matches(
                request.getPassword(),
                user.getPasswordHash())) {

            auditLogService.logLoginAttempt(
                    email,
                    "LOGIN_FAILED",
                    "Invalid login credentials",
                    ipAddress
            );

            throw new UnauthorizedException(
                    "Invalid email or password"
            );
        }

        auditLogService.logEvent(
                user,
                "LOGIN_SUCCESS",
                "User logged in successfully",
                "AUTHENTICATION",
                null,
                ipAddress
        );

        String token = jwtService.generateToken(
                user.getEmail(),
                user.getRole()
        );

        return new LoginResponse(token, "Bearer");
    }
}