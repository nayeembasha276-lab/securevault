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
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CredentialService {

    private final CredentialRepository credentialRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;
    private final CategoryRepository categoryRepository;

    public List<Credential> getUserCredentials(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        return credentialRepository.findByUserId(user.getId());
    }

    // Full-text Search + Offset Pagination + Sorting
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

        return credentialRepository.searchCredentials(
                user.getId(),
                sanitizedSearchTerm,
                sortBy,
                direction,
                pageable);
    }

    // Cursor Pagination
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

        return credentialRepository.findNextCredentials(
                user.getId(),
                cursor,
                sanitizedSearchTerm,
                pageable
        );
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

        return credentialRepository
                .findByUserIdAndCategory_Id(
                        user.getId(),
                        categoryId);
    }

    public Credential getCredentialById(
            String email,
            Long credentialId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        return credentialRepository.findByIdAndUserId(
                        credentialId,
                        user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Credential not found"));
    }

    public void deleteCredential(String email, Long credentialId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new ResourceNotFoundException("User not found"));

        Credential credential = credentialRepository
                .findByIdAndUserId(credentialId, user.getId())
                .orElseThrow(() ->
                        new ResourceNotFoundException("Credential not found"));

        credentialRepository.delete(credential);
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

        return credentialRepository.save(credential);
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

        return credentialRepository.save(credential);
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