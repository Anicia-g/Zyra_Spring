package com.example.socialmedia.controller;

import com.example.socialmedia.model.*;
import com.example.socialmedia.repository.*;
import com.example.socialmedia.service.PostService;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.*;

/**
 * ════════════════════════════════════════════════════════════════════════════
 *  POST CREATION — 415 FIX EXPLAINED
 * ════════════════════════════════════════════════════════════════════════════
 *
 *  ROOT CAUSE — Why 415 Unsupported Media Type happened
 *  ─────────────────────────────────────────────────────
 *  The old createPost() mixed TWO incompatible body-binding annotations on the
 *  SAME method:
 *
 *    @PostMapping(consumes = {"multipart/form-data","application/json","application/x-www-form-urlencoded"})
 *    public ResponseEntity<?> createPost(
 *        @RequestParam(...)  String contentParam,      // ← reads multipart parts
 *        @RequestParam(...)  MultipartFile image,      // ← reads multipart parts
 *        @RequestBody(...)   Map<String,String> body,  // ← reads raw JSON/urlencoded stream
 *        ...)
 *
 *  Spring's DispatcherServlet resolves ONE content-type per request.
 *  When the browser sent "multipart/form-data" (FormData), Spring chose the
 *  multipart resolver — but then @RequestBody tried to read the same input stream
 *  a SECOND time to deserialize JSON.  The stream was already consumed → Spring
 *  threw HttpMediaTypeNotSupportedException (415).
 *
 *  For text-only posts the frontend was also sending plain JSON
 *  Content-Type: application/json — but the @RequestParam fields can't bind
 *  to JSON bodies, so those also failed silently or threw 415.
 *
 *  THE FIX
 *  ───────
 *  1. Accept ONLY "multipart/form-data" in the @PostMapping.
 *  2. Remove @RequestBody entirely.
 *  3. Both "content" and "image" are @RequestParam.
 *     "image" is required = false → Spring won't reject a request where the
 *     part is absent (text-only post).
 *  4. The frontend ALWAYS uses FormData — even for text-only posts.
 *     FormData with just a text field is perfectly valid multipart.
 *  5. The frontend NEVER sets Content-Type manually.  The browser must write
 *     the multipart boundary into the header itself; a manually-set header
 *     without a boundary causes the server to reject the body.
 *
 *  WHY NOT SETTING Content-Type IS REQUIRED
 *  ─────────────────────────────────────────
 *  multipart/form-data requires a unique boundary string in the header, e.g.:
 *    Content-Type: multipart/form-data; boundary=----WebKitFormBoundary7MA4YW
 *  The browser generates this boundary and inserts matching delimiters into
 *  the body.  If you set Content-Type manually you OMIT the boundary → the
 *  server cannot parse the body → 400 or 415.
 *
 *  HOW FormData FIXES BOTH CASES
 *  ──────────────────────────────
 *  • Text-only post:   FormData with one part ("content") → valid multipart
 *  • Text + image:     FormData with two parts ("content" + "image") → valid multipart
 *  Same endpoint handles both; the image parameter is just absent for text-only.
 * ════════════════════════════════════════════════════════════════════════════
 */
@RestController
@RequestMapping("/api/posts")
public class PostController {

    @Autowired private PostService        postService;
    @Autowired private UserRepository     userRepository;
    @Autowired private FollowerRepository followerRepository;
    @Autowired private PostRepository     postRepository;

    // ─── GET posts ────────────────────────────────────────────────────────────

