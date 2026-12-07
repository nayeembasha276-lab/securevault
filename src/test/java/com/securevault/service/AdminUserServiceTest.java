package com.securevault.service;

import com.securevault.dto.AdminUserResponse;
import com.securevault.dto.RoleUpdateRequest;
import com.securevault.entity.User;
import com.securevault.repository.CategoryRepository;
import com.securevault.repository.UserRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminUserServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private CategoryRepository categoryRepository;

    private AdminUserService adminUserService;

    @BeforeEach
    void setUp() {
        adminUserService = new AdminUserService(userRepository, categoryRepository);
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void getAllUsers_successfullyListsUsers() {
        LocalDateTime createdAt = LocalDateTime.of(2026, 1, 1, 12, 0);
        User first = user(1L, "first@example.com", "USER", createdAt);
        User second = user(2L, "second@example.com", "ADMIN", createdAt.plusDays(1));

        when(userRepository.findAll()).thenReturn(List.of(first, second));

        List<AdminUserResponse> result = adminUserService.getAllUsers();

        assertEquals(2, result.size());
        assertEquals(1L, result.getFirst().getId());
        assertEquals("first@example.com", result.getFirst().getEmail());
        assertEquals("USER", result.getFirst().getRole());
        assertEquals(createdAt, result.getFirst().getCreatedAt());
        assertEquals(2L, result.getLast().getId());
        assertEquals("second@example.com", result.getLast().getEmail());
        assertEquals("ADMIN", result.getLast().getRole());
        assertEquals(createdAt.plusDays(1), result.getLast().getCreatedAt());
        verify(userRepository).findAll();
    }

    @Test
    void getAllUsers_emptyListReturnsEmptyResponse() {
        when(userRepository.findAll()).thenReturn(List.of());

        List<AdminUserResponse> result = adminUserService.getAllUsers();

        assertTrue(result.isEmpty());
        verify(userRepository).findAll();
    }

    @Test
    void updateUserRole_validRoleUpdatesAndReturnsUser() {
        User user = user(1L, "user@example.com", "USER",
                LocalDateTime.of(2026, 2, 1, 12, 0));
        RoleUpdateRequest request = roleRequest("  admin  ");

        when(userRepository.findById(1L)).thenReturn(Optional.of(user));

        AdminUserResponse result = adminUserService.updateUserRole(1L, request);

        assertEquals("ADMIN", user.getRole());
        assertEquals(1L, result.getId());
        assertEquals("user@example.com", result.getEmail());
        assertEquals("ADMIN", result.getRole());
        assertEquals(user.getCreatedAt(), result.getCreatedAt());
        verify(userRepository).findById(1L);
    }

    @Test
    void updateUserRole_invalidRoleThrowsBadRequest() {
        RoleUpdateRequest request = roleRequest("SUPERADMIN");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminUserService.updateUserRole(1L, request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Role must be USER or ADMIN", exception.getReason());
        verify(userRepository, never()).findById(1L);
    }

    @Test
    void updateUserRole_nullRoleThrowsNullPointerException() {
        RoleUpdateRequest request = roleRequest(null);

        assertThrows(
                NullPointerException.class,
                () -> adminUserService.updateUserRole(1L, request)
        );
        verify(userRepository, never()).findById(1L);
    }

    @Test
    void updateUserRole_userNotFoundThrowsNotFound() {
        RoleUpdateRequest request = roleRequest("USER");
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminUserService.updateUserRole(99L, request)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("User not found", exception.getReason());
        verify(userRepository).findById(99L);
    }

    @Test
    void deleteUser_successfullyDeletesOtherUser() {
        User target = user(2L, "target@example.com", "USER",
                LocalDateTime.of(2026, 3, 1, 12, 0));
        setAuthenticatedEmail();

        when(userRepository.findById(2L)).thenReturn(Optional.of(target));
        when(categoryRepository.existsByUserId(2L)).thenReturn(false);

        adminUserService.deleteUser(2L);

        verify(categoryRepository).existsByUserId(2L);
        verify(userRepository).delete(target);
    }

    @Test
    void deleteUser_userWithCategoriesThrowsConflict() {
        User target = user(3L, "target@example.com", "USER",
                LocalDateTime.of(2026, 4, 1, 12, 0));
        setAuthenticatedEmail();

        when(userRepository.findById(3L)).thenReturn(Optional.of(target));
        when(categoryRepository.existsByUserId(3L)).thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminUserService.deleteUser(3L)
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        assertEquals(
                "Cannot delete user because categories are associated with this account",
                exception.getReason()
        );
        verify(categoryRepository).existsByUserId(3L);
        verify(userRepository, never()).delete(target);
    }

    @Test
    void deleteUser_cannotDeleteOwnAccount() {
        User target = user(4L, "Admin@Example.com", "ADMIN",
                LocalDateTime.of(2026, 5, 1, 12, 0));
        setAuthenticatedEmail();

        when(userRepository.findById(4L)).thenReturn(Optional.of(target));

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminUserService.deleteUser(4L)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        assertEquals("Admin cannot delete their own account", exception.getReason());
        verify(categoryRepository, never()).existsByUserId(4L);
        verify(userRepository, never()).delete(target);
    }

    @Test
    void deleteUser_userNotFoundThrowsNotFound() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> adminUserService.deleteUser(99L)
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        assertEquals("User not found", exception.getReason());
        verifyNoInteractions(categoryRepository);
        verify(userRepository, never()).delete(org.mockito.ArgumentMatchers.any(User.class));
    }

    private RoleUpdateRequest roleRequest(String role) {
        RoleUpdateRequest request = new RoleUpdateRequest();
        request.setRole(role);
        return request;
    }

    private User user(Long id, String email, String role, LocalDateTime createdAt) {
        User user = new User();
        user.setId(id);
        user.setEmail(email);
        user.setRole(role);
        user.setCreatedAt(createdAt);
        return user;
    }

    private void setAuthenticatedEmail() {
        Authentication authentication = org.mockito.Mockito.mock(Authentication.class);
        SecurityContext securityContext = org.mockito.Mockito.mock(SecurityContext.class);
        when(securityContext.getAuthentication()).thenReturn(authentication);
        when(authentication.getName()).thenReturn("admin@example.com");
        SecurityContextHolder.setContext(securityContext);
    }
}
