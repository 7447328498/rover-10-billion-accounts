
package com.ankita.accountavailability.controller;

import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import jakarta.validation.Valid;

import com.ankita.accountavailability.dto.RegisterRequest;
import com.ankita.accountavailability.entity.User;
import com.ankita.accountavailability.service.UserService;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;

    public UserController(UserService userService) {
        this.userService = userService;
    }

    @GetMapping("/check-username")
    public ResponseEntity<Map<String, Object>> checkUsername(
            @RequestParam String username) {

        boolean available =
                userService.isUsernameAvailable(username);

        Map<String, Object> response = Map.of(
                "username", username,
                "available", available,
                "message", available
                        ? "Username is available"
                        : "Username already exists"
        );

        return ResponseEntity.ok(response);
    }

    @GetMapping("/check-email")
    public ResponseEntity<Map<String, Object>> checkEmail(
            @RequestParam String email) {

        boolean available =
                userService.isEmailAvailable(email);

        Map<String, Object> response = Map.of(
                "email", email,
                "available", available,
                "message", available
                        ? "Email is available"
                        : "Email already exists"
        );

        return ResponseEntity.ok(response);
    }

    @PostMapping("/register")
    public ResponseEntity<Map<String, Object>> registerUser(
            @Valid @RequestBody RegisterRequest request) {

        try {

            User user = userService.registerUser(request);

            Map<String, Object> response = Map.of(
                    "status", 201,
                    "message", "User registered successfully",
                    "userId", user.getId()
            );

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(response);

        } catch (IllegalArgumentException e) {

            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    e.getMessage()
            );
        }
    }
}