    @GetMapping
    public ResponseEntity<?> getPosts(
            @RequestParam(required = false) String feed,
            @RequestParam(required = false) Long   userId,
            HttpSession session) {

        Long sessionUserId = (Long) session.getAttribute("userId");
        List<Post> posts;

        if (userId != null) {
            User target = userRepository.findById(userId).orElse(null);
            posts = (target != null)
                    ? postRepository.findByAuthorOrderByCreatedAtDesc(target)
                    : List.of();
        } else if ("following".equals(feed) && sessionUserId != null) {
            User me = userRepository.findById(sessionUserId).orElse(null);
            if (me != null) {
                List<User> sources = new ArrayList<>();
                sources.add(me);
                followerRepository.findByFollower(me).forEach(f -> sources.add(f.getFollowing()));
                posts = postRepository.findByAuthorsOrderByCreatedAtDesc(sources);
            } else {
                posts = postService.getAllPosts();
            }
        } else {
            posts = postService.getAllPosts();
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (Post p : posts) {
            Map<String, Object> m = postToMap(p);
            m.put("likedByMe", sessionUserId != null && postService.hasLiked(sessionUserId, p.getId()));
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    // ─── CREATE post ──────────────────────────────────────────────────────────
    //
    //  consumes = "multipart/form-data"  ← only this, no JSON, no urlencoded
    //  "content"  @RequestParam required     ← always present
    //  "image"    @RequestParam required=false ← optional; null for text-only
    //
    //  NO @RequestBody anywhere → no stream conflict → no 415.

    @PostMapping(consumes = "multipart/form-data")
    public ResponseEntity<?> createPost(
            @RequestParam("content")                        String        content,
            @RequestParam(value = "image", required = false) MultipartFile image,
            HttpSession session) {

        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) {
            return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        }

        try {
            // PostService.createPost() already handles null/empty image safely
            Post post = postService.createPost(userId, content, image);
            return ResponseEntity.ok(postToMap(post));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    // ─── LIKE post ────────────────────────────────────────────────────────────

    @PostMapping("/{id}/like")
    public ResponseEntity<?> likePost(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        return ResponseEntity.ok(Map.of("status", postService.likePost(userId, id)));
    }

    // ─── REPORT post ──────────────────────────────────────────────────────────

    @PostMapping("/{id}/report")
    public ResponseEntity<?> reportPost(@PathVariable Long id,
                                        @RequestBody(required = false) Map<String, String> body,
                                        HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        String reason = (body != null) ? body.getOrDefault("reason", "") : "";
        return ResponseEntity.ok(Map.of("status", postService.reportPost(userId, id, reason)));
    }

    // ─── COMMENTS ─────────────────────────────────────────────────────────────

    @PostMapping("/{id}/comments")
    public ResponseEntity<?> addComment(@PathVariable Long id,
                                        @RequestBody Map<String, String> body,
                                        HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        try {
            Comment c = postService.addComment(userId, id, body.get("content"));
            Map<String, Object> map = commentToMap(c);
            map.put("likedByMe", false);
            return ResponseEntity.ok(map);
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/{id}/comments")
    public ResponseEntity<?> getComments(@PathVariable Long id, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        List<Comment> comments = postService.getComments(id);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Comment c : comments) {
            Map<String, Object> m = commentToMap(c);
            m.put("likedByMe", userId != null && postService.hasLikedComment(userId, c.getId()));
            result.add(m);
        }
        return ResponseEntity.ok(result);
    }

    // ─── LIKE comment ─────────────────────────────────────────────────────────

    @PostMapping("/comments/{commentId}/like")
    public ResponseEntity<?> likeComment(@PathVariable Long commentId, HttpSession session) {
        Long userId = (Long) session.getAttribute("userId");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        return ResponseEntity.ok(Map.of("status", postService.likeComment(userId, commentId)));
    }

    // ─── DELETE post ──────────────────────────────────────────────────────────

    @DeleteMapping("/{id}")
    public ResponseEntity<?> deletePost(@PathVariable Long id, HttpSession session) {
        Long    userId  = (Long)    session.getAttribute("userId");
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (userId == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));

        Optional<Post> postOpt = postService.getPostById(id);
        if (postOpt.isEmpty()) return ResponseEntity.notFound().build();

        Post post = postOpt.get();
        if (!post.getAuthor().getId().equals(userId) && (isAdmin == null || !isAdmin)) {
            return ResponseEntity.status(403).body(Map.of("error", "Not authorized."));
        }
        postService.deletePost(id);
        return ResponseEntity.ok(Map.of("message", "Post deleted."));
    }

    @DeleteMapping("/comments/{commentId}")
    public ResponseEntity<?> deleteComment(@PathVariable Long commentId, HttpSession session) {
        Long    userId  = (Long)    session.getAttribute("userId");
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (userId  == null) return ResponseEntity.status(401).body(Map.of("error", "Not logged in."));
        if (isAdmin == null || !isAdmin)
            return ResponseEntity.status(403).body(Map.of("error", "Admins only."));
        postService.deleteComment(commentId);
        return ResponseEntity.ok(Map.of("message", "Comment deleted."));
    }

    // ─── Mapping helpers ──────────────────────────────────────────────────────

    private Map<String, Object> postToMap(Post p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",           p.getId());
        m.put("content",      p.getContent());
        m.put("imagePath",    p.getImagePath() != null ? p.getImagePath() : "");
        m.put("author",       p.getAuthor().getUsername());
        m.put("authorId",     p.getAuthor().getId());
        m.put("authorName",   p.getAuthor().getFullName() != null
                              ? p.getAuthor().getFullName() : p.getAuthor().getUsername());
        m.put("authorAvatar", p.getAuthor().getProfilePicture() != null
                              ? p.getAuthor().getProfilePicture() : "");
        m.put("likes",        p.getLikes());
        m.put("reportCount",  p.getReportCount());
        m.put("createdAt",    p.getFormattedTime());
        m.put("commentCount", p.getComments().size());
        return m;
    }

    private Map<String, Object> commentToMap(Comment c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id",        c.getId());
        m.put("content",   c.getContent());
        m.put("author",    c.getAuthor().getUsername());
        m.put("authorId",  c.getAuthor().getId());
        m.put("likeCount", c.getLikeCount());
        m.put("createdAt", c.getFormattedTime());
        return m;
    }
}
