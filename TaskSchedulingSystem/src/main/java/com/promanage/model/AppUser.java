package com.promanage.model;

/**
 * AppUser — represents a system user with login credentials and role.
 * Named AppUser to avoid conflict with Spring Security's own User class.
 */
public class AppUser {

    private int    id;
    private String username;
    private String passwordHash;
    private String role;       // "ADMIN" or "VIEWER"
    private String fullName;

    public AppUser() {}

    // Getters
    public int    getId()           { return id; }
    public String getUsername()     { return username; }
    public String getPasswordHash() { return passwordHash; }
    public String getRole()         { return role; }
    public String getFullName()     { return fullName; }

    // Setters
    public void setId(int id)                       { this.id           = id; }
    public void setUsername(String username)         { this.username     = username; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public void setRole(String role)                 { this.role         = role; }
    public void setFullName(String fullName)         { this.fullName     = fullName; }
}
