package com.example.socialmedia.controller;

import com.example.socialmedia.model.User;
import com.example.socialmedia.repository.UserRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.security.Principal;
import java.util.*;

@Controller
public class AuthController {

    @Autowired private UserRepository userRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String password,
                           @RequestParam(required = false) String fullName,
                           @RequestParam(required = false) String email,
                           @RequestParam(required = false) String bio,
                           RedirectAttributes ra) {

        if (userRepository.findByUsername(username).isPresent()) {
            ra.addAttribute("error", "true");
            return "redirect:/signup";
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole("ROLE_USER");
        user.setFullName(fullName != null && !fullName.isBlank() ? fullName.trim() : username);
        user.setEmail(email    != null ? email.trim()    : "");
        user.setBio(bio        != null ? bio.trim()      : "");
        userRepository.save(user);

        ra.addAttribute("success", "true");
        return "redirect:/login";
    }

    /** Current logged-in user's own profile data */
    @GetMapping("/api/users/me")
    @ResponseBody
    public Object currentUser(Principal principal) {
        if (principal == null) return Map.of("error", "Not authenticated");
        Optional<User> userOpt = userRepository.findByUsername(principal.getName());
        if (userOpt.isEmpty()) return Map.of("error", "User not found");
        return buildUserMap(userOpt.get());
    }

    /** Any user's public profile by ID */
    @GetMapping("/api/users/{id}")
    @ResponseBody
    public Object userById(@PathVariable Long id) {
        Optional<User> u = userRepository.findById(id);
        if (u.isEmpty()) return Map.of("error", "Not found");
        return buildUserMap(u.get());
    }

    /** All non-admin users (admin dashboard) */
    @GetMapping("/api/users")
    @ResponseBody
    public Object allUsers(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return Map.of("error", "Admins only.");
        return userRepository.findAll().stream()
                .filter(u -> !"ROLE_ADMIN".equals(u.getRole()))
                .map(this::buildUserMap).toList();
    }

    private Map<String, Object> buildUserMap(User u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",             u.getId());
        m.put("username",       u.getUsername());
        m.put("fullName",       u.getFullName()       != null ? u.getFullName()       : u.getUsername());
        m.put("email",          u.getEmail()          != null ? u.getEmail()          : "");
        m.put("bio",            u.getBio()            != null ? u.getBio()            : "");
        m.put("role",           u.getRole()           != null ? u.getRole()           : "ROLE_USER");
        m.put("profilePicture", u.getProfilePicture() != null ? u.getProfilePicture() : "");
        m.put("banned",         u.isBanned());
        return m;
    }
}
