package com.example.socialmedia.controller;

import com.example.socialmedia.model.Report;
import com.example.socialmedia.repository.PostRepository;
import com.example.socialmedia.repository.ReportRepository;
import com.example.socialmedia.repository.UserRepository;
import com.example.socialmedia.service.PostService;
import com.example.socialmedia.service.UserService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    @Autowired private UserRepository   userRepository;
    @Autowired private PostRepository   postRepository;
    @Autowired private ReportRepository reportRepository;
    @Autowired private UserService      userService;
    @Autowired private PostService      postService;

    private boolean isAdmin(HttpSession session) {
        Boolean a = (Boolean) session.getAttribute("isAdmin");
        return a != null && a;
    }

    // ─── Users ────────────────────────────────────────────────────────────────

    @GetMapping("/users")
    public ResponseEntity<?> getAllUsers(HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Admins only."));
        return ResponseEntity.ok(userRepository.findAll().stream()
                .filter(u -> !"ROLE_ADMIN".equals(u.getRole()))
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id",       u.getId());
                    m.put("username", u.getUsername());
                    m.put("fullName", u.getFullName() != null ? u.getFullName() : u.getUsername());
                    m.put("email",    u.getEmail()    != null ? u.getEmail()    : "");
                    m.put("banned",   u.isBanned());
                    m.put("reportCount", reportRepository.countByReportedUser(u));
                    return m;
                }).toList());
    }

    @DeleteMapping("/user/{id}")
    public ResponseEntity<?> deleteUser(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Admins only."));
        userRepository.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "User deleted."));
    }

    @PostMapping("/user/{id}/ban")
    public ResponseEntity<?> banUser(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Admins only."));
        userService.banUser(id);
        return ResponseEntity.ok(Map.of("message", "User banned."));
    }

    @PostMapping("/user/{id}/unban")
    public ResponseEntity<?> unbanUser(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Admins only."));
        userService.unbanUser(id);
        return ResponseEntity.ok(Map.of("message", "User unbanned."));
    }

    // ─── Posts ────────────────────────────────────────────────────────────────

    @GetMapping("/posts")
    public ResponseEntity<?> getAllPosts(HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Admins only."));
        return ResponseEntity.ok(postRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(p -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id",          p.getId());
                    m.put("content",     p.getContent());
                    m.put("author",      p.getAuthor().getUsername());
                    m.put("likes",       p.getLikes());
                    m.put("reportCount", p.getReportCount());
                    m.put("createdAt",   p.getFormattedTime());
                    return m;
                }).toList());
    }

    @DeleteMapping("/post/{id}")
    public ResponseEntity<?> deletePost(@PathVariable Long id, HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Admins only."));
        postService.deletePost(id);
        return ResponseEntity.ok(Map.of("message", "Post deleted."));
    }

    // ─── Reports ──────────────────────────────────────────────────────────────

    @GetMapping("/reports")
    public ResponseEntity<?> getAllReports(HttpSession session) {
        if (!isAdmin(session)) return ResponseEntity.status(403).body(Map.of("error", "Admins only."));
        return ResponseEntity.ok(reportRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(r -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id",       r.getId());
                    m.put("type",     r.getType());
                    m.put("reporter", r.getReporter().getUsername());
                    m.put("reason",   r.getReason() != null ? r.getReason() : "");
                    if (r.getType() == Report.ReportType.POST && r.getReportedPost() != null) {
                        m.put("targetId",   r.getReportedPost().getId());
                        m.put("targetDesc", "Post #" + r.getReportedPost().getId()
                                + " by @" + r.getReportedPost().getAuthor().getUsername());
                    } else if (r.getReportedUser() != null) {
                        m.put("targetId",   r.getReportedUser().getId());
                        m.put("targetDesc", "@" + r.getReportedUser().getUsername());
                    }
                    m.put("createdAt", r.getCreatedAt().toString());
                    return m;
                }).toList());
    }
}
