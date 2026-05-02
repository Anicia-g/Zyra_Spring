package com.example.socialmedia.dto;

/**
 * Safe Data Transfer Object for User.
 * Never exposes password, banned flag, or blocked-users list.
 *
 * Used everywhere we return user data to the frontend:
 *   - /api/users/{id}/followers
 *   - /api/users/{id}/following
 *   - /api/users/search
 */
public class UserDTO {

    private Long   id;
    private String username;
    private String fullName;
    private String profilePic;   // maps to User.profilePicture

    public UserDTO() {}

    public UserDTO(Long id, String username, String fullName, String profilePic) {
        this.id         = id;
        this.username   = username;
        this.fullName   = (fullName != null && !fullName.isBlank()) ? fullName : username;
        this.profilePic = (profilePic != null) ? profilePic : "";
    }

    // ── Getters & Setters ────────────────────────────────────────────────────
    public Long   getId()                  { return id; }
    public void   setId(Long id)           { this.id = id; }

    public String getUsername()             { return username; }
    public void   setUsername(String u)     { this.username = u; }

    public String getFullName()             { return fullName; }
    public void   setFullName(String fn)    { this.fullName = fn; }

    public String getProfilePic()           { return profilePic; }
    public void   setProfilePic(String pic) { this.profilePic = pic; }
}
