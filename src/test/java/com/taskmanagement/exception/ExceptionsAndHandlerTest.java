package com.taskmanagement.exception;

import com.taskmanagement.dto.response.ErrorResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.mock.http.MockHttpInputMessage;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;

import java.util.Objects;

import static org.assertj.core.api.Assertions.assertThat;

class ExceptionsAndHandlerTest {

    @Test
    void customExceptions_keepMessage() {
        assertThat(new BadRequestException("bad").getMessage()).isEqualTo("bad");
        assertThat(new DuplicateResourceException("dup").getMessage()).isEqualTo("dup");
        assertThat(new UnauthorizedException("unauth").getMessage()).isEqualTo("unauth");
        assertThat(new OperationNotAllowedException("no").getMessage()).isEqualTo("no");
        assertThat(new ResourceNotFoundException("x").getMessage()).isEqualTo("x");
        assertThat(new ResourceNotFoundException("Task", "id", 5L).getMessage())
                .isEqualTo("Task not found with id: 5");
    }

    @Test
    void globalExceptionHandler_basicMappings() {
        GlobalExceptionHandler h = new GlobalExceptionHandler();
        MockHttpServletRequest req = new MockHttpServletRequest();
        req.setRequestURI("/api/test");

        assertStatus(h.handleNotFound(new ResourceNotFoundException("x"), req), HttpStatus.NOT_FOUND);
        assertStatus(h.handleBadRequest(new BadRequestException("x"), req), HttpStatus.BAD_REQUEST);
        assertStatus(h.handleUnauthorized(new UnauthorizedException("x"), req), HttpStatus.UNAUTHORIZED);
        assertStatus(h.handleDuplicate(new DuplicateResourceException("x"), req), HttpStatus.CONFLICT);
        assertStatus(h.handleOpNotAllowed(new OperationNotAllowedException("x"), req), HttpStatus.FORBIDDEN);
        assertStatus(h.handleNotReadable(
                new HttpMessageNotReadableException("bad body", new MockHttpInputMessage(new byte[0])), req),
                HttpStatus.BAD_REQUEST);
        assertStatus(h.handleAccessDenied(new AccessDeniedException("denied"), req), HttpStatus.FORBIDDEN);
        assertStatus(h.handleAuth(new BadCredentialsException("bad"), req), HttpStatus.UNAUTHORIZED);
        assertStatus(h.handleIllegalArgument(new IllegalArgumentException("arg"), req), HttpStatus.BAD_REQUEST);
        assertStatus(h.handleGeneric(new RuntimeException("boom"), req), HttpStatus.INTERNAL_SERVER_ERROR);
    }

    private static void assertStatus(ResponseEntity<ErrorResponse> response, HttpStatus expected) {
        assertThat(response.getStatusCode()).isEqualTo(expected);
        ErrorResponse body = Objects.requireNonNull(response.getBody());
        assertThat(body.getStatus()).isEqualTo(expected.value());
        assertThat(body.getPath()).isEqualTo("/api/test");
    }
}
