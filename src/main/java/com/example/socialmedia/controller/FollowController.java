package com.example.socialmedia.controller;

import com.example.socialmedia.dto.UserDTO;
import com.example.socialmedia.model.*;
import com.example.socialmedia.repository.*;
import com.example.socialmedia.service.FollowService;
import com.example.socialmedia.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

/**
 * FollowController — all follow/unfollow and user-search endpoints.
 *
 * ┌─────────────────────────────────────────────────────────────────┐
 * │  ENDPOINT MAP                                                   │
 * ├─────────────────────────────────────────────────────────────────┤
 * │  GET  /api/users/search?query=abc   search users by username   │
 * │  GET  /api/users/{id}/stats         follower/following counts  │
 * │  POST /api/users/{id}/follow        toggle follow/unfollow     │
 * │  GET  /api/users/{id}/followers     full followers list (DTO)  │
 * │  GET  /api/users/{id}/following     full following list (DTO)  │
 * │  GET  /api/follow/check/{id}        is current user following  │
 * │  POST /api/follow/{id}              alias for /{id}/follow     │
 * │  DELETE /api/follow/{id}            explicit unfollow          │
 * │  GET  /api/users/following-ids      IDs the current user follows│
 * └─────────────────────────────────────────────────────────────────┘
 */
@RestController
public class FollowController {

    @Autowired private UserRepository     userRepository;
    @Autowired private FollowerRepository followerRepository;
    @Autowired private FollowService      followService;
    @Autowired private UserService        userService;

    // ─── Search users ─────────────────────────────────────────────────────────
    //
    //  GET /api/users/search?query=abc
    //  Also accepts ?q=abc (legacy alias used by old frontend code)
    //
    //  Returns:  id, username, fullName, profilePicture, following (bool)
    //  Excludes: self, blocked users, users who blocked me

