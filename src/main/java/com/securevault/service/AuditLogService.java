package com.securevault.service;

import com.securevault.entity.AuditLog;
import com.securevault.entity.User;
import com.securevault.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void logEvent(
            User user,
            String action,
            String description,
            String resourceType,
            Long resourceId,
            String ipAddress) {

        AuditLog auditLog = new AuditLog();

        auditLog.setUser(user);
        auditLog.setAction(action);
        auditLog.setDescription(description);
        auditLog.setResourceType(resourceType);
        auditLog.setResourceId(resourceId);
        auditLog.setIpAddress(ipAddress);

        auditLogRepository.save(auditLog);
    }

    @Transactional
    public void logLoginAttempt(
            String email,
            String action,
            String description,
            String ipAddress) {

        AuditLog auditLog = new AuditLog();

        auditLog.setAttemptedEmail(email);
        auditLog.setAction(action);
        auditLog.setDescription(description);
        auditLog.setResourceType("AUTHENTICATION");
        auditLog.setIpAddress(ipAddress);

        auditLogRepository.save(auditLog);
    }

    @Transactional(readOnly = true)
    public List<AuditLog> getUserAuditLogs(Long userId, String email) {
        return auditLogRepository
                .findByUserIdOrAttemptedEmailOrderByCreatedAtDesc(
                        userId,
                        email
                );
    }
}