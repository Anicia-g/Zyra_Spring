package com.example.socialmedia.service;

import com.example.socialmedia.dto.UserDTO;
import com.example.socialmedia.model.*;
import com.example.socialmedia.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * FollowService — owns all follow/unfollow business logic.
 *
 * Keeps the Follow (Follower entity) table:
 *   followers(id, follower_id, following_id)
 *
 * Key methods
 *   toggleFollow(followerId, targetId) → "followed" | "unfollowed"
 *   isFollowing(followerId, targetId)  → boolean
 *   getFollowers(userId)               → List<UserDTO>   (who follows userId)
 *   getFollowing(userId)               → List<UserDTO>   (who userId follows)
 */
@Service
public class FollowService {

    @Autowired private UserRepository         userRepository;
    @Autowired private FollowerRepository     followerRepository;
    @Autowired private NotificationRepository notificationRepository;

    // ── Toggle follow/unfollow ────────────────────────────────────────────────

    /**
     * If the relationship follower→target already exists → delete it → "unfollowed"
     * Otherwise create it → "followed"
     * Sends a notification to the target on follow.
     * Prevents duplicate follows via unique constraint + check here.
     */
    @Transactional
    public String toggleFollow(Long followerId, Long targetId) {
        if (followerId.equals(targetId)) {
            throw new RuntimeException("You cannot follow yourself.");
        }

        User follower = userRepository.findById(followerId)
                .orElseThrow(() -> new RuntimeException("Follower user not found: " + followerId));
        User target = userRepository.findById(targetId)
                .orElseThrow(() -> new RuntimeException("Target user not found: " + targetId));

        Optional<Follower> existing = followerRepository.findByFollowerAndFollowing(follower, target);

        if (existing.isPresent()) {
            // Already following → unfollow
            followerRepository.delete(existing.get());
            followerRepository.flush();
            return "unfollowed";
        }

        // Not following → follow
        Follower rel = new Follower();
        rel.setFollower(follower);
        rel.setFollowing(target);
        followerRepository.save(rel);

        // Notify target
        Notification n = new Notification();
        n.setRecipient(target);
        n.setMessage(follower.getUsername() + " started following you");
        notificationRepository.save(n);

        return "followed";
    }

    // ── Check ────────────────────────────────────────────────────────────────

    public boolean isFollowing(Long followerId, Long targetId) {
        User follower = userRepository.findById(followerId).orElse(null);
        User target   = userRepository.findById(targetId).orElse(null);
        if (follower == null || target == null) return false;
        return followerRepository.existsByFollowerAndFollowing(follower, target);
    }

    // ── Lists ────────────────────────────────────────────────────────────────

    /**
     * Returns the list of users who follow {userId}.
     * Uses findByFollowing(target) — each Follower row whose "following" = target.
     * Returns safe UserDTOs (no passwords).
     */
    public List<UserDTO> getFollowers(Long userId) {
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        return followerRepository.findByFollowing(target)
                .stream()
                .map(rel -> toDTO(rel.getFollower()))
                .collect(Collectors.toList());
    }

    /**
     * Returns the list of users that {userId} is following.
     * Uses findByFollower(user) — each Follower row whose "follower" = user.
     * Returns safe UserDTOs (no passwords).
     */
    public List<UserDTO> getFollowing(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found: " + userId));

        return followerRepository.findByFollower(user)
                .stream()
                .map(rel -> toDTO(rel.getFollowing()))
                .collect(Collectors.toList());
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private UserDTO toDTO(User u) {
        return new UserDTO(
                u.getId(),
                u.getUsername(),
                u.getFullName() != null ? u.getFullName() : u.getUsername(),
                u.getProfilePicture() != null ? u.getProfilePicture() : ""
        );
    }
}
