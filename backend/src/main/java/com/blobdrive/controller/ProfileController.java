package com.blobdrive.controller;

import com.blobdrive.dto.ProfileUpdateRequest;
import com.blobdrive.model.User;
import com.blobdrive.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Profile controller — mirrors the Node.js profileRoutes.js
 *
 * GET  /api/profile — get current user's profile
 * PUT  /api/profile — update current user's profile
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public ProfileController(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @SuppressWarnings("unchecked")
    private String getUserId(Authentication auth) {
        Map<String, String> userDetails = (Map<String, String>) auth.getPrincipal();
        return userDetails.get("id");
    }

    /**
     * GET /api/profile — Get current user's profile (excludes password).
     */
    @GetMapping
    public ResponseEntity<?> getProfile(Authentication auth) {
        try {
            String userId = getUserId(auth);
            var userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "User not found"));
            }
            User user = userOpt.get();
            return ResponseEntity.ok(Map.of(
                    "_id", user.getId(),
                    "username", user.getUsername(),
                    "email", user.getEmail()
            ));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("error", e.getMessage()));
        }
    }

    /**
     * PUT /api/profile — Update current user's profile.
     */
    @PutMapping
    public ResponseEntity<?> updateProfile(@RequestBody ProfileUpdateRequest request, Authentication auth) {
        try {
            String userId = getUserId(auth);
            var userOpt = userRepository.findById(userId);
            if (userOpt.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Map.of("error", "User not found"));
            }
            User user = userOpt.get();

            if (request.getUsername() != null) user.setUsername(request.getUsername());
            if (request.getEmail() != null) user.setEmail(request.getEmail());
            if (request.getPassword() != null) {
                user.setPassword(passwordEncoder.encode(request.getPassword()));
            }

            userRepository.save(user);

            return ResponseEntity.ok(Map.of(
                    "_id", user.getId(),
                    "username", user.getUsername(),
                    "email", user.getEmail()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
