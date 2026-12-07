package com.securevault.security;

import com.securevault.service.CustomUserDetailsService;
import com.securevault.service.JwtService;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetails;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private CustomUserDetailsService userDetailsService;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter jwtAuthenticationFilter;
    private MockHttpServletRequest request;
    private MockHttpServletResponse response;

    @BeforeEach
    void setUp() {
        jwtAuthenticationFilter =
                new JwtAuthenticationFilter(jwtService, userDetailsService);
        request = new MockHttpServletRequest();
        response = new MockHttpServletResponse();
        SecurityContextHolder.clearContext();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validJwtAuthenticatesUser() throws Exception {
        request.addHeader("Authorization", "Bearer valid-user-token");
        when(jwtService.extractEmail("valid-user-token"))
                .thenReturn("user@example.com");
        when(jwtService.extractRole("valid-user-token")).thenReturn("USER");

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("user@example.com")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();

        when(userDetailsService.loadUserByUsername("user@example.com"))
                .thenReturn(userDetails);
        when(jwtService.isTokenValid("valid-user-token", "user@example.com"))
                .thenReturn(true);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        assertInstanceOf(UsernamePasswordAuthenticationToken.class, authentication);
        assertSame(userDetails, authentication.getPrincipal());
        assertNull(authentication.getCredentials());
        assertEquals(List.of(new SimpleGrantedAuthority("ROLE_USER")),
                authentication.getAuthorities().stream().toList());
        assertInstanceOf(WebAuthenticationDetails.class, authentication.getDetails());

        verify(jwtService).extractEmail("valid-user-token");
        verify(jwtService).extractRole("valid-user-token");
        verify(userDetailsService).loadUserByUsername("user@example.com");
        verify(jwtService).isTokenValid("valid-user-token", "user@example.com");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void validAdminJwtAuthenticatesAdmin() throws Exception {
        request.addHeader("Authorization", "Bearer valid-admin-token");
        when(jwtService.extractEmail("valid-admin-token"))
                .thenReturn("admin@example.com");
        when(jwtService.extractRole("valid-admin-token")).thenReturn("ADMIN");

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("admin@example.com")
                .password("encoded-admin-password")
                .authorities("ROLE_ADMIN")
                .build();

        when(userDetailsService.loadUserByUsername("admin@example.com"))
                .thenReturn(userDetails);
        when(jwtService.isTokenValid("valid-admin-token", "admin@example.com"))
                .thenReturn(true);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();
        assertInstanceOf(UsernamePasswordAuthenticationToken.class, authentication);
        assertSame(userDetails, authentication.getPrincipal());
        assertNull(authentication.getCredentials());
        assertEquals(List.of(new SimpleGrantedAuthority("ROLE_ADMIN")),
                authentication.getAuthorities().stream().toList());
        assertInstanceOf(WebAuthenticationDetails.class, authentication.getDetails());

        verify(jwtService).extractEmail("valid-admin-token");
        verify(jwtService).extractRole("valid-admin-token");
        verify(userDetailsService).loadUserByUsername("admin@example.com");
        verify(jwtService).isTokenValid("valid-admin-token", "admin@example.com");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void missingAuthorizationHeaderContinuesChain() throws Exception {
        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtService, userDetailsService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void nonBearerAuthorizationHeaderContinuesChain() throws Exception {
        request.addHeader("Authorization", "Basic abc123");

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtService, userDetailsService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void invalidOrExpiredJwtDoesNotAuthenticate() throws Exception {
        request.addHeader("Authorization", "Bearer expired-token");
        when(jwtService.extractEmail("expired-token"))
                .thenReturn("user@example.com");
        when(jwtService.extractRole("expired-token")).thenReturn("USER");

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("user@example.com")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();

        when(userDetailsService.loadUserByUsername("user@example.com"))
                .thenReturn(userDetails);
        when(jwtService.isTokenValid("expired-token", "user@example.com"))
                .thenReturn(false);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService).extractEmail("expired-token");
        verify(jwtService).extractRole("expired-token");
        verify(userDetailsService).loadUserByUsername("user@example.com");
        verify(jwtService).isTokenValid("expired-token", "user@example.com");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void roleMismatchDoesNotAuthenticate() throws Exception {
        request.addHeader("Authorization", "Bearer role-mismatch-token");
        when(jwtService.extractEmail("role-mismatch-token"))
                .thenReturn("user@example.com");
        when(jwtService.extractRole("role-mismatch-token")).thenReturn("ADMIN");

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("user@example.com")
                .password("encoded-password")
                .authorities("ROLE_USER")
                .build();

        when(userDetailsService.loadUserByUsername("user@example.com"))
                .thenReturn(userDetails);
        when(jwtService.isTokenValid("role-mismatch-token", "user@example.com"))
                .thenReturn(true);

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService).extractEmail("role-mismatch-token");
        verify(jwtService).extractRole("role-mismatch-token");
        verify(userDetailsService).loadUserByUsername("user@example.com");
        verify(jwtService).isTokenValid("role-mismatch-token", "user@example.com");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void malformedJwtClearsContextAndContinuesChain() throws Exception {
        request.addHeader("Authorization", "Bearer malformed-token");
        when(jwtService.extractEmail("malformed-token"))
                .thenThrow(new RuntimeException("Malformed JWT"));

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService).extractEmail("malformed-token");
        verify(jwtService, never()).extractRole("malformed-token");
        verifyNoInteractions(userDetailsService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void emptyBearerTokenClearsContextAndContinuesChain() throws Exception {
        request.addHeader("Authorization", "Bearer ");
        when(jwtService.extractEmail(""))
                .thenThrow(new RuntimeException("Malformed JWT"));

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService).extractEmail("");
        verify(jwtService, never()).extractRole("");
        verifyNoInteractions(userDetailsService);
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void existingSecurityContextIsPreserved() throws Exception {
        request.addHeader("Authorization", "Bearer valid-existing-token");
        Authentication existingAuthentication =
                org.mockito.Mockito.mock(Authentication.class);
        SecurityContextHolder.getContext().setAuthentication(existingAuthentication);

        when(jwtService.extractEmail("valid-existing-token"))
                .thenReturn("existing@example.com");
        when(jwtService.extractRole("valid-existing-token")).thenReturn("USER");

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertSame(existingAuthentication,
                SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService).extractEmail("valid-existing-token");
        verify(jwtService).extractRole("valid-existing-token");
        verifyNoInteractions(userDetailsService);
        verify(jwtService, never())
                .isTokenValid("valid-existing-token", "existing@example.com");
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void existingContextIsClearedOnAuthenticationException() throws Exception {
        request.addHeader("Authorization", "Bearer malformed-existing-token");
        Authentication existingAuthentication =
                org.mockito.Mockito.mock(Authentication.class);
        SecurityContextHolder.getContext().setAuthentication(existingAuthentication);

        when(jwtService.extractEmail("malformed-existing-token"))
                .thenThrow(new RuntimeException("Malformed JWT"));

        jwtAuthenticationFilter.doFilterInternal(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService).extractEmail("malformed-existing-token");
        verify(jwtService, never()).extractRole("malformed-existing-token");
        verifyNoInteractions(userDetailsService);
        verify(filterChain).doFilter(request, response);
    }
}

