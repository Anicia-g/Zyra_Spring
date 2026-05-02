package com.example.socialmedia.model;

import jakarta.persistence.*;
import java.util.HashSet;
import java.util.Set;

/**
 * Core user entity.
 * Extended with: profilePicture, banned flag, blockedUsers set.
 */
@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String username;

    private String password;
    private String role;

    private String fullName;

    @Column(length = 500)
    private String bio;

    private String email;

    /** Relative path to profile picture, e.g. /uploads/avatars/12.jpg */
    private String profilePicture;

    /** Admin can ban a user; banned users cannot log in */
    @Column(nullable = false)
    private boolean banned = false;

    /** Users this user has blocked */
    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
        name = "user_blocks",
        joinColumns        = @JoinColumn(name = "blocker_id"),
        inverseJoinColumns = @JoinColumn(name = "blocked_id")
    )
    private Set<User> blockedUsers = new HashSet<>();

    // ── Getters / Setters ────────────────────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }

    public String getBio() { return bio; }
    public void setBio(String bio) { this.bio = bio; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getProfilePicture() { return profilePicture; }
    public void setProfilePicture(String profilePicture) { this.profilePicture = profilePicture; }

    public boolean isBanned() { return banned; }
    public void setBanned(boolean banned) { this.banned = banned; }

    public Set<User> getBlockedUsers() { return blockedUsers; }
    public void setBlockedUsers(Set<User> blockedUsers) { this.blockedUsers = blockedUsers; }

    /** Convenience helper */
    public boolean hasBlocked(User other) {
        return blockedUsers != null && blockedUsers.contains(other);
    }
}
