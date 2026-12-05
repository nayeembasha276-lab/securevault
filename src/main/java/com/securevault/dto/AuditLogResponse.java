package com.securevault.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class AuditLogResponse {

    private Long id;
    private String action;
    private String description;
    private String resourceType;
    private Long resourceId;
    private String ipAddress;
    private LocalDateTime createdAt;
}