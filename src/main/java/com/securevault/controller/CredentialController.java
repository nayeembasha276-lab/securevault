 package com.securevault.controller;

import com.securevault.dto.CredentialRequest;
import com.securevault.dto.CredentialResponse;
import com.securevault.entity.Credential;
import com.securevault.service.CredentialService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

 @Tag(
         name = "Credential Management",
         description = "APIs for managing encrypted user credentials"
 )
 @SecurityRequirement(name = "bearerAuth")
@RestController
@RequestMapping("/api/credentials")
@RequiredArgsConstructor
public class CredentialController {

    private final CredentialService credentialService;

     @Operation(
             summary = "Get all credentials",
             description = "Retrieves all credentials belonging to the authenticated user"
     )
     @ApiResponses({
             @ApiResponse(responseCode = "200", description = "Credentials retrieved successfully"),
             @ApiResponse(responseCode = "401", description = "Unauthorized")
     })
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

     @Operation(
             summary = "Get credentials by category",
             description = "Retrieves credentials belonging to a specific category"
     )
     @ApiResponses({
             @ApiResponse(responseCode = "200", description = "Credentials retrieved successfully"),
             @ApiResponse(responseCode = "404", description = "Category not found")
     })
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

     @Operation(
             summary = "Get credential by ID",
             description = "Retrieves a specific credential using its ID"
     )
     @ApiResponses({
             @ApiResponse(responseCode = "200", description = "Credential retrieved successfully"),
             @ApiResponse(responseCode = "404", description = "Credential not found")
     })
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

     @Operation(
             summary = "Search credentials",
             description = "Searches credentials with offset pagination and sorting"
     )
     @ApiResponses({
             @ApiResponse(responseCode = "200", description = "Search completed successfully"),
             @ApiResponse(responseCode = "400", description = "Invalid search or pagination parameters")
     })
    // Full-text Search + Offset Pagination + Sorting
    @GetMapping("/search")
    public Page<CredentialResponse> searchCredentials(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "updatedAt") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        if (page < 0 || size < 1 || size > 100) {
            throw new IllegalArgumentException(
                    "Invalid pagination parameters");
        }

        if (!List.of("id", "title", "createdAt", "updatedAt")
                .contains(sortBy)) {
            throw new IllegalArgumentException("Invalid sort field");
        }

        String normalizedDirection =
                direction.toUpperCase(Locale.ROOT);

        if (!List.of("ASC", "DESC").contains(normalizedDirection)) {
            throw new IllegalArgumentException(
                    "Invalid sort direction");
        }

        // Sorting is handled inside the native SQL query.
        // Pageable is used only for offset and page size.
        Pageable pageable = PageRequest.of(page, size);

        Page<Credential> credentials =
                credentialService.searchCredentials(
                        userDetails.getUsername(),
                        searchTerm,
                        sortBy,
                        normalizedDirection,
                        pageable);

        return credentials.map(credentialService::toResponse);
    }

     @Operation(
             summary = "Get credentials using cursor pagination",
             description = "Retrieves credentials using cursor-based pagination"
     )
     @ApiResponses({
             @ApiResponse(responseCode = "200", description = "Credentials retrieved successfully"),
             @ApiResponse(responseCode = "400", description = "Invalid cursor parameters")
     })
    // Cursor Pagination
    @GetMapping("/search/cursor")
    public Map<String, Object> getCredentialsByCursor(
            @AuthenticationPrincipal UserDetails userDetails,
            @RequestParam(required = false) Long cursor,
            @RequestParam(required = false) String searchTerm,
            @RequestParam(defaultValue = "10") int size) {

        if (size < 1 || size > 100 || (cursor != null && cursor < 1)) {
            throw new IllegalArgumentException(
                    "Invalid cursor pagination parameters");
        }

        Pageable pageable = PageRequest.of(0, size + 1);

        List<Credential> credentials =
                credentialService.getNextCredentials(
                        userDetails.getUsername(),
                        cursor,
                        searchTerm,
                        pageable
                );

        boolean hasNext = credentials.size() > size;

        if (hasNext) {
            credentials = credentials.subList(0, size);
        }

        List<CredentialResponse> responses = credentials.stream()
                .map(credentialService::toResponse)
                .toList();

        Long nextCursor = credentials.isEmpty()
                ? null
                : credentials.get(credentials.size() - 1).getId();

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("data", responses);
        response.put("nextCursor", nextCursor);
        response.put("hasNext", hasNext);

        return response;
    }

     @Operation(
             summary = "Delete credential",
             description = "Deletes a credential belonging to the authenticated user"
     )
     @ApiResponses({
             @ApiResponse(responseCode = "204", description = "Credential deleted successfully"),
             @ApiResponse(responseCode = "404", description = "Credential not found")
     })
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCredential(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {

        credentialService.deleteCredential(
                userDetails.getUsername(),
                id);

        return ResponseEntity.noContent().build();
    }

     @Operation(
             summary = "Update credential",
             description = "Updates an existing credential"
     )
     @ApiResponses({
             @ApiResponse(responseCode = "200", description = "Credential updated successfully"),
             @ApiResponse(responseCode = "400", description = "Invalid request data"),
             @ApiResponse(responseCode = "404", description = "Credential not found")
     })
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

     @Operation(
             summary = "Create credential",
             description = "Creates and securely stores a new credential using AES-256-GCM encryption"
     )
     @ApiResponses({
             @ApiResponse(responseCode = "201", description = "Credential created successfully"),
             @ApiResponse(responseCode = "400", description = "Invalid request data"),
             @ApiResponse(responseCode = "401", description = "Unauthorized")
     })
    @PostMapping
    public ResponseEntity<CredentialResponse> createCredential(
            @AuthenticationPrincipal UserDetails userDetails,
            @Valid @RequestBody CredentialRequest request) {

        Credential credential = credentialService.createCredential(
                userDetails.getUsername(),
                request
        );

        CredentialResponse response =
                credentialService.toResponse(credential);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }
}