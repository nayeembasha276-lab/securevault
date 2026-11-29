package com.securevault.service;

import com.securevault.dto.CredentialRequest;
import com.securevault.repository.CredentialRepository;
import com.securevault.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import com.securevault.entity.Credential;
import com.securevault.entity.User;
import com.securevault.entity.Credential;
import com.securevault.dto.CredentialRequest;
import com.securevault.entity.User;
import com.securevault.service.EncryptionService;


import java.util.List;

@Service
@RequiredArgsConstructor
public class CredentialService {

    private final CredentialRepository credentialRepository;
    private final UserRepository userRepository;
    private final EncryptionService encryptionService;

    public List<Credential> getUserCredentials(String email) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        return credentialRepository.findByUserId(user.getId());
    }

    public Credential getCredentialById(String email, Long credentialId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        return credentialRepository.findByIdAndUserId(
                        credentialId,
                        user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Credential not found"));
    }

    public void deleteCredential(String email, Long credentialId) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() ->
                        new RuntimeException("User not found"));

        Credential credential = credentialRepository
                .findByIdAndUserId(credentialId, user.getId())
                .orElseThrow(() ->
                        new RuntimeException("Credential not found"));

        credentialRepository.delete(credential);
    }

    public Credential updateCredential(
            String email,
            Long credentialId,
            CredentialRequest request) {

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Credential credential = credentialRepository
                .findByIdAndUserId(credentialId, user.getId())
                .orElseThrow(() -> new RuntimeException("Credential not found"));

        credential.setTitle(request.getTitle());
        credential.setWebsite(request.getWebsite());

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
                .orElseThrow(() -> new RuntimeException("User not found"));

        Credential credential = new Credential();

        credential.setTitle(request.getTitle());
        credential.setWebsite(request.getWebsite());
        credential.setUser(user);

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

}