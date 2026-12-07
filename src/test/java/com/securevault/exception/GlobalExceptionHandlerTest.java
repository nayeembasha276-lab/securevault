package com.securevault.exception;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GlobalExceptionHandlerTest {

    private static final String REQUEST_URI = "/api/test/example";

    private GlobalExceptionHandler handler;
    private MockHttpServletRequest request;

    @Mock
    private MethodArgumentNotValidException validationException;

    @Mock
    private BindingResult bindingResult;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = new MockHttpServletRequest();
        request.setRequestURI(REQUEST_URI);
    }

    @Test
    void resourceNotFoundException_returns404() {
        LocalDateTime testStart = LocalDateTime.now();

        ResponseEntity<Map<String, Object>> response = handler.handleNotFound(
                new ResourceNotFoundException("Resource not found"),
                request
        );

        assertCommonResponse(response, HttpStatus.NOT_FOUND,
                "Resource not found", testStart, LocalDateTime.now());
    }

    @Test
    void badRequestException_returns400() {
        LocalDateTime testStart = LocalDateTime.now();

        ResponseEntity<Map<String, Object>> response = handler.handleBadRequest(
                new BadRequestException("Invalid request"),
                request
        );

        assertCommonResponse(response, HttpStatus.BAD_REQUEST,
                "Invalid request", testStart, LocalDateTime.now());
    }

    @Test
    void conflictException_returns409() {
        LocalDateTime testStart = LocalDateTime.now();

        ResponseEntity<Map<String, Object>> response = handler.handleConflict(
                new ConflictException("Email already registered"),
                request
        );

        assertCommonResponse(response, HttpStatus.CONFLICT,
                "Email already registered", testStart, LocalDateTime.now());
    }

    @Test
    void unauthorizedException_returns401() {
        LocalDateTime testStart = LocalDateTime.now();

        ResponseEntity<Map<String, Object>> response = handler.handleUnauthorized(
                new UnauthorizedException("Invalid email or password"),
                request
        );

        assertCommonResponse(response, HttpStatus.UNAUTHORIZED,
                "Invalid email or password", testStart, LocalDateTime.now());
    }

    @Test
    void validationWithOneFieldError_returns400() {
        FieldError fieldError = new FieldError(
                "registerRequest",
                "email",
                "must not be blank"
        );

        when(validationException.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(fieldError));

        LocalDateTime testStart = LocalDateTime.now();
        ResponseEntity<Map<String, Object>> response =
                handler.handleValidation(validationException, request);

        assertCommonResponse(response, HttpStatus.BAD_REQUEST,
                "email: must not be blank", testStart, LocalDateTime.now());
    }

    @Test
    void validationWithMultipleFieldErrors_returns400() {
        FieldError emailError = new FieldError(
                "registerRequest",
                "email",
                "must not be blank"
        );
        FieldError passwordError = new FieldError(
                "registerRequest",
                "password",
                "size must be between 8 and 100"
        );

        when(validationException.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of(emailError, passwordError));

        LocalDateTime testStart = LocalDateTime.now();
        ResponseEntity<Map<String, Object>> response =
                handler.handleValidation(validationException, request);

        assertCommonResponse(response, HttpStatus.BAD_REQUEST,
                "email: must not be blank, password: size must be between 8 and 100",
                testStart,
                LocalDateTime.now());
    }

    @Test
    void validationWithNoFieldErrors_returns400WithEmptyMessage() {
        when(validationException.getBindingResult()).thenReturn(bindingResult);
        when(bindingResult.getFieldErrors()).thenReturn(List.of());

        LocalDateTime testStart = LocalDateTime.now();
        ResponseEntity<Map<String, Object>> response =
                handler.handleValidation(validationException, request);

        assertCommonResponse(response, HttpStatus.BAD_REQUEST,
                "", testStart, LocalDateTime.now());
    }

    @Test
    void responseStatusExceptionBadRequest_returns400() {
        ResponseStatusException exception = new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Role must be USER or ADMIN"
        );

        LocalDateTime testStart = LocalDateTime.now();
        ResponseEntity<Map<String, Object>> response =
                handler.handleResponseStatusException(exception, request);

        assertCommonResponse(response, HttpStatus.BAD_REQUEST,
                "Role must be USER or ADMIN", testStart, LocalDateTime.now());
    }

    @Test
    void responseStatusExceptionNotFound_returns404() {
        ResponseStatusException exception = new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "User not found"
        );

        LocalDateTime testStart = LocalDateTime.now();
        ResponseEntity<Map<String, Object>> response =
                handler.handleResponseStatusException(exception, request);

        assertCommonResponse(response, HttpStatus.NOT_FOUND,
                "User not found", testStart, LocalDateTime.now());
    }

    @Test
    void responseStatusExceptionConflict_returns409() {
        ResponseStatusException exception = new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot delete user because categories are associated with this account"
        );

        LocalDateTime testStart = LocalDateTime.now();
        ResponseEntity<Map<String, Object>> response =
                handler.handleResponseStatusException(exception, request);

        assertCommonResponse(response, HttpStatus.CONFLICT,
                "Cannot delete user because categories are associated with this account",
                testStart,
                LocalDateTime.now());
    }

    @Test
    void responseStatusExceptionWithNullReason_returnsStatusWithoutFallbackMessage() {
        ResponseStatusException exception = new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                null
        );

        LocalDateTime testStart = LocalDateTime.now();
        ResponseEntity<Map<String, Object>> response =
                handler.handleResponseStatusException(exception, request);

        assertCommonResponse(response, HttpStatus.BAD_REQUEST,
                null, testStart, LocalDateTime.now());
    }

    private void assertCommonResponse(
            ResponseEntity<Map<String, Object>> response,
            HttpStatus expectedStatus,
            String expectedMessage,
            LocalDateTime testStart,
            LocalDateTime testEnd) {

        assertNotNull(response);
        assertEquals(expectedStatus, response.getStatusCode());

        Map<String, Object> body = response.getBody();
        assertNotNull(body);
        assertEquals(
                Set.of("timestamp", "status", "error", "message", "path"),
                body.keySet()
        );
        assertEquals(expectedStatus.value(), body.get("status"));
        assertEquals(expectedStatus.getReasonPhrase(), body.get("error"));

        if (expectedMessage == null) {
            assertNull(body.get("message"));
        } else {
            assertEquals(expectedMessage, body.get("message"));
        }

        assertEquals(REQUEST_URI, body.get("path"));

        LocalDateTime timestamp = assertInstanceOf(LocalDateTime.class,
                body.get("timestamp"));
        assertFalse(timestamp.isBefore(testStart));
        assertFalse(timestamp.isAfter(testEnd));
    }
}
