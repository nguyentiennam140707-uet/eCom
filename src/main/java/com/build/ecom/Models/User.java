package com.build.ecom.Models;

import java.time.LocalDateTime;

public abstract class User extends Entity {
    private String email;
    private String passwordHash;
    private String UserName;
    private UserRole role;
    private Boolean active ;

    protected User(String username, String email, String passwordHash, UserRole role) {
        super();
        this.UserName = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = true;
    }
    protected User(String id, LocalDateTime createdAt,
                   String username, String email,
                   String passwordHash, UserRole role, boolean active) {
        super(id, createdAt);
        this.UserName = username;
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = role;
        this.active = active;
    }

    public String getEmail() {
        return email;}
        public String getUsername() { return UserName; }
        public void setUsername(String username) { this.UserName = username; }
    protected String getPasswordHash() { return passwordHash; }

    public UserRole getRole() { return role; }

    public boolean isActive() { return active; }
    public void setEmail(String email) { this.email = email; }
    public boolean checkPasswords(String passwords) {
        return this.passwordHash.equals(hashPassword(passwords));
    }
    //stub
    protected static String hashPassword(String password) {
        return Integer.toHexString(password.hashCode());
    }
    public void deactivate() {
        this.active = false;
    }
    public void activate() {
        this.active = true;
    }
    @Override
    public abstract void printInfo();

    @Override
    public String toString() {
        return String.format("[%s] %s <%s>", role, UserName, email);
    }
}

