package com.cafepos.demo.user.entity;

import com.cafepos.demo.shift.entity.ShiftType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "users") // Dùng số nhiều vì "user" là từ khóa riêng của PostgreSQL
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 50)
    private String username;

    @Column(name = "full_name", nullable = false, length = 150)
    private String fullName;

    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Role role;

    // Tài khoản ca lưu MORNING/AFTERNOON/EVENING; tài khoản ADMIN để null
    @Enumerated(EnumType.STRING)
    @Column(name = "assigned_shift", length = 20)
    private ShiftType assignedShift;

    @Column(name = "is_active", nullable = false)
    private boolean active = true;

    @Column(name = "token_version", nullable = false)
    private int tokenVersion = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    public User() {}

    public User(String username, String fullName, String passwordHash, Role role, ShiftType assignedShift) {
        this.username = username;
        this.fullName = fullName;
        this.passwordHash = passwordHash;
        this.role = role;
        this.assignedShift = assignedShift;
    }

    @PrePersist
    void onCreate() {
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public ShiftType getAssignedShift() { return assignedShift; }
    public void setAssignedShift(ShiftType assignedShift) { this.assignedShift = assignedShift; }
    public ShiftType getDefaultShiftType() { return assignedShift; }
    public void setDefaultShiftType(ShiftType defaultShiftType) { this.assignedShift = defaultShiftType; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getTokenVersion() { return tokenVersion; }
    public void setTokenVersion(int tokenVersion) { this.tokenVersion = tokenVersion; }
    public void bumpTokenVersion() { this.tokenVersion += 1; }
    public Instant getCreatedAt() { return createdAt; }
}
