package com.example.socialmedia.controller;

import com.example.socialmedia.model.User;
import com.example.socialmedia.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * UserController — exposes safe user data at /api/users/*.
 *
 * NOTE: /api/users/me and /api/users/{id} are defined in AuthController
 * to avoid duplicate mapping.  This controller adds nothing conflicting.
 *
 * The old UserController at /users (no /api prefix) returned full User entities
 * including the password hash.  That endpoint is removed; the proper /api
 * endpoints in AuthController replace it.
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    @Autowired private UserRepository userRepository;

    /**
     * Convenience endpoint — returns currently logged-in user's public data.
     * Delegates to session userId so it doesn't rely on Spring Security Principal.
     * Duplicate of AuthController#currentUser but uses session instead of Principal.
     */
    @GetMapping("/session-user")
    public ResponseEntity<?> sessionUser(HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        User u = userRepository.findById(userId).orElse(null);
        if (u == null) return ResponseEntity.status(404).body(Map.of("error", "User not found."));
        return ResponseEntity.ok(toSafeMap(u));
    }

    // ── Safe helper — no password ─────────────────────────────────────────────
    private Map<String, Object> toSafeMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",             u.getId());
        m.put("username",       u.getUsername());
        m.put("fullName",       u.getFullName()       != null ? u.getFullName()       : u.getUsername());
        m.put("email",          u.getEmail()          != null ? u.getEmail()          : "");
        m.put("bio",            u.getBio()            != null ? u.getBio()            : "");
        m.put("profilePicture", u.getProfilePicture() != null ? u.getProfilePicture() : "");
        // password intentionally excluded
        return m;
    }
}
