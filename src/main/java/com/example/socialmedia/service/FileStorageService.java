package com.example.socialmedia.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;

/**
 * Handles saving uploaded images to the local filesystem.
 * Files are stored under app.upload.dir (default: ./uploads).
 */
@Service
public class FileStorageService {

    @Value("${app.upload.dir:./uploads}")
    private String uploadDir;

    /**
     * Save a multipart file under a sub-folder (e.g. "posts" or "avatars").
     * Returns the web-accessible relative path, e.g. /uploads/posts/abc123.jpg
     */
    public String store(MultipartFile file, String subfolder) throws IOException {
        if (file == null || file.isEmpty()) return null;

        // Validate content type
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new IllegalArgumentException("Only image files are allowed.");
        }

        // Resolve extension from original filename
        String original = file.getOriginalFilename();
        String ext = (original != null && original.contains("."))
                ? original.substring(original.lastIndexOf('.'))
                : ".jpg";

        // Unique file name
        String filename = UUID.randomUUID().toString() + ext;

        // Ensure directory exists
        Path dir = Paths.get(uploadDir, subfolder);
        Files.createDirectories(dir);

        // Write bytes
        Path target = dir.resolve(filename);
        Files.copy(file.getInputStream(), target, StandardCopyOption.REPLACE_EXISTING);

        // Return URL path (served by Spring's static-resource handler)
        return "/uploads/" + subfolder + "/" + filename;
    }

    /**
     * Delete a file given its web path (e.g. /uploads/avatars/abc.jpg).
     * Silently ignores if file doesn't exist.
     */
    public void delete(String webPath) {
        if (webPath == null || webPath.isBlank()) return;
        // Convert /uploads/avatars/abc.jpg → ./uploads/avatars/abc.jpg
        String relative = webPath.startsWith("/") ? webPath.substring(1) : webPath;
        Path file = Paths.get(relative);
        try { Files.deleteIfExists(file); } catch (IOException ignored) {}
    }
}
