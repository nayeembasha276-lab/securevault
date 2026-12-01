package com.securevault.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CredentialRequest {

    @NotBlank(message = "Title is required")
    @Size(max = 100, message = "Title must not exceed 100 characters")
    private String title;

    @Size(max = 500, message = "Website must not exceed 500 characters")
    private String website;

    @NotBlank(message = "Username is required")
    @Size(max = 1000, message = "Username must not exceed 1000 characters")
    private String username;

    @NotBlank(message = "Password is required")
    @Size(max = 1000, message = "Password must not exceed 1000 characters")
    private String password;

    @Size(max = 5000, message = "Notes must not exceed 5000 characters")
    private String notes;

    private Long categoryId;
}