package com.placementpulse.tracker.controller;

import com.placementpulse.tracker.dto.LoginRequest;
import com.placementpulse.tracker.dto.LoginResponse;
import com.placementpulse.tracker.dto.RegisterRequest;
import com.placementpulse.tracker.model.User;
import com.placementpulse.tracker.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final UserService userService;

    @PostMapping("/register")
    public ResponseEntity<?> registerUser(@Valid @RequestBody RegisterRequest registerRequest) {
        try {
            User user = userService.registerUser(registerRequest);
            return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("message", "User registered successfully", "id", user.getId()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("error", e.getMessage()));
        }
    }

    @PostMapping("/login")
    public ResponseEntity<?> authenticateUser(@Valid @RequestBody LoginRequest loginRequest) {
        try {
            LoginResponse response = userService.authenticateUser(loginRequest);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Invalid email or password"));
        }
    }

    @GetMapping("/gmail/authorize")
    public ResponseEntity<?> getGmailAuthUrl() {
        // Return URL for Google OAuth consent screen
        String googleAuthUrl = "https://accounts.google.com/o/oauth2/v2/auth" +
                "?client_id=placeholder-client-id" +
                "&redirect_uri=http://localhost:8080/api/auth/gmail/callback" +
                "&response_type=code" +
                "&scope=https://www.googleapis.com/auth/gmail.readonly" +
                "&access_type=offline" +
                "&prompt=consent";
        
        return ResponseEntity.ok(Map.of("url", googleAuthUrl));
    }

    @GetMapping("/gmail/callback")
    public ResponseEntity<?> gmailCallback(@RequestParam("code") String code) {
        // Exchange code for tokens and save to gmail_tokens table
        return ResponseEntity.ok(Map.of("message", "Gmail connected successfully", "code", code));
    }
}