    @GetMapping("/api/users/search")
    public ResponseEntity<?> search(
            @RequestParam(value = "query", defaultValue = "") String query,
            @RequestParam(value = "q",     defaultValue = "") String qAlias,
            HttpSession session) {

        // Accept both ?query= and ?q= parameter names
        String q = !query.isBlank() ? query : qAlias;
        if (q.isBlank()) return ResponseEntity.ok(List.of());

        Long myId = (Long) session.getAttribute("userId");
        List<User> users = userRepository.searchUsers(q);
        List<Map<String, Object>> result = new ArrayList<>();

        for (User u : users) {
            // Skip self
            if (myId != null && u.getId().equals(myId)) continue;
            // Skip blocked relationships
            if (myId != null) {
                if (userService.isBlocked(myId, u.getId())) continue;
                if (userService.isBlocked(u.getId(), myId)) continue;
            }

            boolean following = false;
            if (myId != null) {
                User me = userRepository.findById(myId).orElse(null);
                if (me != null) following = followerRepository.existsByFollowerAndFollowing(me, u);
            }

            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id",             u.getId());
            m.put("username",       u.getUsername());
            m.put("fullName",       u.getFullName() != null ? u.getFullName() : u.getUsername());
            m.put("profilePicture", u.getProfilePicture() != null ? u.getProfilePicture() : "");
            m.put("following",      following);
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    // ─── Stats ────────────────────────────────────────────────────────────────

    @GetMapping("/api/users/{id}/stats")
    public ResponseEntity<?> stats(@PathVariable Long id, HttpSession session) {
        Long myId   = (Long) session.getAttribute("userId");
        User target = userRepository.findById(id).orElse(null);
        if (target == null) return ResponseEntity.notFound().build();

        // If viewer is blocked by the target, return minimal info
        if (myId != null && userService.isBlocked(id, myId)) {
            return ResponseEntity.ok(Map.of(
                    "id", target.getId(), "username", target.getUsername(),
                    "fullName", target.getFullName() != null ? target.getFullName() : target.getUsername(),
                    "bio", "", "followers", 0, "following", 0, "isFollowing", false, "blocked", true));
        }

        long followerCount = followerRepository.findByFollowing(target).size();
        long followingCount = followerRepository.findByFollower(target).size();
        boolean isFollowing = false;
        if (myId != null && !myId.equals(id)) {
            User me = userRepository.findById(myId).orElse(null);
            if (me != null) isFollowing = followerRepository.existsByFollowerAndFollowing(me, target);
        }

        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",          target.getId());
        m.put("username",    target.getUsername());
        m.put("fullName",    target.getFullName() != null ? target.getFullName() : target.getUsername());
        m.put("bio",         target.getBio() != null ? target.getBio() : "");
        m.put("followers",   followerCount);
        m.put("following",   followingCount);
        m.put("isFollowing", isFollowing);
        m.put("blocked",     false);
        return ResponseEntity.ok(m);
    }

    // ─── Toggle follow/unfollow ───────────────────────────────────────────────
    //
    //  POST /api/users/{id}/follow
    //  Returns { "status": "followed" | "unfollowed" }

    @PostMapping("/api/users/{id}/follow")
    public ResponseEntity<?> follow(@PathVariable Long id, HttpSession session) {
        Long myId = (Long) session.getAttribute("userId");
        if (myId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        if (myId.equals(id)) return ResponseEntity.badRequest().body(Map.of("error", "Can't follow yourself."));

        if (userService.isBlocked(id, myId) || userService.isBlocked(myId, id)) {
            return ResponseEntity.status(403).body(Map.of("error", "Action not allowed."));
        }

        try {
            String status = followService.toggleFollow(myId, id);
            return ResponseEntity.ok(Map.of("status", status));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ─── /api/follow/* aliases ────────────────────────────────────────────────
    //
    //  POST   /api/follow/{userId}        → follow
    //  DELETE /api/follow/{userId}        → explicit unfollow
    //  GET    /api/follow/check/{userId}  → check

    @PostMapping("/api/follow/{userId}")
    public ResponseEntity<?> followAlias(@PathVariable Long userId, HttpSession session) {
        return follow(userId, session);
    }

    @DeleteMapping("/api/follow/{userId}")
    public ResponseEntity<?> unfollow(@PathVariable Long userId, HttpSession session) {
        Long myId = (Long) session.getAttribute("userId");
        if (myId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));

        User me     = userRepository.findById(myId).orElse(null);
        User target = userRepository.findById(userId).orElse(null);
        if (me == null || target == null) return ResponseEntity.notFound().build();

        followerRepository.findByFollowerAndFollowing(me, target)
                          .ifPresent(followerRepository::delete);
        return ResponseEntity.ok(Map.of("status", "unfollowed"));
    }

    @GetMapping("/api/follow/check/{userId}")
    public ResponseEntity<?> checkFollow(@PathVariable Long userId, HttpSession session) {
        Long myId = (Long) session.getAttribute("userId");
        if (myId == null) return ResponseEntity.ok(Map.of("following", false));
        return ResponseEntity.ok(Map.of("following", followService.isFollowing(myId, userId)));
    }

    // ─── Followers list ───────────────────────────────────────────────────────
    //
    //  GET /api/users/{id}/followers
    //  Returns List<UserDTO>  — id, username, fullName, profilePic
    //  Uses FollowService.getFollowers() which calls findByFollowing(user)

    @GetMapping("/api/users/{id}/followers")
    public ResponseEntity<?> getFollowers(@PathVariable Long id) {
        if (userRepository.findById(id).isEmpty()) return ResponseEntity.notFound().build();
        List<UserDTO> followers = followService.getFollowers(id);
        return ResponseEntity.ok(followers);
    }

    // ─── Following list ───────────────────────────────────────────────────────
    //
    //  GET /api/users/{id}/following
    //  Returns List<UserDTO>  — id, username, fullName, profilePic
    //  Uses FollowService.getFollowing() which calls findByFollower(user)

    @GetMapping("/api/users/{id}/following")
    public ResponseEntity<?> getFollowing(@PathVariable Long id) {
        if (userRepository.findById(id).isEmpty()) return ResponseEntity.notFound().build();
        List<UserDTO> following = followService.getFollowing(id);
        return ResponseEntity.ok(following);
    }

    // ─── Following IDs (feed filter) ─────────────────────────────────────────

    @GetMapping("/api/users/following-ids")
    public ResponseEntity<?> followingIds(HttpSession session) {
        Long myId = (Long) session.getAttribute("userId");
        if (myId == null) return ResponseEntity.ok(List.of());
        User me = userRepository.findById(myId).orElse(null);
        if (me == null) return ResponseEntity.ok(List.of());
        List<Long> ids = followerRepository.findByFollower(me)
                .stream().map(f -> f.getFollowing().getId()).toList();
        return ResponseEntity.ok(ids);
    }
}
