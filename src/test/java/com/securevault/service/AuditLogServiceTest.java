package com.securevault.service;

import com.securevault.entity.AuditLog;
import com.securevault.entity.User;
import com.securevault.repository.AuditLogRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepository auditLogRepository;

    private AuditLogService auditLogService;

    @BeforeEach
    void setUp() {
        auditLogService = new AuditLogService(auditLogRepository);
    }

    @Test
    void logEvent_successfullyCreatesAuditLog() {
        User user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");

        LocalDateTime testStart = LocalDateTime.now();

        auditLogService.logEvent(
                user,
                "CREDENTIAL_CREATED",
                "Credential created successfully",
                "CREDENTIAL",
                42L,
                "127.0.0.1"
        );

        LocalDateTime testEnd = LocalDateTime.now();
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertSame(user, saved.getUser());
        assertEquals("CREDENTIAL_CREATED", saved.getAction());
        assertEquals("Credential created successfully", saved.getDescription());
        assertEquals("CREDENTIAL", saved.getResourceType());
        assertEquals(42L, saved.getResourceId());
        assertEquals("127.0.0.1", saved.getIpAddress());
        assertNull(saved.getAttemptedEmail());
        assertNotNull(saved.getCreatedAt());
        assertFalse(saved.getCreatedAt().isBefore(testStart));
        assertFalse(saved.getCreatedAt().isAfter(testEnd));
    }

    @Test
    void logEvent_resourceIdCanBeNull() {
        User user = new User();
        user.setId(2L);

        LocalDateTime testStart = LocalDateTime.now();

        auditLogService.logEvent(
                user,
                "LOGIN_SUCCESS",
                "User logged in successfully",
                "AUTHENTICATION",
                null,
                "192.168.1.10"
        );

        LocalDateTime testEnd = LocalDateTime.now();
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertSame(user, saved.getUser());
        assertEquals("LOGIN_SUCCESS", saved.getAction());
        assertEquals("User logged in successfully", saved.getDescription());
        assertEquals("AUTHENTICATION", saved.getResourceType());
        assertNull(saved.getResourceId());
        assertEquals("192.168.1.10", saved.getIpAddress());
        assertNotNull(saved.getCreatedAt());
        assertFalse(saved.getCreatedAt().isBefore(testStart));
        assertFalse(saved.getCreatedAt().isAfter(testEnd));
    }

    @Test
    void logLoginAttempt_successfullyCreatesAuditLog() {
        LocalDateTime testStart = LocalDateTime.now();

        auditLogService.logLoginAttempt(
                "failed@example.com",
                "LOGIN_FAILED",
                "Invalid login credentials",
                "10.0.0.25"
        );

        LocalDateTime testEnd = LocalDateTime.now();
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertEquals("failed@example.com", saved.getAttemptedEmail());
        assertEquals("LOGIN_FAILED", saved.getAction());
        assertEquals("Invalid login credentials", saved.getDescription());
        assertEquals("AUTHENTICATION", saved.getResourceType());
        assertEquals("10.0.0.25", saved.getIpAddress());
        assertNull(saved.getUser());
        assertNull(saved.getResourceId());
        assertNotNull(saved.getCreatedAt());
        assertFalse(saved.getCreatedAt().isBefore(testStart));
        assertFalse(saved.getCreatedAt().isAfter(testEnd));
    }

    @Test
    void logLoginAttempt_attemptedEmailCanBeNull() {
        LocalDateTime testStart = LocalDateTime.now();

        auditLogService.logLoginAttempt(
                null,
                "LOGIN_FAILED",
                "Invalid login credentials",
                "10.0.0.26"
        );

        LocalDateTime testEnd = LocalDateTime.now();
        ArgumentCaptor<AuditLog> captor = ArgumentCaptor.forClass(AuditLog.class);
        verify(auditLogRepository).save(captor.capture());

        AuditLog saved = captor.getValue();
        assertNull(saved.getAttemptedEmail());
        assertEquals("LOGIN_FAILED", saved.getAction());
        assertEquals("Invalid login credentials", saved.getDescription());
        assertEquals("AUTHENTICATION", saved.getResourceType());
        assertEquals("10.0.0.26", saved.getIpAddress());
        assertNotNull(saved.getCreatedAt());
        assertFalse(saved.getCreatedAt().isBefore(testStart));
        assertFalse(saved.getCreatedAt().isAfter(testEnd));
    }

    @Test
    void getUserAuditLogs_returnsMatchingLogs() {
        AuditLog first = new AuditLog();
        first.setId(10L);
        first.setAction("CREDENTIAL_VIEWED");

        AuditLog second = new AuditLog();
        second.setId(11L);
        second.setAction("CREDENTIAL_UPDATED");

        List<AuditLog> repositoryResult = List.of(first, second);
        when(auditLogRepository
                .findByUserIdOrAttemptedEmailOrderByCreatedAtDesc(
                        7L,
                        "user@example.com"
                ))
                .thenReturn(repositoryResult);

        List<AuditLog> result = auditLogService.getUserAuditLogs(
                7L,
                "user@example.com"
        );

        assertSame(repositoryResult, result);
        assertEquals(2, result.size());
        assertSame(first, result.get(0));
        assertSame(second, result.get(1));
        verify(auditLogRepository)
                .findByUserIdOrAttemptedEmailOrderByCreatedAtDesc(
                        7L,
                        "user@example.com"
                );
    }

    @Test
    void getUserAuditLogs_emptyListReturnsEmptyList() {
        when(auditLogRepository
                .findByUserIdOrAttemptedEmailOrderByCreatedAtDesc(
                        8L,
                        "empty@example.com"
                ))
                .thenReturn(List.of());

        List<AuditLog> result = auditLogService.getUserAuditLogs(
                8L,
                "empty@example.com"
        );

        assertTrue(result.isEmpty());
        verify(auditLogRepository)
                .findByUserIdOrAttemptedEmailOrderByCreatedAtDesc(
                        8L,
                        "empty@example.com"
                );
    }

    @Test
    void logEvent_repositoryFailureIsPropagated() {
        User user = new User();
        RuntimeException repositoryFailure =
                new RuntimeException("audit repository unavailable");

        when(auditLogRepository.save(any(AuditLog.class)))
                .thenThrow(repositoryFailure);

        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> auditLogService.logEvent(
                        user,
                        "CATEGORY_CREATED",
                        "Category created successfully",
                        "CATEGORY",
                        15L,
                        "127.0.0.1"
                )
        );

        assertSame(repositoryFailure, thrown);
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void logLoginAttempt_repositoryFailureIsPropagated() {
        RuntimeException repositoryFailure =
                new RuntimeException("audit repository unavailable");

        when(auditLogRepository.save(any(AuditLog.class)))
                .thenThrow(repositoryFailure);

        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> auditLogService.logLoginAttempt(
                        "failed@example.com",
                        "LOGIN_FAILED",
                        "Invalid login credentials",
                        "127.0.0.1"
                )
        );

        assertSame(repositoryFailure, thrown);
        verify(auditLogRepository).save(any(AuditLog.class));
    }

    @Test
    void getUserAuditLogs_repositoryFailureIsPropagated() {
        RuntimeException repositoryFailure =
                new RuntimeException("audit repository unavailable");

        when(auditLogRepository
                .findByUserIdOrAttemptedEmailOrderByCreatedAtDesc(
                        9L,
                        "failure@example.com"
                ))
                .thenThrow(repositoryFailure);

        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> auditLogService.getUserAuditLogs(
                        9L,
                        "failure@example.com"
                )
        );

        assertSame(repositoryFailure, thrown);
        verify(auditLogRepository)
                .findByUserIdOrAttemptedEmailOrderByCreatedAtDesc(
                        9L,
                        "failure@example.com"
                );
    }
}

