package com.example.socialmedia.service;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.socialmedia.model.Notification;
import com.example.socialmedia.model.User;
import com.example.socialmedia.repository.NotificationRepository;
import com.example.socialmedia.repository.UserRepository;

@Service
public class NotificationService {

    @Autowired
    private NotificationRepository notificationRepository;

    @Autowired
    private UserRepository userRepository;

    @Transactional
    public List<Notification> getNotifications(Long userId) {

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        List<Notification> list =
                notificationRepository.findByRecipientOrderByCreatedAtDesc(user);

        // mark all as read
        list.forEach(n -> n.setRead(true));
        notificationRepository.saveAll(list);

        return list;
    }

    public int getUnreadCount(Long userId) {

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) return 0;

        // ✅ FIXED HERE (removed "Is")
        return notificationRepository.countByRecipientAndReadFalse(user);
    }
}