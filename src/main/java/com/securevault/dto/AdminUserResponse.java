package com.securevault.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
public class AdminUserResponse {

    private Long id;
    private String email;
    private String role;
    private LocalDateTime createdAt;
}