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
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CredentialServiceTest {

    private static final String TEST_IP = "127.0.0.1";

    @Mock
    private CredentialRepository credentialRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private EncryptionService encryptionService;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private AuditLogService auditLogService;

    @Mock
    private HttpServletRequest httpServletRequest;

    private CredentialService credentialService;

    private User user;

    @BeforeEach
    void setUp() {
        credentialService = new CredentialService(
                credentialRepository,
                userRepository,
                encryptionService,
                categoryRepository,
                auditLogService,
                httpServletRequest
        );

        user = new User();
        user.setId(1L);
        user.setEmail("user@example.com");

        lenient().when(httpServletRequest.getRemoteAddr()).thenReturn(TEST_IP);
    }

    @Test
    void createCredential_successfullyCreatesCredential() {
        CredentialRequest request = credentialRequest("  Gmail  ", null);

        lenient().when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        lenient().when(encryptionService.encrypt("test-user")).thenReturn("encrypted-user");
        lenient().when(encryptionService.encrypt("test-password")).thenReturn("encrypted-password");
        lenient().when(encryptionService.encrypt("test-notes")).thenReturn("encrypted-notes");
        lenient().when(credentialRepository.save(any(Credential.class))).thenAnswer(invocation -> {
            Credential saved = invocation.getArgument(0);
            saved.setId(10L);
            return saved;
        });

        Credential result = credentialService.createCredential("user@example.com", request);

        assertEquals(10L, result.getId());
        assertEquals("Gmail", result.getTitle());
        assertSame(user, result.getUser());
        assertNull(result.getCategory());

        ArgumentCaptor<Credential> captor = ArgumentCaptor.forClass(Credential.class);
        verify(credentialRepository).save(captor.capture());
        assertEquals("Gmail", captor.getValue().getTitle());
        assertEquals("encrypted-user", captor.getValue().getEncryptedUsername());
        assertEquals("encrypted-password", captor.getValue().getEncryptedPassword());
        assertEquals("encrypted-notes", captor.getValue().getEncryptedNotes());
    }

    @Test
    void getCredentialById_returnsOwnedCredential() {
        Credential credential = credential(20L);

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(credentialRepository.findByIdAndUserId(20L, 1L))
                .thenReturn(Optional.of(credential));

        Credential result = credentialService.getCredentialById("user@example.com", 20L);

        assertSame(credential, result);
        verify(auditLogService).logEvent(
                user,
                "CREDENTIAL_VIEWED",
                "Credential accessed successfully",
                "CREDENTIAL",
                20L,
                TEST_IP
        );
    }

    @Test
    void updateCredential_successfullyUpdatesOwnedCredential() {
        Credential credential = credential(30L);
        CredentialRequest request = credentialRequest("  Updated Bank  ", null);

        lenient().when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        lenient().when(credentialRepository.findByIdAndUserId(30L, 1L))
                .thenReturn(Optional.of(credential));
        lenient().when(encryptionService.encrypt("test-user")).thenReturn("new-encrypted-user");
        lenient().when(encryptionService.encrypt("test-password")).thenReturn("new-encrypted-password");
        lenient().when(encryptionService.encrypt("test-notes")).thenReturn("new-encrypted-notes");
        lenient().when(credentialRepository.save(credential)).thenReturn(credential);

        Credential result = credentialService.updateCredential(
                "user@example.com", 30L, request);

        assertEquals("Updated Bank", result.getTitle());
        assertEquals("new-encrypted-user", result.getEncryptedUsername());
        assertEquals("new-encrypted-password", result.getEncryptedPassword());
        assertEquals("new-encrypted-notes", result.getEncryptedNotes());

        verify(auditLogService).logEvent(
                user,
                "CREDENTIAL_UPDATED",
                "Credential updated successfully",
                "CREDENTIAL",
                30L,
                TEST_IP
        );
    }

    @Test
    void deleteCredential_successfullyDeletesOwnedCredential() {
        Credential credential = credential(40L);

        lenient().when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        lenient().when(credentialRepository.findByIdAndUserId(40L, 1L))
                .thenReturn(Optional.of(credential));

        credentialService.deleteCredential("user@example.com", 40L);

        verify(credentialRepository).delete(credential);
        verify(auditLogService).logEvent(
                user,
                "CREDENTIAL_DELETED",
                "Credential deleted successfully",
                "CREDENTIAL",
                40L,
                TEST_IP
        );
    }

    @Test
    void getCredentialById_userCannotAccessAnotherUsersCredential() {
        lenient().when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        lenient().when(credentialRepository.findByIdAndUserId(50L, 1L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> credentialService.getCredentialById("user@example.com", 50L));

        assertEquals("Credential not found", exception.getMessage());
        verify(auditLogService, never()).logEvent(
                any(), any(), any(), any(), any(), any());
    }

    @Test
    void getCredentialById_credentialNotFound() {
        lenient().when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        lenient().when(credentialRepository.findByIdAndUserId(60L, 1L))
                .thenReturn(Optional.empty());

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> credentialService.getCredentialById("user@example.com", 60L));

        assertEquals("Credential not found", exception.getMessage());
    }

    @Test
    void createCredential_encryptsCredentialDataBeforeSaving() {
        CredentialRequest request = credentialRequest("Secure Site", null);

        lenient().when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        lenient().when(encryptionService.encrypt("test-user")).thenReturn("encrypted-user");
        lenient().when(encryptionService.encrypt("test-password")).thenReturn("encrypted-password");
        lenient().when(encryptionService.encrypt("test-notes")).thenReturn("encrypted-notes");
        lenient().when(credentialRepository.save(any(Credential.class))).thenAnswer(invocation -> {
            Credential saved = invocation.getArgument(0);
            saved.setId(70L);
            return saved;
        });

        credentialService.createCredential("user@example.com", request);

        verify(encryptionService).encrypt("test-user");
        verify(encryptionService).encrypt("test-password");
        verify(encryptionService).encrypt("test-notes");

        ArgumentCaptor<Credential> captor = ArgumentCaptor.forClass(Credential.class);
        verify(credentialRepository).save(captor.capture());
        Credential saved = captor.getValue();
        assertEquals("encrypted-user", saved.getEncryptedUsername());
        assertEquals("encrypted-password", saved.getEncryptedPassword());
        assertEquals("encrypted-notes", saved.getEncryptedNotes());
    }

    @Test
    void toResponse_decryptsCredentialData() {
        Credential credential = credential(80L);
        credential.setEncryptedUsername("cipher-user");
        credential.setEncryptedPassword("cipher-password");
        credential.setEncryptedNotes("cipher-notes");

        when(encryptionService.decrypt("cipher-user")).thenReturn("plain-user");
        when(encryptionService.decrypt("cipher-password")).thenReturn("plain-password");
        when(encryptionService.decrypt("cipher-notes")).thenReturn("plain-notes");

        CredentialResponse response = credentialService.toResponse(credential);

        assertEquals("plain-user", response.getUsername());
        assertEquals("plain-password", response.getPassword());
        assertEquals("plain-notes", response.getNotes());
        verify(encryptionService).decrypt("cipher-user");
        verify(encryptionService).decrypt("cipher-password");
        verify(encryptionService).decrypt("cipher-notes");
    }

    @Test
    void searchCredentials_sanitizesSearchAndUsesPagination() {
        Pageable pageable = PageRequest.of(2, 10);
        Page<Credential> page = new PageImpl<>(List.of(credential(90L)), pageable, 21);

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(credentialRepository.searchCredentials(
                1L,
                "gmail",
                "title",
                "ASC",
                pageable
        )).thenReturn(page);

        Page<Credential> result = credentialService.searchCredentials(
                "user@example.com",
                "  gmail\u0000  ",
                "title",
                "ASC",
                pageable
        );

        assertSame(page, result);
        assertEquals(21, result.getTotalElements());
        assertEquals(2, result.getNumber());
        verify(credentialRepository).searchCredentials(
                1L, "gmail", "title", "ASC", pageable);
        verify(auditLogService).logEvent(
                user,
                "CREDENTIALS_SEARCHED",
                "User searched credentials",
                "CREDENTIAL_COLLECTION",
                null,
                TEST_IP
        );
    }

    @Test
    void getCredentialsByCategory_enforcesCategoryOwnership() {
        Category ownedCategory = new Category();
        ownedCategory.setId(100L);
        ownedCategory.setUser(user);

        Category anotherUsersCategory = new Category();
        anotherUsersCategory.setId(101L);
        User anotherUser = new User();
        anotherUser.setId(2L);
        anotherUsersCategory.setUser(anotherUser);

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(categoryRepository.findById(100L))
                .thenReturn(Optional.of(ownedCategory));
        when(categoryRepository.findById(101L))
                .thenReturn(Optional.of(anotherUsersCategory));
        when(credentialRepository.findByUserIdAndCategory_Id(1L, 100L))
                .thenReturn(List.of(credential(100L)));

        List<Credential> result = credentialService.getCredentialsByCategory(
                "user@example.com", 100L);

        assertFalse(result.isEmpty());
        verify(credentialRepository).findByUserIdAndCategory_Id(1L, 100L);
        verify(auditLogService).logEvent(
                user,
                "CREDENTIALS_CATEGORY_ACCESSED",
                "User accessed credentials by category",
                "CATEGORY",
                100L,
                TEST_IP
        );

        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> credentialService.getCredentialsByCategory(
                        "user@example.com", 101L));
        assertEquals("Category not found", exception.getMessage());
    }

    @Test
    void pagination_supportsOffsetAndCursorPagination() {
        Pageable offsetPageable = PageRequest.of(1, 5);
        Page<Credential> offsetPage = new PageImpl<>(
                List.of(credential(110L)), offsetPageable, 11);

        Pageable cursorPageable = PageRequest.of(0, 6);

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(credentialRepository.searchCredentials(
                1L,
                "bank",
                "updatedAt",
                "DESC",
                offsetPageable
        )).thenReturn(offsetPage);
        when(credentialRepository.findNextCredentials(
                1L,
                200L,
                "bank",
                cursorPageable
        )).thenReturn(List.of(credential(110L)));

        Page<Credential> offsetResult = credentialService.searchCredentials(
                "user@example.com",
                "  bank  ",
                "updatedAt",
                "DESC",
                offsetPageable
        );

        List<Credential> cursorResult = credentialService.getNextCredentials(
                "user@example.com",
                200L,
                "  bank  ",
                cursorPageable
        );

        assertEquals(11, offsetResult.getTotalElements());
        assertEquals(1, offsetResult.getNumber());
        assertEquals(1, cursorResult.size());
        verify(credentialRepository).searchCredentials(
                1L, "bank", "updatedAt", "DESC", offsetPageable);
        verify(credentialRepository).findNextCredentials(
                1L, 200L, "bank", cursorPageable);
        verify(auditLogService).logEvent(
                user,
                "CREDENTIALS_SEARCHED",
                "User searched credentials",
                "CREDENTIAL_COLLECTION",
                null,
                TEST_IP
        );
        verify(auditLogService).logEvent(
                user,
                "CREDENTIALS_CURSOR_PAGINATED",
                "User accessed credentials using cursor pagination",
                "CREDENTIAL_COLLECTION",
                null,
                TEST_IP
        );
    }

    @Test
    void auditLogging_logsExactCredentialOperationArguments() {
        Credential credential = credential(120L);

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));
        when(credentialRepository.findByUserId(1L))
                .thenReturn(List.of(credential));
        when(credentialRepository.findByIdAndUserId(120L, 1L))
                .thenReturn(Optional.of(credential));

        credentialService.getUserCredentials("user@example.com");
        credentialService.getCredentialById("user@example.com", 120L);
        credentialService.deleteCredential("user@example.com", 120L);

        verify(auditLogService).logEvent(
                user,
                "CREDENTIALS_LISTED",
                "User accessed credential list",
                "CREDENTIAL_COLLECTION",
                null,
                TEST_IP
        );
        verify(auditLogService).logEvent(
                user,
                "CREDENTIAL_VIEWED",
                "Credential accessed successfully",
                "CREDENTIAL",
                120L,
                TEST_IP
        );
        verify(auditLogService).logEvent(
                user,
                "CREDENTIAL_DELETED",
                "Credential deleted successfully",
                "CREDENTIAL",
                120L,
                TEST_IP
        );
    }

    private CredentialRequest credentialRequest(String title, Long categoryId) {
        CredentialRequest request = new CredentialRequest();
        request.setTitle(title);
        request.setWebsite("https://example.com");
        request.setUsername("test-user");
        request.setPassword("test-password");
        request.setNotes("test-notes");
        request.setCategoryId(categoryId);
        return request;
    }

    private Credential credential(Long id) {
        Credential credential = new Credential();
        credential.setId(id);
        credential.setTitle("Credential " + id);
        credential.setWebsite("https://example.com");
        credential.setUser(user);
        return credential;
    }
}

