
package com.ankita.accountavailability.exception;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.dao.DataIntegrityViolationException;

@RestControllerAdvice
public class GlobalExceptionHandler {

    // Handles duplicate username/email validation errors
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Map<String, Object>> handleResponseStatus(
            ResponseStatusException ex) {

        int status = ex.getStatusCode().value();

        Map<String, Object> response = Map.of(
                "status", status,
                "message", ex.getReason() != null
                        ? ex.getReason()
                        : "Request failed"
        );

        return ResponseEntity.status(ex.getStatusCode()).body(response);
    }

    // Handles database unique constraint violations,
    // including concurrent registration attempts
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Map<String, Object>> handleDatabaseConflict(
            DataIntegrityViolationException ex) {

        Map<String, Object> response = Map.of(
                "status", 409,
                "message", "Username or email already exists"
        );

        return ResponseEntity.status(HttpStatus.CONFLICT).body(response);
    }
}
