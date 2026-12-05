package com.securevault.service;

import com.securevault.dto.CredentialRequest;
import com.securevault.dto.CredentialResponse;
import com.securevault.entity.Category;
import com.securevault.entity.Credential;
import com.securevault.entity.User;
import com.securevault.exception.ResourceNotFoundException;
import com.securevault.repository.CategoryRepository;
import com.securevault.repository.CredentialRepository;
import com.securevault.repository.UserRepository;
import com.securevault.util.InputSanitizer;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CredentialService {

    private final CredentialRepository credentialRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;
    private final CategoryRepository categoryRepository;
    private final AuditLogService auditLogService;
    private final HttpServletRequest httpServletRequest;

    public List<Credential> getUserCredentials(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        List<Credential> credentials =
                credentialRepository.findByUserId(user.getId());

        auditLogService.logEvent(
                user,
                "CREDENTIALS_LISTED",
                "User accessed credential list",
                "CREDENTIAL_COLLECTION",
                null,
                httpServletRequest.getRemoteAddr()
        );

        return credentials;
    }

    public Page<Credential> searchCredentials(
            String email,
            String searchTerm,
            String sortBy,
            String direction,
            Pageable pageable) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        String sanitizedSearchTerm =
                InputSanitizer.sanitize(searchTerm);

        Page<Credential> credentials =
                credentialRepository.searchCredentials(
                        user.getId(),
                        sanitizedSearchTerm,
                        sortBy,
                        direction,
                        pageable
                );

        auditLogService.logEvent(
                user,
                "CREDENTIALS_SEARCHED",
                "User searched credentials",
                "CREDENTIAL_COLLECTION",
                null,
                httpServletRequest.getRemoteAddr()
        );

        return credentials;
    }

    public List<Credential> getNextCredentials(
            String email,
            Long cursor,
            String searchTerm,
            Pageable pageable) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        String sanitizedSearchTerm =
                InputSanitizer.sanitize(searchTerm);

        List<Credential> credentials =
                credentialRepository.findNextCredentials(
                        user.getId(),
                        cursor,
                        sanitizedSearchTerm,
                        pageable
                );

        auditLogService.logEvent(
                user,
                "CREDENTIALS_CURSOR_PAGINATED",
                "User accessed credentials using cursor pagination",
                "CREDENTIAL_COLLECTION",
                null,
                httpServletRequest.getRemoteAddr()
        );

        return credentials;
    }

    public List<Credential> getCredentialsByCategory(
            String email,
            Long categoryId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found"));

        if (!category.getUser().getId().equals(user.getId())) {
            throw new ResourceNotFoundException("Category not found");
        }

        List<Credential> credentials =
                credentialRepository.findByUserIdAndCategory_Id(
                        user.getId(),
                        categoryId
                );

        auditLogService.logEvent(
                user,
                "CREDENTIALS_CATEGORY_ACCESSED",
                "User accessed credentials by category",
                "CATEGORY",
                categoryId,
                httpServletRequest.getRemoteAddr()
        );

        return credentials;
    }

    public Credential getCredentialById(
            String email,
            Long credentialId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Credential credential = credentialRepository
                .findByIdAndUserId(credentialId, user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Credential not found"));
        auditLogService.logEvent(
                user,
                "CREDENTIAL_VIEWED",
                "Credential accessed successfully",
                "CREDENTIAL",
                credential.getId(),
                httpServletRequest.getRemoteAddr()
        );

        return credential;
    }

    @Transactional
    public void deleteCredential(String email, Long credentialId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Credential credential = credentialRepository
                .findByIdAndUserId(credentialId, user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Credential not found"));

        Long deletedCredentialId = credential.getId();

        credentialRepository.delete(credential);

        auditLogService.logEvent(
                user,
                "CREDENTIAL_DELETED",
                "Credential deleted successfully",
                "CREDENTIAL",
                deletedCredentialId,
                httpServletRequest.getRemoteAddr()
        );
    }

    public Credential updateCredential(
            String email,
            Long credentialId,
            CredentialRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Credential credential = credentialRepository
                .findByIdAndUserId(credentialId, user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Credential not found"));

        credential.setTitle(
                InputSanitizer.sanitize(request.getTitle()));

        credential.setWebsite(
                InputSanitizer.sanitize(request.getWebsite()));

        credential.setCategory(
                getCategoryForUser(
                        request.getCategoryId(),
                        user.getId()));

        credential.setEncryptedUsername(
                encryptionService.encrypt(request.getUsername()));

        credential.setEncryptedPassword(
                encryptionService.encrypt(request.getPassword()));

        if (request.getNotes() != null && !request.getNotes().isBlank()) {
            credential.setEncryptedNotes(
                    encryptionService.encrypt(request.getNotes()));
        } else {
            credential.setEncryptedNotes(null);
        }

        Credential updatedCredential =
                credentialRepository.save(credential);

        auditLogService.logEvent(
                user,
                "CREDENTIAL_UPDATED",
                "Credential updated successfully",
                "CREDENTIAL",
                updatedCredential.getId(),
                httpServletRequest.getRemoteAddr()
        );

        return updatedCredential;
    }

    public Credential createCredential(
            String email,
            CredentialRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Credential credential = new Credential();

        credential.setTitle(
                InputSanitizer.sanitize(request.getTitle()));

        credential.setWebsite(
                InputSanitizer.sanitize(request.getWebsite()));

        credential.setUser(user);

        credential.setCategory(
                getCategoryForUser(
                        request.getCategoryId(),
                        user.getId()));

        credential.setEncryptedUsername(
                encryptionService.encrypt(request.getUsername()));

        credential.setEncryptedPassword(
                encryptionService.encrypt(request.getPassword()));

        if (request.getNotes() != null && !request.getNotes().isBlank()) {
            credential.setEncryptedNotes(
                    encryptionService.encrypt(request.getNotes()));
        }
        Credential savedCredential =
                credentialRepository.save(credential);

        auditLogService.logEvent(
                user,
                "CREDENTIAL_CREATED",
                "Credential created successfully",
                "CREDENTIAL",
                savedCredential.getId(),
                httpServletRequest.getRemoteAddr()
        );
        return savedCredential;
    }

    private Category getCategoryForUser(
            Long categoryId,
            Long userId) {

        if (categoryId == null) {
            return null;
        }

        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found"));

        if (!category.getUser().getId().equals(userId)) {
            throw new ResourceNotFoundException("Category not found");
        }

        return category;
    }

    public CredentialResponse toResponse(Credential credential) {

        CredentialResponse response = new CredentialResponse();

        response.setId(credential.getId());
        response.setTitle(credential.getTitle());
        response.setWebsite(credential.getWebsite());

        response.setUsername(
                encryptionService.decrypt(
                        credential.getEncryptedUsername()));

        response.setPassword(
                encryptionService.decrypt(
                        credential.getEncryptedPassword()));

        if (credential.getEncryptedNotes() != null) {
            response.setNotes(
                    encryptionService.decrypt(
                            credential.getEncryptedNotes()));
        }

        response.setCreatedAt(credential.getCreatedAt());
        response.setUpdatedAt(credential.getUpdatedAt());

        return response;
    }
}