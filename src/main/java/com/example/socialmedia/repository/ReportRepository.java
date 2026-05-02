package com.example.socialmedia.repository;

import com.example.socialmedia.model.Post;
import com.example.socialmedia.model.Report;
import com.example.socialmedia.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {

    // Check if reporter already reported this post
    Optional<Report> findByReporterAndReportedPost(User reporter, Post post);

    // Check if reporter already reported this user
    Optional<Report> findByReporterAndReportedUser(User reporter, User reportedUser);

    // Count reports for a post (used to check threshold)
    int countByReportedPost(Post post);

    // Count reports for a user
    int countByReportedUser(User user);

    // Get all reports for admin view
    List<Report> findAllByOrderByCreatedAtDesc();

    // Get reports for a specific post
    List<Report> findByReportedPost(Post post);

    // Get reports for a specific user
    List<Report> findByReportedUser(User user);
}
