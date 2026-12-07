package com.securevault.security;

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

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RateLimitFilterTest {

    private static final String LIMIT_HEADER = "X-RateLimit-Limit";
    private static final String REMAINING_HEADER = "X-RateLimit-Remaining";

    private static final String TOO_MANY_REQUESTS_BODY =
            "{\"status\":429,\"error\":\"Too Many Requests\","
                    + "\"message\":\"Rate limit exceeded. Maximum 100 requests per minute.\"}";

    @Mock
    private FilterChain filterChain;

    private RateLimitFilter rateLimitFilter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        rateLimitFilter = new RateLimitFilter();
    }

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void anonymousRequestBypassesRateLimiting() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        rateLimitFilter.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        assertNull(response.getHeader(LIMIT_HEADER));
        assertNull(response.getHeader(REMAINING_HEADER));
        verify(filterChain).doFilter(request, response);

        Authentication unauthenticated = mock(Authentication.class);
        when(unauthenticated.isAuthenticated()).thenReturn(false);
        SecurityContextHolder.getContext().setAuthentication(unauthenticated);

        MockHttpServletRequest secondRequest = new MockHttpServletRequest();
        MockHttpServletResponse secondResponse = new MockHttpServletResponse();

        rateLimitFilter.doFilter(secondRequest, secondResponse, filterChain);

        assertEquals(200, secondResponse.getStatus());
        assertNull(secondResponse.getHeader(LIMIT_HEADER));
        assertNull(secondResponse.getHeader(REMAINING_HEADER));
        verify(filterChain).doFilter(secondRequest, secondResponse);
    }

    @Test
    void authenticatedUserRequestIsAllowed() throws Exception {
        setAuthenticatedUser("user@example.com");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        rateLimitFilter.doFilter(request, response, filterChain);

        assertEquals(200, response.getStatus());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void rateLimitHeadersAreCorrectlyReturned() throws Exception {
        setAuthenticatedUser("user@example.com");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        rateLimitFilter.doFilter(request, response, filterChain);

        assertEquals("100", response.getHeader(LIMIT_HEADER));
        assertEquals("99", response.getHeader(REMAINING_HEADER));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void exactly100AuthenticatedRequestsAreAllowed() throws Exception {
        setAuthenticatedUser("user@example.com");

        for (int requestNumber = 1; requestNumber <= 100; requestNumber++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();

            rateLimitFilter.doFilter(request, response, filterChain);

            assertEquals(200, response.getStatus());
            assertEquals("100", response.getHeader(LIMIT_HEADER));
            assertEquals(String.valueOf(100 - requestNumber),
                    response.getHeader(REMAINING_HEADER));
        }

        verify(filterChain, times(100)).doFilter(any(), any());
    }

    @Test
    void oneHundredAndFirstRequestReturns429() throws Exception {
        setAuthenticatedUser("user@example.com");

        for (int requestNumber = 1; requestNumber <= 100; requestNumber++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            rateLimitFilter.doFilter(request, response, filterChain);
            assertEquals(200, response.getStatus());
        }

        MockHttpServletRequest blockedRequest = new MockHttpServletRequest();
        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();

        rateLimitFilter.doFilter(blockedRequest, blockedResponse, filterChain);

        assertEquals(429, blockedResponse.getStatus());
        assertEquals("100", blockedResponse.getHeader(LIMIT_HEADER));
        assertEquals("0", blockedResponse.getHeader(REMAINING_HEADER));
        assertEquals("application/json", blockedResponse.getContentType());
        assertEquals(TOO_MANY_REQUESTS_BODY, blockedResponse.getContentAsString());
        verify(filterChain, times(100)).doFilter(any(), any());
    }

    @Test
    void limitExceededDoesNotCallFilterChain() throws Exception {
        setAuthenticatedUser("limited@example.com");

        for (int requestNumber = 1; requestNumber <= 100; requestNumber++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            rateLimitFilter.doFilter(request, response, filterChain);
        }

        MockHttpServletRequest blockedRequest = new MockHttpServletRequest();
        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();

        rateLimitFilter.doFilter(blockedRequest, blockedResponse, filterChain);

        assertEquals(429, blockedResponse.getStatus());
        verify(filterChain, times(100)).doFilter(any(), any());
    }

    @Test
    void differentAuthenticatedUsersHaveIndependentLimits() throws Exception {
        setAuthenticatedUser("user-a@example.com");

        for (int requestNumber = 1; requestNumber <= 100; requestNumber++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();
            rateLimitFilter.doFilter(request, response, filterChain);
            assertEquals(200, response.getStatus());
        }

        setAuthenticatedUser("user-b@example.com");
        MockHttpServletRequest userBRequest = new MockHttpServletRequest();
        MockHttpServletResponse userBResponse = new MockHttpServletResponse();

        rateLimitFilter.doFilter(userBRequest, userBResponse, filterChain);

        assertEquals(200, userBResponse.getStatus());
        assertEquals("100", userBResponse.getHeader(LIMIT_HEADER));
        assertEquals("99", userBResponse.getHeader(REMAINING_HEADER));

        setAuthenticatedUser("user-a@example.com");
        MockHttpServletRequest blockedRequest = new MockHttpServletRequest();
        MockHttpServletResponse blockedResponse = new MockHttpServletResponse();

        rateLimitFilter.doFilter(blockedRequest, blockedResponse, filterChain);

        assertEquals(429, blockedResponse.getStatus());
        assertEquals("0", blockedResponse.getHeader(REMAINING_HEADER));
        verify(filterChain, times(101)).doFilter(any(), any());
    }

    @Test
    void remainingHeaderNeverBecomesNegative() throws Exception {
        setAuthenticatedUser("many-requests@example.com");

        for (int requestNumber = 1; requestNumber <= 105; requestNumber++) {
            MockHttpServletRequest request = new MockHttpServletRequest();
            MockHttpServletResponse response = new MockHttpServletResponse();

            rateLimitFilter.doFilter(request, response, filterChain);

            assertEquals("100", response.getHeader(LIMIT_HEADER));

            if (requestNumber <= 100) {
                assertEquals(200, response.getStatus());
                assertEquals(String.valueOf(100 - requestNumber),
                        response.getHeader(REMAINING_HEADER));
            } else {
                assertEquals(429, response.getStatus());
                assertEquals("0", response.getHeader(REMAINING_HEADER));
            }
        }

        verify(filterChain, times(100)).doFilter(any(), any());
    }

    private void setAuthenticatedUser(String username) {
        Authentication authentication = new UsernamePasswordAuthenticationToken(
                username,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_USER"))
        );
        SecurityContextHolder.getContext().setAuthentication(authentication);
    }
}
