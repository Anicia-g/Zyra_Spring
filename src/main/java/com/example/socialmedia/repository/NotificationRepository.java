package com.example.socialmedia.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.socialmedia.model.Notification;
import com.example.socialmedia.model.User;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientOrderByCreatedAtDesc(User user);

    // ✅ MUST be this exact name
    int countByRecipientAndReadFalse(User user);
}