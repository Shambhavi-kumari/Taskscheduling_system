package com.promanage.controller;

import com.promanage.dao.UserDAO;
import com.promanage.model.AppUser;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.Map;

/**
 * AuthController
 *
 * Handles login, register, logout, and current user info.
 *
 * Endpoints:
 *   POST /auth/login     → Authenticate and create session
 *   POST /auth/register  → Register a new VIEWER account
 *   POST /auth/logout    → Invalidate session
 *   GET  /auth/me        → Return current user's username + role
 */
@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthenticationManager authenticationManager;
    private final UserDAO               userDAO;
    private final PasswordEncoder       passwordEncoder;

    public AuthController(AuthenticationManager authenticationManager,
                          UserDAO userDAO,
                          PasswordEncoder passwordEncoder) {
        this.authenticationManager = authenticationManager;
        this.userDAO               = userDAO;
        this.passwordEncoder       = passwordEncoder;
    }

    // ── POST /auth/login ──────────────────────────────────────────────────
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody Map<String, String> body,
                                   HttpServletRequest request) {
        String username = body.get("username");
        String password = body.get("password");

        if (username == null || password == null)
            return ResponseEntity.badRequest().body(Map.of("error", "Username and password are required"));

        try {
            Authentication auth = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(username, password)
            );

            // Store authentication in a new HTTP session
            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);

            HttpSession session = request.getSession(true);
            session.setAttribute("SPRING_SECURITY_CONTEXT", context);

            String role = auth.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .findFirst()
                .orElse("ROLE_VIEWER")
                .replace("ROLE_", "");

            // Get full name from DB
            AppUser user = userDAO.findByUsername(username);
            String fullName = user != null ? user.getFullName() : username;

            return ResponseEntity.ok(Map.of(
                "username", username,
                "role",     role,
                "fullName", fullName != null ? fullName : username
            ));

        } catch (BadCredentialsException e) {
            return ResponseEntity.status(401).body(Map.of("error", "Invalid username or password"));
        } catch (Exception e) {
            return ResponseEntity.status(500).body(Map.of("error", "Login failed: " + e.getMessage()));
        }
    }

    // ── POST /auth/register ───────────────────────────────────────────────
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody Map<String, String> body) {
        String username = body.get("username");
        String password = body.get("password");
        String fullName = body.get("fullName");

        if (username == null || username.isBlank())
            return ResponseEntity.badRequest().body(Map.of("error", "Username is required"));
        if (password == null || password.length() < 6)
            return ResponseEntity.badRequest().body(Map.of("error", "Password must be at least 6 characters"));
        if (userDAO.existsByUsername(username))
            return ResponseEntity.badRequest().body(Map.of("error", "Username already taken"));

        String hashed = passwordEncoder.encode(password);
        // All self-registered users get VIEWER role — only DB admin can grant ADMIN
        userDAO.save(username, hashed, fullName != null ? fullName : username, "VIEWER");

        return ResponseEntity.ok(Map.of(
            "message", "Account created successfully! You can now log in.",
            "role",    "VIEWER"
        ));
    }

    // ── POST /auth/logout ─────────────────────────────────────────────────
    @PostMapping("/logout")
    public ResponseEntity<?> logout(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) session.invalidate();
        SecurityContextHolder.clearContext();
        return ResponseEntity.ok(Map.of("message", "Logged out successfully"));
    }

    // ── GET /auth/me ──────────────────────────────────────────────────────
    @GetMapping("/me")
    public ResponseEntity<?> me() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getPrincipal().equals("anonymousUser")) {
            return ResponseEntity.status(401).body(Map.of("error", "Not authenticated"));
        }

        String username = auth.getName();
        String role = auth.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .findFirst()
            .orElse("ROLE_VIEWER")
            .replace("ROLE_", "");

        AppUser user = userDAO.findByUsername(username);
        String fullName = (user != null && user.getFullName() != null) ? user.getFullName() : username;

        return ResponseEntity.ok(Map.of(
            "username", username,
            "role",     role,
            "fullName", fullName
        ));
    }
}
