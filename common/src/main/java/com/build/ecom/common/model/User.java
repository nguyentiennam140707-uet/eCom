package com.build.ecom.common.model;

public abstract class User extends Entity {

    private String name;
    private String email;
    private String passwordHash;
    private Role   role;
    private Status status;
    private String createdAt;

    // ── Constructors ──────────────────────────────────────────────────────────

    protected User() {}

    protected User(int id, String name, String email, Role role, Status status) {
        setId(id);
        this.name   = name;
        this.email  = email;
        this.role   = role;
        this.status = status;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getName()                   { return name; }
    public void   setName(String name)        { this.name = name; }

    public String getEmail()                  { return email; }
    public void   setEmail(String email)      { this.email = email; }

    public String getPasswordHash()               { return passwordHash; }
    public void   setPasswordHash(String hash)    { this.passwordHash = hash; }

    public Role   getRole()                   { return role; }
    public void   setRole(Role role)          { this.role = role; }

    public Status getStatus()                 { return status; }
    public void   setStatus(Status status)    { this.status = status; }

    public String getCreatedAt()                  { return createdAt; }
    public void   setCreatedAt(String createdAt)  { this.createdAt = createdAt; }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Tiện ích: kiểm tra tài khoản có đang hoạt động không. */
    public boolean isActive() {
        return Status.ACTIVE == status;
    }

    @Override
    public String toString() {
        return name + " (" + email + ") [" + role + "]";
    }
}
