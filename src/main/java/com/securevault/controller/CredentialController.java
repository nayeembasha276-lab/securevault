package com.securevault.controller;

import com.securevault.dto.CredentialRequest;
import com.securevault.dto.CredentialResponse;
import com.securevault.entity.Credential;
import com.securevault.service.CredentialService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.http.ResponseEntity;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import jakarta.validation.Valid;

import java.util.List;

@RestController
@RequestMapping("/api/credentials")
@RequiredArgsConstructor
public class CredentialController {

    private final CredentialService credentialService;

    @GetMapping
    public List<CredentialResponse> getUserCredentials(
            @AuthenticationPrincipal UserDetails userDetails) {

        List<Credential> credentials =
                credentialService.getUserCredentials(
                        userDetails.getUsername());

        return credentials.stream()
                .map(credentialService::toResponse)
                .toList();
    }

    @GetMapping("/by-category/{categoryId}")
    public List<CredentialResponse> getCredentialsByCategory(
            @PathVariable Long categoryId,
            @AuthenticationPrincipal UserDetails userDetails) {

        List<Credential> credentials =
                credentialService.getCredentialsByCategory(
                        userDetails.getUsername(),
                        categoryId);

        return credentials.stream()
                .map(credentialService::toResponse)
                .toList();
    }

    @GetMapping("/{id}")
    public CredentialResponse getCredentialById(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        Credential credential =
                credentialService.getCredentialById(
                        userDetails.getUsername(),
                        id);

        return credentialService.toResponse(credential);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCredential(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        credentialService.deleteCredential(
                userDetails.getUsername(),
                id);

        return ResponseEntity.noContent().build();
    }

    @PutMapping("/{id}")
    public CredentialResponse updateCredential(
            @PathVariable Long id,
            @Valid @RequestBody CredentialRequest request,
            @AuthenticationPrincipal UserDetails userDetails) {

        Credential credential = credentialService.updateCredential(
                userDetails.getUsername(),
                id,
                request
        );

        return credentialService.toResponse(credential);
    }

    @PostMapping
    public ResponseEntity<CredentialResponse> createCredential(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CredentialRequest request) {

        Credential credential = credentialService.createCredential(
                userDetails.getUsername(),
                request
        );

        CredentialResponse response = credentialService.toResponse(credential);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}