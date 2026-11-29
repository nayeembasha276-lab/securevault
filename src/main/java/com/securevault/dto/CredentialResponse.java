package com.securevault.dto;

import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
public class CredentialResponse {

    private Long id;

    private String title;

    private String website;

    private String username;

    private String password;

    private String notes;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}