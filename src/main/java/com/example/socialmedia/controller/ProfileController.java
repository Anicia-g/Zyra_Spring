package com.example.socialmedia.controller;

import com.example.socialmedia.model.User;
import com.example.socialmedia.repository.UserRepository;
import com.example.socialmedia.service.PostService;
import com.example.socialmedia.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

/**
 * Handles profile editing, block/unblock, and user-reporting.
 */
@RestController
@RequestMapping("/api/profile")
public class ProfileController {

    @Autowired private UserService    userService;
    @Autowired private PostService    postService;
    @Autowired private UserRepository userRepository;

    // ─── Update own profile ───────────────────────────────────────────────────

    @PostMapping(value = "/update", consumes = "multipart/form-data")
    public ResponseEntity<?> updateProfile(
            @RequestParam(value = "fullName", required = false) String fullName,
            @RequestParam(value = "bio",      required = false) String bio,
            @RequestParam(value = "email",    required = false) String email,
            @RequestParam(value = "avatar",   required = false) MultipartFile avatar,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));

        try {
            User updated = userService.updateProfile(userId, fullName, bio, email, avatar);
            return ResponseEntity.ok(buildUserMap(updated));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ─── Block / Unblock ──────────────────────────────────────────────────────

    @PostMapping("/block/{targetId}")
    public ResponseEntity<?> toggleBlock(@PathVariable Long targetId, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        if (userId.equals(targetId)) return ResponseEntity.badRequest().body(Map.of("error", "Cannot block yourself."));

        String result = userService.toggleBlock(userId, targetId);
        return ResponseEntity.ok(Map.of("status", result));
    }

    @GetMapping("/block-status/{targetId}")
    public ResponseEntity<?> blockStatus(@PathVariable Long targetId, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.ok(Map.of("blocked", false));
        boolean blocked = userService.isBlocked(userId, targetId);
        return ResponseEntity.ok(Map.of("blocked", blocked));
    }

    // ─── Report user ──────────────────────────────────────────────────────────

    @PostMapping("/report/{targetId}")
    public ResponseEntity<?> reportUser(@PathVariable Long targetId,
                                        @RequestBody(required = false) Map<String, String> body,
                                        HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        if (userId.equals(targetId)) return ResponseEntity.badRequest().body(Map.of("error", "Cannot report yourself."));

        String reason = body != null ? body.getOrDefault("reason", "") : "";
        String result = postService.reportUser(userId, targetId, reason);
        return ResponseEntity.ok(Map.of("status", result));
    }

    // ─── Helper ───────────────────────────────────────────────────────────────

    private Map<String, Object> buildUserMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",             u.getId());
        m.put("username",       u.getUsername());
        m.put("fullName",       u.getFullName() != null ? u.getFullName() : u.getUsername());
        m.put("email",          u.getEmail()    != null ? u.getEmail()    : "");
        m.put("bio",            u.getBio()      != null ? u.getBio()      : "");
        m.put("role",           u.getRole()     != null ? u.getRole()     : "ROLE_USER");
        m.put("profilePicture", u.getProfilePicture() != null ? u.getProfilePicture() : "");
        return m;
    }
}
