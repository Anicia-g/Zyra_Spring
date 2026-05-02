package com.example.socialmedia.service;

import com.example.socialmedia.model.*;
import com.example.socialmedia.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;

@Service
public class PostService {

    @Autowired private PostRepository       postRepository;
    @Autowired private CommentRepository    commentRepository;
    @Autowired private LikeRepository       likeRepository;
    @Autowired private UserRepository       userRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private ReportRepository     reportRepository;
    @Autowired private FileStorageService   fileStorageService;

    @Value("${app.report.threshold:5}")
    private int reportThreshold;

    // ─── Posts ────────────────────────────────────────────────────────────────

    @Transactional
    public Post createPost(Long authorId, String content, MultipartFile image) throws IOException {
        if (content == null || content.trim().isEmpty()) {
            throw new RuntimeException("Post content cannot be empty.");
        }
        User author = userRepository.findById(authorId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Post post = new Post();
        post.setContent(content.trim());
        post.setAuthor(author);

        // Handle optional image upload
        if (image != null && !image.isEmpty()) {
            String path = fileStorageService.store(image, "posts");
            post.setImagePath(path);
        }

        return postRepository.save(post);
    }

    public List<Post> getAllPosts() {
        return postRepository.findAllByOrderByCreatedAtDesc();
    }

    public Optional<Post> getPostById(Long id) {
        return postRepository.findById(id);
    }

    // ─── Like / Unlike Post ───────────────────────────────────────────────────

    @Transactional
    public String likePost(Long userId, Long postId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        if (likeRepository.existsByUserAndPost(user, post)) {
            likeRepository.findByUserAndPost(user, post).ifPresent(likeRepository::delete);
            post.setLikes(Math.max(0, post.getLikes() - 1));
            postRepository.save(post);
            return "unliked";
        }

        Like like = new Like();
        like.setUser(user);
        like.setPost(post);
        likeRepository.save(like);
        post.setLikes(post.getLikes() + 1);
        postRepository.save(post);

        if (!post.getAuthor().getId().equals(userId)) {
            Notification n = new Notification();
            n.setRecipient(post.getAuthor());
            n.setMessage(user.getUsername() + " liked your post");
            notificationRepository.save(n);
        }
        return "liked";
    }

    public boolean hasLiked(Long userId, Long postId) {
        Optional<User> user = userRepository.findById(userId);
        Optional<Post> post = postRepository.findById(postId);
        if (user.isEmpty() || post.isEmpty()) return false;
        return likeRepository.existsByUserAndPost(user.get(), post.get());
    }

    // ─── Comment Like / Unlike ────────────────────────────────────────────────

    @Transactional
    public String likeComment(Long userId, Long commentId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new RuntimeException("Comment not found"));

        if (comment.getLikedByUsers().contains(user)) {
            comment.getLikedByUsers().remove(user);
            commentRepository.save(comment);
            return "unliked";
        }

        comment.getLikedByUsers().add(user);
        commentRepository.save(comment);

        // Notify comment author
        if (!comment.getAuthor().getId().equals(userId)) {
            Notification n = new Notification();
            n.setRecipient(comment.getAuthor());
            n.setMessage(user.getUsername() + " liked your comment");
            notificationRepository.save(n);
        }
        return "liked";
    }

    public boolean hasLikedComment(Long userId, Long commentId) {
        User user = userRepository.findById(userId).orElse(null);
        Comment comment = commentRepository.findById(commentId).orElse(null);
        if (user == null || comment == null) return false;
        return comment.getLikedByUsers().contains(user);
    }

    // ─── Comments ─────────────────────────────────────────────────────────────

    @Transactional
    public Comment addComment(Long userId, Long postId, String content) {
        if (content == null || content.trim().isEmpty()) {
            throw new RuntimeException("Comment cannot be empty.");
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        Comment comment = new Comment();
        comment.setAuthor(user);
        comment.setPost(post);
        comment.setContent(content.trim());
        commentRepository.save(comment);

        if (!post.getAuthor().getId().equals(userId)) {
            Notification n = new Notification();
            n.setRecipient(post.getAuthor());
            n.setMessage(user.getUsername() + " commented on your post");
            notificationRepository.save(n);
        }
        return comment;
    }

    public List<Comment> getComments(Long postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found"));
        return commentRepository.findByPostOrderByCreatedAtAsc(post);
    }

    // ─── Delete ───────────────────────────────────────────────────────────────

    @Transactional
    public void deletePost(Long postId) {
        postRepository.findById(postId).ifPresent(post -> {
            // Remove image file if present
            fileStorageService.delete(post.getImagePath());
            postRepository.delete(post);
        });
    }

    @Transactional
    public void deleteComment(Long commentId) {
        commentRepository.deleteById(commentId);
    }

    // ─── Reports ──────────────────────────────────────────────────────────────

    @Transactional
    public String reportPost(Long reporterId, Long postId, String reason) {
        User reporter = userRepository.findById(reporterId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new RuntimeException("Post not found"));

        // Prevent duplicate reports
        if (reportRepository.findByReporterAndReportedPost(reporter, post).isPresent()) {
            return "already_reported";
        }

        Report report = new Report();
        report.setReporter(reporter);
        report.setReportedPost(post);
        report.setType(Report.ReportType.POST);
        report.setReason(reason);
        reportRepository.save(report);

        // Update post report count
        post.setReportCount(post.getReportCount() + 1);
        postRepository.save(post);

        // Notify admin if threshold reached
        if (post.getReportCount() >= reportThreshold) {
            notifyAdmin("⚠️ Post #" + postId + " by @" + post.getAuthor().getUsername()
                    + " has been reported " + post.getReportCount() + " times.");
        }
        return "reported";
    }

    @Transactional
    public String reportUser(Long reporterId, Long targetUserId, String reason) {
        User reporter = userRepository.findById(reporterId)
                .orElseThrow(() -> new RuntimeException("User not found"));
        User target = userRepository.findById(targetUserId)
                .orElseThrow(() -> new RuntimeException("Target user not found"));

        if (reportRepository.findByReporterAndReportedUser(reporter, target).isPresent()) {
            return "already_reported";
        }

        Report report = new Report();
        report.setReporter(reporter);
        report.setReportedUser(target);
        report.setType(Report.ReportType.USER);
        report.setReason(reason);
        reportRepository.save(report);

        int count = reportRepository.countByReportedUser(target);
        if (count >= reportThreshold) {
            notifyAdmin("⚠️ User @" + target.getUsername()
                    + " has been reported " + count + " times.");
        }
        return "reported";
    }

    /** Send a notification to every admin user */
    private void notifyAdmin(String message) {
        userRepository.findAll().stream()
                .filter(u -> "ROLE_ADMIN".equals(u.getRole()))
                .forEach(admin -> {
                    Notification n = new Notification();
                    n.setRecipient(admin);
                    n.setMessage(message);
                    notificationRepository.save(n);
                });
    }
}
