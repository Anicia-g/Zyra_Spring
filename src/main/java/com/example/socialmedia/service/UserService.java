package com.example.socialmedia.service;

import com.example.socialmedia.model.User;
import com.example.socialmedia.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@Service
public class UserService {

    @Autowired private UserRepository     userRepository;
    @Autowired private PasswordEncoder    passwordEncoder;
    @Autowired private FileStorageService fileStorageService;

    public User registerUser(String username, String password) {
        if (userRepository.findByUsername(username).isPresent()) {
            throw new RuntimeException("Username already exists");
        }
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setRole("ROLE_USER");
        return userRepository.save(user);
    }

    public List<User> getAllUsers() { return userRepository.findAll(); }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public User findByUsername(String username) {
        return userRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    public void deleteUser(Long id) { userRepository.deleteById(id); }

    // ─── Profile Update ───────────────────────────────────────────────────────

    @Transactional
    public User updateProfile(Long userId, String fullName, String bio,
                              String email, MultipartFile avatar) throws IOException {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (fullName != null && !fullName.isBlank()) user.setFullName(fullName.trim());
        if (bio      != null)                        user.setBio(bio.trim());
        if (email    != null && !email.isBlank())    user.setEmail(email.trim());

        if (avatar != null && !avatar.isEmpty()) {
            // Remove old avatar
            fileStorageService.delete(user.getProfilePicture());
            String path = fileStorageService.store(avatar, "avatars");
            user.setProfilePicture(path);
        }
        return userRepository.save(user);
    }

    // ─── Block / Unblock ──────────────────────────────────────────────────────

    @Transactional
    public String toggleBlock(Long blockerId, Long targetId) {
        User blocker = userRepository.findById(blockerId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        User target = userRepository.findById(targetId)
                .orElseThrow(() -> new RuntimeException("Target user not found"));

        if (blocker.getBlockedUsers().contains(target)) {
            blocker.getBlockedUsers().remove(target);
            userRepository.save(blocker);
            return "unblocked";
        }
        blocker.getBlockedUsers().add(target);
        userRepository.save(blocker);
        return "blocked";
    }

    public boolean isBlocked(Long blockerId, Long targetId) {
        User blocker = userRepository.findById(blockerId).orElse(null);
        User target  = userRepository.findById(targetId).orElse(null);
        if (blocker == null || target == null) return false;
        return blocker.getBlockedUsers().contains(target);
    }

    // ─── Ban / Unban ──────────────────────────────────────────────────────────

    @Transactional
    public void banUser(Long userId) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        u.setBanned(true);
        userRepository.save(u);
    }

    @Transactional
    public void unbanUser(Long userId) {
        User u = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        u.setBanned(false);
        userRepository.save(u);
    }
}
