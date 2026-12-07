package com.securevault.service;

import com.securevault.entity.User;
import com.securevault.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;

    private CustomUserDetailsService customUserDetailsService;

    @BeforeEach
    void setUp() {
        customUserDetailsService = new CustomUserDetailsService(userRepository);
    }

    @Test
    void loadUserByUsername_userExistsWithUserRole() {
        User user = new User();
        user.setEmail("user@example.com");
        user.setPasswordHash("{bcrypt}encoded-user-password");
        user.setRole("USER");

        when(userRepository.findByEmail("user@example.com"))
                .thenReturn(Optional.of(user));

        UserDetails result =
                customUserDetailsService.loadUserByUsername("user@example.com");

        assertNotNull(result);
        assertEquals("user@example.com", result.getUsername());
        assertEquals("{bcrypt}encoded-user-password", result.getPassword());
        assertEquals(1, result.getAuthorities().size());
        assertEquals("ROLE_USER",
                result.getAuthorities().iterator().next().getAuthority());
        verify(userRepository).findByEmail("user@example.com");
    }

    @Test
    void loadUserByUsername_userExistsWithAdminRole() {
        User user = new User();
        user.setEmail("admin@example.com");
        user.setPasswordHash("encoded-admin-password");
        user.setRole("ADMIN");

        when(userRepository.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(user));

        UserDetails result =
                customUserDetailsService.loadUserByUsername("admin@example.com");

        assertNotNull(result);
        assertEquals("admin@example.com", result.getUsername());
        assertEquals("encoded-admin-password", result.getPassword());
        assertEquals(1, result.getAuthorities().size());
        assertEquals("ROLE_ADMIN",
                result.getAuthorities().iterator().next().getAuthority());
        verify(userRepository).findByEmail("admin@example.com");
    }

    @Test
    void loadUserByUsername_userNotFound() {
        when(userRepository.findByEmail("missing@example.com"))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> customUserDetailsService.loadUserByUsername("missing@example.com")
        );

        assertEquals("User not found", exception.getMessage());
        verify(userRepository).findByEmail("missing@example.com");
    }

    @Test
    void loadUserByUsername_passesExactEmailToRepository() {
        String exactEmail = "  Mixed.User@Example.com  ";

        when(userRepository.findByEmail(exactEmail))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> customUserDetailsService.loadUserByUsername(exactEmail)
        );

        assertEquals("User not found", exception.getMessage());
        verify(userRepository).findByEmail(exactEmail);
    }

    @Test
    void loadUserByUsername_repositoryFailureIsPropagated() {
        RuntimeException repositoryFailure =
                new RuntimeException("user repository unavailable");

        when(userRepository.findByEmail("failure@example.com"))
                .thenThrow(repositoryFailure);

        RuntimeException thrown = assertThrows(
                RuntimeException.class,
                () -> customUserDetailsService.loadUserByUsername("failure@example.com")
        );

        assertSame(repositoryFailure, thrown);
        verify(userRepository).findByEmail("failure@example.com");
    }

    @Test
    @SuppressWarnings("ConstantConditions")
    void loadUserByUsername_nullInputFollowedByEmptyResult() {
        when(userRepository.findByEmail(null))
                .thenReturn(Optional.empty());

        UsernameNotFoundException exception = assertThrows(
                UsernameNotFoundException.class,
                () -> customUserDetailsService.loadUserByUsername(null)
        );

        assertEquals("User not found", exception.getMessage());
        verify(userRepository).findByEmail(null);
    }
}
