package com.example.socialmedia.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * Represents a user report against either a Post or another User.
 * Only one of (reportedPost, reportedUser) will be non-null.
 */
@Entity
@Table(name = "reports",
       uniqueConstraints = {
           @UniqueConstraint(columnNames = {"reporter_id", "reported_post_id"}),
           @UniqueConstraint(columnNames = {"reporter_id", "reported_user_id"})
       })
public class Report {

    public enum ReportType { POST, USER }

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reporter_id", nullable = false)
    private User reporter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_post_id")
    private Post reportedPost;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reported_user_id")
    private User reportedUser;

    @Enumerated(EnumType.STRING)
    private ReportType type;

    @Column(length = 300)
    private String reason;

    private LocalDateTime createdAt = LocalDateTime.now();

    // ── Getters / Setters ────────────────────────────────────────────────────

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public User getReporter() { return reporter; }
    public void setReporter(User reporter) { this.reporter = reporter; }

    public Post getReportedPost() { return reportedPost; }
    public void setReportedPost(Post reportedPost) { this.reportedPost = reportedPost; }

    public User getReportedUser() { return reportedUser; }
    public void setReportedUser(User reportedUser) { this.reportedUser = reportedUser; }

    public ReportType getType() { return type; }
    public void setType(ReportType type) { this.type = type; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
