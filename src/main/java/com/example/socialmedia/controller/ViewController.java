package com.example.socialmedia.controller;

import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class ViewController {

    @GetMapping({"/", "/login"})
    public String login() { return "index"; }

    @GetMapping("/signup")
    public String signup() { return "signup"; }

    @GetMapping("/feed")
    public String feed() { return "feed"; }

    @GetMapping("/profile")
    public String profile() { return "profile"; }

    @GetMapping("/profile/{id}")
    public String userProfile(@PathVariable Long id) { return "profile"; }

    @GetMapping("/notifications")
    public String notifications() { return "notifications"; }

    /** Regular users should never reach /admin — it's admin-only */
    @GetMapping("/admin")
    public String admin(HttpSession session) {
        Boolean isAdmin = (Boolean) session.getAttribute("isAdmin");
        if (isAdmin == null || !isAdmin) return "redirect:/feed";
        return "admin";
    }

    /** Separate admin login page */
    @GetMapping("/admin-login")
    public String adminLogin() { return "admin-login"; }
}
